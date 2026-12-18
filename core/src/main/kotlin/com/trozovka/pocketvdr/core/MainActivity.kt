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
import androidx.lifecycle.lifecycleScope
import com.trozovka.pocketvdr.core.data.VoyageRepository
import com.trozovka.pocketvdr.core.logging.VoyageLoggerService
import com.trozovka.pocketvdr.core.settings.AppPreferences
import com.trozovka.pocketvdr.core.ui.DaysScreen
import com.trozovka.pocketvdr.core.ui.SendScreen
import com.trozovka.pocketvdr.core.ui.MainScreen
import com.trozovka.pocketvdr.core.ui.SettingsScreen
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

    /** Day screen (white) unless Night screen is on in Settings. */
    private var nightScreen by mutableStateOf(false)

    /** Bars and window background follow the Day or Night screen. The top bar is teal in both, so the status bar icons stay light. */
    private fun applyScreenLook(night: Boolean) {
        if (night) {
            // Exactly as before the Day screen existed.
            enableEdgeToEdge(statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        } else {
            // White page: dark navigation bar icons, so they show on white.
            enableEdgeToEdge(
                statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                navigationBarStyle = androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, NAV_BAR_DARK_SCRIM),
            )
        }
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(if (night) NIGHT_WINDOW else android.graphics.Color.WHITE))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = AppPreferences(applicationContext)
        repository = VoyageRepository(applicationContext)
        // Set and forget: if a recording was open and Android had stopped the app, carry on.
        lifecycleScope.launch { com.trozovka.pocketvdr.core.logging.BootReceiver.resumeIfRecording(applicationContext, fromBackground = false) }
        nightScreen = preferences.nightScreen
        applyScreenLook(nightScreen)
        setContent {
            TrozovkaTheme(night = nightScreen) {
                var screen by remember { mutableStateOf<Screen>(Screen.Main) }
                // Recorded days and Send open from Settings, so Back returns there.
                fun back(from: Screen): Screen = when (from) {
                    is Screen.Send -> if (from.backToDays) Screen.Days else Screen.Settings
                    is Screen.Days -> Screen.Settings
                    else -> Screen.Main
                }
                BackHandler(enabled = screen != Screen.Main) { screen = back(screen) }

                when (val current = screen) {
                    is Screen.Main -> MainScreen(
                        onStartRequested = {
                            permissionMessage = null
                            permissionFlow.begin()
                        },
                        permissionMessage = permissionMessage,
                        onDismissPermissionMessage = { permissionMessage = null },
                        onStopRequested = ::stopLogging,
                        onFlagTapped = ::flagCurrentMoment,
                        onNoteSaved = { flagId, note ->
                            lifecycleScope.launch { repository.updateFlagNote(flagId, note) }
                        },
                        onOpenSettings = { screen = Screen.Settings },
                    )
                    is Screen.Days -> DaysScreen(
                        onBack = { screen = back(current) },
                        onSend = { from, to, label -> screen = Screen.Send(from, to, label, backToDays = true) },
                    )
                    is Screen.Send -> SendScreen(
                        onBack = { screen = back(current) },
                        fixedFrom = current.from,
                        fixedTo = current.to,
                        fixedLabel = current.label,
                    )
                    is Screen.Settings -> SettingsScreen(
                        onBack = { screen = Screen.Main },
                        nightScreen = nightScreen,
                        onNightScreenChange = { on ->
                            preferences.nightScreen = on
                            nightScreen = on
                            applyScreenLook(on)
                        },
                        onOpenDays = { screen = Screen.Days },
                        onSendTrack = { screen = Screen.Send() },
                    )
                }
            }
        }
    }

    private companion object {
        /** The Night screen background (Slate), behind the page while it opens. */
        const val NIGHT_WINDOW = 0xFF263238.toInt()

        /** Only used by Android versions that cannot draw dark navigation bar icons. */
        const val NAV_BAR_DARK_SCRIM = 0x801B1B1B.toInt()
    }

    // While the app is on the screen the position is live. Off the screen the recorder
    // saves in batches, so the phone can sleep between them.
    override fun onStart() {
        super.onStart()
        VoyageLoggerService.setAppOnScreen(true)
    }

    override fun onStop() {
        VoyageLoggerService.setAppOnScreen(false)
        super.onStop()
    }

    private fun startLogging() {
        // Never start the location service without location: Android would close the app.
        if (!LocationAccess.hasLocation(this)) {
            permissionMessage = VoyageLoggerService.LOCATION_MISSING
            return
        }
        try {
            VoyageLoggerService.startFromApp(this)
            permissionMessage = RecordingRules.noteAfterRecordingStarts(permissionMessage)
            Toast.makeText(this, "Recording started", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            permissionMessage = "Recording could not start. Close the app, open it again and tap the Start button."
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
