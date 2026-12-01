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
import com.trozovka.pocketvdr.core.ui.MainScreen
import com.trozovka.pocketvdr.core.ui.ReviewScreen
import com.trozovka.pocketvdr.core.ui.SettingsScreen
import com.trozovka.pocketvdr.core.ui.VoyageListScreen
import com.trozovka.pocketvdr.core.util.appDisplayName
import com.trozovka.toolkit.reliability.LocationReliabilityPermissionFlow
import kotlinx.coroutines.launch

private sealed class Screen {
    object Main : Screen()
    object VoyageList : Screen()
    object Settings : Screen()
    data class Review(val voyageId: Long) : Screen()
}

class MainActivity : ComponentActivity() {

    private lateinit var preferences: AppPreferences
    private lateinit var repository: VoyageRepository

    private val permissionFlow = LocationReliabilityPermissionFlow(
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
                    "Tap Start voyage again and choose \"Change to precise location\". " +
                    "Or open phone Settings > Apps > ${appDisplayName(this)} > Permissions > Location and switch on \"Use precise location\"."
            } else {
                "The app cannot record without Location. Tap Start voyage again and choose \"While using the app\" and \"Precise\". " +
                    "If the phone no longer asks: Settings > Apps > ${appDisplayName(this)} > Permissions > Location."
            }
        },
    )

    private var permissionMessage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = AppPreferences(applicationContext)
        repository = VoyageRepository(applicationContext)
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
                        onFlagTapped = ::flagCurrentMoment,
                        onNoteSaved = { flagId, note ->
                            lifecycleScope.launch { repository.updateFlagNote(flagId, note) }
                        },
                        onViewVoyages = { screen = Screen.VoyageList },
                        onOpenSettings = { screen = Screen.Settings },
                    )
                    is Screen.VoyageList -> VoyageListScreen(
                        onBack = { screen = Screen.Main },
                        onVoyageSelected = { voyageId -> screen = Screen.Review(voyageId) },
                    )
                    is Screen.Review -> ReviewScreen(
                        voyageId = current.voyageId,
                        onBack = { screen = Screen.VoyageList },
                        onVoyageDeleted = { screen = Screen.VoyageList },
                    )
                    is Screen.Settings -> SettingsScreen(onBack = { screen = Screen.Main })
                }
            }
        }
    }

    private fun startLogging() {
        val intent = Intent(this, VoyageLoggerService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopLogging() {
        val intent = Intent(this, VoyageLoggerService::class.java).apply {
            action = VoyageLoggerService.ACTION_STOP
        }
        startService(intent)
    }

    private fun flagCurrentMoment() {
        val intent = Intent(this, VoyageLoggerService::class.java).apply {
            action = VoyageLoggerService.ACTION_FLAG
        }
        startService(intent)
    }
}
