package com.trozovka.pocketvdr.core.logging

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.trozovka.pocketvdr.core.data.FixEntity
import com.trozovka.pocketvdr.core.data.FlagEventEntity
import com.trozovka.pocketvdr.core.data.PocketVdrDatabase
import com.trozovka.pocketvdr.core.data.VoyageEntity
import com.trozovka.pocketvdr.core.location.LocationSource
import com.trozovka.pocketvdr.core.location.VoyageFix
import com.trozovka.pocketvdr.core.settings.AppPreferences
import com.trozovka.toolkit.reliability.WakeLockController
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Foreground service owning the wake lock, the location callback, and the batched write path
 * into local SQLite (via Room). Fixes are buffered in memory and flushed periodically (or once
 * the buffer fills), rather than one disk write per fix -- a multi-hour voyage at a 5-10s
 * interval would otherwise mean thousands of tiny writes and real flash wear/jank.
 */
class VoyageLoggerService : Service() {

    // A database or GPS error inside a background job must never close the app.
    private val errorHandler = CoroutineExceptionHandler { _, e ->
        Log.e(TAG, "Background job failed", e)
        _errorMessage.value = "Something went wrong while saving. If the page does not say RECORDING, tap START."
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + errorHandler)
    private var flushJob: Job? = null
    private lateinit var wakeLock: WakeLockController
    private lateinit var locationSource: LocationSource
    private lateinit var database: PocketVdrDatabase

    private val bufferMutex = Mutex()
    private val buffer = mutableListOf<FixEntity>()

    @Volatile
    private var activeVoyageId: Long = -1L

    override fun onCreate() {
        super.onCreate()
        database = PocketVdrDatabase.getInstance(applicationContext)
        wakeLock = WakeLockController(applicationContext, "$packageName:VoyageLoggerWakeLock")
        // startForeground is called in onStartCommand, only for a real start. A Stop or Mark
        // sent to a service that is not running must not try to become a location service.
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopLogging(wipe = intent.getBooleanExtra(EXTRA_WIPE, false))
                return START_NOT_STICKY
            }
            ACTION_FLAG -> {
                if (!_isRunning.value) {
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                flagCurrentMoment(intent.getStringExtra(EXTRA_NOTE))
                return START_STICKY
            }
            else -> {
                if (!_isRunning.value) {
                    if (!enterForeground()) {
                        stopSelf()
                        return START_NOT_STICKY
                    }
                    startLogging()
                }
            }
        }
        return START_STICKY
    }

    private fun flagCurrentMoment(note: String?) {
        val voyageId = activeVoyageId
        if (voyageId == -1L) return
        val fix = _latestFix.value
        scope.launch {
            val flagId = database.flagEventDao().insert(
                FlagEventEntity(
                    voyageId = voyageId,
                    timestampMillis = System.currentTimeMillis(),
                    latitude = fix?.latitude,
                    longitude = fix?.longitude,
                    note = note?.takeIf { it.isNotBlank() },
                ),
            )
            _lastFlagId.value = flagId
        }
    }

    private fun startLogging() {
        wakeLock.acquire()
        val preferences = AppPreferences(applicationContext)
        val intervalMillis = preferences.logIntervalSeconds * 1000L

        _isRunning.value = true

        scope.launch {
            try {
                // Set and forget: if a recording was already going (the phone restarted, or
                // Android stopped the app), carry on with it instead of starting a new one.
                val resumed = database.voyageDao().getActiveVoyage()
                val startTimeMillis = resumed?.startTimeMillis ?: System.currentTimeMillis()
                val voyageId = resumed?.id ?: database.voyageDao().insert(VoyageEntity(startTimeMillis = startTimeMillis))
                _fixCount.value = if (resumed != null) database.fixDao().countAll() else 0
                activeVoyageId = voyageId
                _activeVoyageId.value = voyageId
                _startTimeMillis.value = startTimeMillis

                locationSource = LocationSource(applicationContext, intervalMillis)
                locationSource.start()

                launch {
                    locationSource.fixes.collect { fix ->
                        fix?.let { onNewFix(voyageId, it) }
                    }
                }

                flushJob = launch {
                    var sinceTidy = TIDY_INTERVAL_MILLIS // tidy once at the start, then hourly
                    while (isActive) {
                        delay(FLUSH_INTERVAL_MILLIS)
                        flush()
                        sinceTidy += FLUSH_INTERVAL_MILLIS
                        if (sinceTidy >= TIDY_INTERVAL_MILLIS) {
                            sinceTidy = 0
                            tidyOldDays()
                        }
                    }
                }
            } catch (e: Exception) {
                // For example location taken away just now (SecurityException). The open
                // recording stays on the phone; START carries on with it.
                Log.e(TAG, "Failed to start voyage logging", e)
                _errorMessage.value = RecordingRules.NOTE_COULD_NOT_START
                if (::locationSource.isInitialized) runCatching { locationSource.stop() }
                _isRunning.value = false
                wakeLock.release()
                stopSelf()
            }
        }
    }

    private suspend fun onNewFix(voyageId: Long, fix: VoyageFix) {
        val shouldFlushNow = bufferMutex.withLock {
            buffer.add(
                FixEntity(
                    voyageId = voyageId,
                    timestampMillis = fix.timestampMillis,
                    latitude = fix.latitude,
                    longitude = fix.longitude,
                    speedMetersPerSecond = fix.speedMetersPerSecond,
                    headingDegrees = fix.headingDegrees,
                    altitudeMeters = fix.altitudeMeters,
                    satellitesUsed = fix.satellitesUsed,
                ),
            )
            buffer.size >= FLUSH_BATCH_SIZE
        }
        _latestFix.value = fix
        if (shouldFlushNow) flush()
    }

    private suspend fun flush() {
        val toWrite = bufferMutex.withLock {
            if (buffer.isEmpty()) return
            val copy = buffer.toList()
            buffer.clear()
            copy
        }
        try {
            database.fixDao().insertAll(toWrite)
            _fixCount.value = _fixCount.value + toWrite.size
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save ${toWrite.size} recorded fix(es)", e)
            _errorMessage.value = "Couldn't save some recorded positions -- device storage may be " +
                "full. Logging is continuing; free up space soon to avoid losing more."
        }
    }

    /** The "Keep" setting: days older than the chosen number delete themselves. 0 = keep every day. */
    private suspend fun tidyOldDays() {
        val keepDays = AppPreferences(applicationContext).keepDays
        if (keepDays <= 0) return
        try {
            val cutoff = System.currentTimeMillis() - keepDays * 86_400_000L
            database.fixDao().deleteOlderThan(cutoff)
            database.flagEventDao().deleteOlderThan(cutoff)
        } catch (e: Exception) {
            Log.e(TAG, "Could not tidy old days", e)
        }
    }

    /**
     * Stops recording. The record always stays on the phone: [wipe] deletes it only when asked
     * for on purpose (the front page never does this; deleting is done in Recorded days).
     */
    private fun stopLogging(wipe: Boolean = false) {
        scope.launch {
            try {
                flushJob?.cancel()
                if (::locationSource.isInitialized) runCatching { locationSource.stop() }
                flush()

                val now = System.currentTimeMillis()
                val voyage = activeVoyageId.takeIf { it != -1L }?.let { database.voyageDao().getById(it) }
                    // Not running in this process (for example Android restarted the app):
                    // close the open recording so it does not start again by itself.
                    ?: database.voyageDao().getActiveVoyage()
                voyage?.takeIf { it.endTimeMillis == null }?.let { database.voyageDao().update(it.copy(endTimeMillis = now)) }

                if (wipe) {
                    database.fixDao().deleteAll()
                    database.flagEventDao().deleteAll()
                    database.voyageDao().deleteEnded()
                    _fixCount.value = 0
                }
            } catch (e: Exception) {
                Log.e(TAG, "Could not finish stopping cleanly", e)
            } finally {
                wakeLock.release()
                activeVoyageId = -1L
                _isRunning.value = false
                _activeVoyageId.value = null
                _latestFix.value = null
                _startTimeMillis.value = null
                stopSelf()
            }
        }
    }

    /**
     * Becomes a foreground location service. False when Android does not allow it (no location
     * permission, or started from the background on Android 14 and later): the service then stops
     * quietly with a note on the front page, instead of closing the app.
     */
    private fun enterForeground(): Boolean {
        if (!LocationAccess.hasLocation(this)) {
            _errorMessage.value = LOCATION_MISSING
            return false
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(CHANNEL_ID, "Voyage Logging", NotificationManager.IMPORTANCE_LOW)
                getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            }
            val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("PocketVDR is recording the voyage")
                .setContentText("Leave it running. No internet is used.")
                .setSmallIcon(com.trozovka.pocketvdr.core.R.drawable.ic_notification)
                .setOngoing(true)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .build()
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
            // Recording is running again: the "paused" notes on the front page and from a phone restart are no longer true.
            _errorMessage.value = RecordingRules.noteAfterRecordingStarts(_errorMessage.value)
            runCatching { getSystemService(NotificationManager::class.java)?.cancel(PAUSED_NOTIFICATION_ID) }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Android did not allow recording to start", e)
            _errorMessage.value = RecordingRules.NOTE_PAUSED
            false
        }
    }

    override fun onDestroy() {
        // Android may end the service without a Stop: leave no GPS or wake lock running.
        if (_isRunning.value) {
            if (::locationSource.isInitialized) runCatching { locationSource.stop() }
            wakeLock.release()
            _isRunning.value = false
            _activeVoyageId.value = null
            _latestFix.value = null
            _startTimeMillis.value = null
        }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "VoyageLoggerService"
        private const val CHANNEL_ID = "voyage_logger_channel"
        private const val NOTIFICATION_ID = 1
        private const val PAUSED_NOTIFICATION_ID = 2 // BootReceiver's note
        private const val FLUSH_INTERVAL_MILLIS = 30_000L
        private const val FLUSH_BATCH_SIZE = 20
        private const val TIDY_INTERVAL_MILLIS = 3_600_000L
        const val EXTRA_WIPE = "extra_wipe"
        const val ACTION_STOP = "com.trozovka.pocketvdr.core.action.STOP"
        const val ACTION_FLAG = "com.trozovka.pocketvdr.core.action.FLAG"
        const val EXTRA_NOTE = "extra_note"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _startTimeMillis = MutableStateFlow<Long?>(null)
        val startTimeMillis: StateFlow<Long?> = _startTimeMillis.asStateFlow()

        private val _lastFlagId = MutableStateFlow<Long?>(null)
        val lastFlagId: StateFlow<Long?> = _lastFlagId.asStateFlow()

        /** Call once a flag event has been shown/handled in the UI, so navigating back to the
         * main screen doesn't re-trigger the note dialog for an already-acknowledged event. */
        fun acknowledgeFlag() {
            _lastFlagId.value = null
        }

        private val _activeVoyageId = MutableStateFlow<Long?>(null)
        val activeVoyageId: StateFlow<Long?> = _activeVoyageId.asStateFlow()

        private val _fixCount = MutableStateFlow(0)
        val fixCount: StateFlow<Int> = _fixCount.asStateFlow()

        private val _latestFix = MutableStateFlow<VoyageFix?>(null)
        val latestFix: StateFlow<VoyageFix?> = _latestFix.asStateFlow()

        /** Plain-language message for a save/start failure (e.g. storage full). Cleared once
         * acknowledged so it doesn't reappear after the user has seen it. */
        private val _errorMessage = MutableStateFlow<String?>(null)
        val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

        fun acknowledgeError() {
            _errorMessage.value = null
        }

        /** A note for the front page from outside the service (for example: location was taken back). */
        fun reportProblem(message: String) {
            _errorMessage.value = message
        }

        const val LOCATION_MISSING = RecordingRules.NOTE_LOCATION_MISSING

        /**
         * Starts recording while the app is open on the screen. A plain start is used, not
         * startForegroundService: if Android then refuses the location notification (location
         * taken away a moment ago), the service stops quietly. A service started with
         * startForegroundService that stops without startForeground closes the app.
         * Only Android 13 and older fall back to startForegroundService if the plain start is
         * refused; Android 14 and later would refuse the location notification anyway, and the
         * caller shows a note instead.
         */
        fun startFromApp(context: Context) {
            val intent = Intent(context, VoyageLoggerService::class.java)
            try {
                context.startService(intent)
            } catch (e: IllegalStateException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) throw e
                ContextCompat.startForegroundService(context, intent)
            }
        }
    }
}
