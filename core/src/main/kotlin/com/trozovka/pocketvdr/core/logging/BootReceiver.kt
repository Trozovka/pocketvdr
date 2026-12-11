package com.trozovka.pocketvdr.core.logging

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.trozovka.pocketvdr.core.data.PocketVdrDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Set and forget: when the phone has been switched off and on again, recording carries on by
 * itself if it was going before. Nothing happens if the user had stopped recording.
 *
 * Android 11 and later give no location to a service started at phone start unless the app has
 * "Allow all the time", and Android 14 and later close the app if it tries. Without that
 * permission (the Google Play build never has it) a notification asks the user to open the app.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != "android.intent.action.QUICKBOOT_POWERON") return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                resumeIfRecording(context.applicationContext, fromBackground = true)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "PocketVdrBoot"
        private const val CHANNEL_ID = "recording_paused"
        private const val NOTIFICATION_ID = 2

        /**
         * Starts the recording service again when a recording is open and the service is not running.
         * [fromBackground]: true at phone start, false when the app is opened.
         */
        suspend fun resumeIfRecording(context: Context, fromBackground: Boolean) {
            try {
                if (VoyageLoggerService.isRunning.value) return
                val open = PocketVdrDatabase.getInstance(context).voyageDao().getActiveVoyage() ?: return
                when (
                    RecordingRules.canStart(
                        Build.VERSION.SDK_INT,
                        LocationAccess.hasLocation(context),
                        LocationAccess.hasBackgroundLocation(context),
                        fromBackground,
                    )
                ) {
                    RecordingRules.Start.OK -> {
                        Log.i(TAG, "Recording ${open.id} was open: starting it again")
                        if (fromBackground) {
                            ContextCompat.startForegroundService(context, Intent(context, VoyageLoggerService::class.java))
                        } else {
                            VoyageLoggerService.startFromApp(context)
                        }
                    }
                    RecordingRules.Start.NO_LOCATION -> {
                        // Starting now would close the app. Wait for the user to tap START.
                        VoyageLoggerService.reportProblem(VoyageLoggerService.LOCATION_MISSING)
                        if (fromBackground) notifyPaused(context)
                    }
                    RecordingRules.Start.NEEDS_APP_OPEN -> notifyPaused(context)
                }
            } catch (e: Exception) {
                // Android may refuse a start from the background. The app starts it again the next time it is opened.
                Log.w(TAG, "Could not start recording again", e)
            }
        }

        private fun notifyPaused(context: Context) {
            try {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    return
                }
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Recording paused", NotificationManager.IMPORTANCE_DEFAULT))
                val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
                val tap = open?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(com.trozovka.pocketvdr.core.R.drawable.ic_notification)
                    .setContentTitle("Recording paused")
                    .setContentText("The phone restarted. Tap here to carry on recording.")
                    .setContentIntent(tap)
                    .setAutoCancel(true)
                    .build()
                manager.notify(NOTIFICATION_ID, notification)
            } catch (e: Exception) {
                Log.w(TAG, "Could not show the paused note", e)
            }
        }
    }
}
