package com.trozovka.pocketvdr.core

import com.trozovka.pocketvdr.core.ui.TrozovkaTheme
import androidx.activity.enableEdgeToEdge
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.trozovka.pocketvdr.core.data.VoyageRepository
import com.trozovka.pocketvdr.core.logging.VoyageLoggerService
import com.trozovka.pocketvdr.core.settings.AppPreferences
import com.trozovka.pocketvdr.core.ui.DaysScreen
import com.trozovka.pocketvdr.core.ui.SendScreen
import com.trozovka.pocketvdr.core.ui.MainScreen
import com.trozovka.pocketvdr.core.ui.ReviewScreen
import com.trozovka.pocketvdr.core.ui.SettingsScreen
import com.trozovka.pocketvdr.core.ui.VoyageListScreen
import com.trozovka.pocketvdr.core.util.appDisplayName
import com.trozovka.pocketvdr.core.logging.LocationAccess
import com.trozovka.pocketvdr.core.logging.RecordingRules
import com.trozovka.pocketvdr.core.logging.StartPermissionFlow
import kotlinx.coroutines.launch

private sealed class Screen {
    data object Main : Screen()
    data object Days : Screen()
    data object Settings : Screen()

    /** Send part of the track. No range = the user chooses the last 12 hours, 24 hours or 2 days. */
    data class Send(val from: Long? = null, val to: Long? = null, val label: String? = null, val backToDays: Boolean = false) : Screen()
}

class MainActivity : ComponentActivity() {

    private lateinit var preferences: AppPreferences
    private lateinit var repository: VoyageRepository

    private val permissionFlow = StartPermissionFlow(
        activity = this,
        onReady = ::startLogging,
        onDenied = {
            // Android offers "Approximate" location too. With that the phone only knows the
            // district it is in, so no track can be recorded. Say exactly that, on the screen.
            val approximateOnly = androidx.core.content.ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            permissionMessage = if (approximateOnly) {
                "Location is set to Approximate. To record a track the app needs Precise location. " +
                    "Tap the start button again and choose \"Change to precise location\". " +
                    "Or open phone Settings > Apps > ${appDisplayName(this)} > Permissions > Location and switch on \"Use precise location\"."
            } else {
                "The app cannot record without Location. Tap the start button again and choose \"While using the app\" and \"Precise\". " +
                    "If the phone no longer asks: Settings > Apps > ${appDisplayName(this)} > Permissions > Location."
            }
        },
    )

    private var permissionMessage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = AppPreferences(applicationContext)
        repository = VoyageRepository(applicationContext)
        // Set and forget: if a recording was open and Android had stopped the app, carry on.
        lifecycleScope.launch { com.trozovka.pocketvdr.core.logging.BootReceiver.resumeIfRecording(applicationContext, fromBackground = false) }
        enableEdgeToEdge(statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            TrozovkaTheme {
                var screen by remember { mutableStateOf<Screen>(Screen.Main) }
                BackHandler(enabled = screen != Screen.Main) { screen = Screen.Main }

                when (val current = screen) {
                    is Screen.Main -> MainScreen(
                        onStartRequested = {
                            permissionMessage = null
                            permissionFlow.begin()
                        },
                        permissionMessage = permissionMessage,
                        onDismissPermissionMessage = { permissionMessage = null },
                        onStopRequested = ::stopLogging,
                        onSendTrack = { screen = Screen.Send() },
                        onFlagTapped = ::flagCurrentMoment,
                        onNoteSaved = { flagId, note ->
                            lifecycleScope.launch { repository.updateFlagNote(flagId, note) }
                        },
                        onViewVoyages = { screen = Screen.Days },
                        onOpenSettings = { screen = Screen.Settings },
                    )
                    is Screen.Days -> DaysScreen(
                        onBack = { screen = Screen.Main },
                        onSend = { from, to, label -> screen = Screen.Send(from, to, label, backToDays = true) },
                    )
                    is Screen.Send -> SendScreen(
                        onBack = { screen = if (current.backToDays) Screen.Days else Screen.Main },
                        fixedFrom = current.from,
                        fixedTo = current.to,
                        fixedLabel = current.label,
                    )
                    is Screen.Settings -> SettingsScreen(onBack = { screen = Screen.Main })
                }
            }
        }
    }

    private fun startLogging() {
        // Never start the location service without location: Android would close the app.
        if (!LocationAccess.hasLocation(this)) {
            permissionMessage = VoyageLoggerService.LOCATION_MISSING
            return
        }
        try {
            ContextCompat.startForegroundService(this, Intent(this, VoyageLoggerService::class.java))
            permissionMessage = RecordingRules.noteAfterRecordingStarts(permissionMessage)
            Toast.makeText(this, "Recording started", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            permissionMessage = "Recording could not start. Close the app, open it again and tap START."
        }
    }

    /** Stops recording. The recorded days always stay on the phone. */
    private fun stopLogging() {
        val intent = Intent(this, VoyageLoggerService::class.java).apply {
            action = VoyageLoggerService.ACTION_STOP
        }
        try {
            startService(intent)
            Toast.makeText(this, "Recording stopped. The recorded days are kept.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Could not stop. Please try again.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun flagCurrentMoment() {
        val intent = Intent(this, VoyageLoggerService::class.java).apply {
            action = VoyageLoggerService.ACTION_FLAG
        }
        try {
            startService(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Could not mark. Please try again.", Toast.LENGTH_SHORT).show()
        }
    }
}
