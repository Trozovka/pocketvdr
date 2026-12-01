package com.trozovka.pocketvdr.core.logging

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.trozovka.pocketvdr.core.data.PocketVdrDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Set and forget: when the phone has been switched off and on again, recording carries on by
 * itself if it was going before. Nothing happens if the user had stopped recording.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != "android.intent.action.QUICKBOOT_POWERON") return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                resumeIfRecording(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "PocketVdrBoot"

        /** Starts the recording service again when a recording is open and the service is not running. */
        suspend fun resumeIfRecording(context: Context) {
            try {
                if (VoyageLoggerService.isRunning.value) return
                val open = PocketVdrDatabase.getInstance(context).voyageDao().getActiveVoyage() ?: return
                Log.i(TAG, "Recording ${open.id} was open: starting it again")
                ContextCompat.startForegroundService(context, Intent(context, VoyageLoggerService::class.java))
            } catch (e: Exception) {
                // Android may refuse a start from the background (for example location switched
                // off for the app). The app starts it again the next time it is opened.
                Log.w(TAG, "Could not start recording again", e)
            }
        }
    }
}
