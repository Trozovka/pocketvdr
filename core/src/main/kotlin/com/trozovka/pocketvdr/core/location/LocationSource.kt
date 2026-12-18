package com.trozovka.pocketvdr.core.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

/**
 * Wraps FusedLocationProviderClient (preferred) with a LocationManager/GPS_PROVIDER fallback if
 * Play services is unavailable or the fused request fails. Callers must have already obtained
 * ACCESS_FINE_LOCATION before calling [start].
 *
 * Two ways of working, chosen by [setLive]:
 * - Live (the app is on the screen): each position arrives at once, with the satellite count.
 * - Quiet (screen off or app closed): the phone collects positions by itself and hands them
 *   over in one batch every [QUIET_BATCH_MILLIS]. Between batches the processor may sleep.
 *   This is what keeps a whole day of recording easy on the battery.
 *
 * [onFixes] is called on the main thread, oldest position first. Keep it short.
 */
@SuppressLint("MissingPermission")
class LocationSource(
    private val context: Context,
    private val intervalMillis: Long,
    private val onFixes: (List<VoyageFix>) -> Unit,
) {
    @Volatile
    private var satellitesUsed: Int? = null
    private var started = false
    private var live = false
    private var usingFallback = false
    private var gnssRegistered = false

    private val fusedClient by lazy { LocationServices.getFusedLocationProviderClient(context) }
    private val locationManager by lazy {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    private val fusedCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            // A batch holds every position since the last one, not only the newest.
            if (result.locations.isNotEmpty()) onFixes(result.locations.map(::toFix))
        }
    }

    private val fallbackListener = LocationListener { location -> onFixes(listOf(toFix(location))) }

    private val gnssStatusCallback = object : GnssStatus.Callback() {
        override fun onSatelliteStatusChanged(status: GnssStatus) {
            var used = 0
            for (i in 0 until status.satelliteCount) {
                if (status.usedInFix(i)) used++
            }
            satellitesUsed = used
        }
    }

    fun start(live: Boolean) {
        started = true
        this.live = live
        val playServicesAvailable = GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        if (!playServicesAvailable) {
            Log.w(TAG, "Play services unavailable, using LocationManager fallback")
            startFallback()
        }
        apply()
    }

    /** Switches between live and quiet. Safe to call at any time, also before [start]. */
    fun setLive(live: Boolean) {
        if (this.live == live) return
        this.live = live
        if (started) apply()
    }

    private fun apply() {
        setSatelliteCount(live)
        if (usingFallback) return // the plain GPS provider cannot batch; it stays as it is
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMillis)
            // Never faster than asked: a faster rate only costs battery and storage.
            .setMinUpdateIntervalMillis(intervalMillis)
            .setMaxUpdateDelayMillis(if (live) 0L else maxOf(QUIET_BATCH_MILLIS, intervalMillis * 2))
            .build()
        // The same callback again replaces the earlier request.
        fusedClient.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper())
            .addOnFailureListener { e ->
                Log.w(TAG, "Fused location request failed, using LocationManager fallback", e)
                startFallback()
            }
        // Coming back to the screen: hand over what was collected, so the page is up to date.
        if (live) fusedClient.flushLocations()
    }

    private fun startFallback() {
        if (usingFallback) return
        usingFallback = true
        try {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                intervalMillis,
                0f,
                fallbackListener,
                Looper.getMainLooper(),
            )
        } catch (e: Exception) {
            Log.e(TAG, "LocationManager fallback also failed", e)
        }
    }

    /** The satellite report comes about once a second and wakes the app each time, so it runs only while live. */
    private fun setSatelliteCount(on: Boolean) {
        if (on == gnssRegistered) return
        try {
            if (on) {
                locationManager.registerGnssStatusCallback(gnssStatusCallback, Handler(Looper.getMainLooper()))
            } else {
                locationManager.unregisterGnssStatusCallback(gnssStatusCallback)
                satellitesUsed = null // not known while quiet; never save a stale count
            }
            gnssRegistered = on
        } catch (e: Exception) {
            Log.w(TAG, "Could not switch the satellite report", e)
        }
    }

    private fun toFix(location: Location) = VoyageFix(
        timestampMillis = location.time,
        latitude = location.latitude,
        longitude = location.longitude,
        speedMetersPerSecond = if (location.hasSpeed()) location.speed else null,
        headingDegrees = if (location.hasBearing()) location.bearing else null,
        altitudeMeters = if (location.hasAltitude()) location.altitude else null,
        satellitesUsed = satellitesUsed,
    )

    fun stop() {
        started = false
        fusedClient.removeLocationUpdates(fusedCallback)
        if (usingFallback) {
            locationManager.removeUpdates(fallbackListener)
            usingFallback = false
        }
        setSatelliteCount(false)
    }

    companion object {
        private const val TAG = "LocationSource"

        /** Quiet mode: positions are handed over in one batch about this often. */
        const val QUIET_BATCH_MILLIS = 5 * 60_000L
    }
}
