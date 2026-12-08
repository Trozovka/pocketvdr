package com.trozovka.pocketvdr.core.logging

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.trozovka.toolkit.reliability.BatteryOptimizationHelper

/**
 * Location -> notifications -> "Allow all the time" (only where the build asks for it) -> battery.
 * Kept here, not in the shared toolkit, because two steps of the toolkit flow are unsafe for this app:
 *  - it asked for "Allow all the time" even in the Google Play build, which does not list it;
 *  - it opened the battery page without a guard, and some phones have no such page
 *    (ActivityNotFoundException closes the app).
 * Must be created as an Activity property (ActivityResult registration timing).
 */
class StartPermissionFlow(
    private val activity: ComponentActivity,
    private val onReady: () -> Unit,
    private val onDenied: () -> Unit = {},
    private val backgroundExplanation: String =
        "One more step. On the next page choose \"Allow all the time\".\n\n" +
            "This keeps the app working with the screen off and after the phone restarts.",
) {
    private var pending = false

    private val requestForegroundPermissions = activity.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        // Ask the phone what is granted now; the result map only lists what was asked this time.
        if (granted(Manifest.permission.ACCESS_FINE_LOCATION)) {
            requestBackgroundLocationIfNeeded()
        } else {
            pending = false
            onDenied()
        }
    }

    private val requestBackgroundLocation = activity.registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { requestBatteryOptimizationExemptionIfNeeded() }

    private val batteryOptimizationSettings = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { finish() }

    fun begin() {
        pending = true
        val needed = mutableListOf<String>()
        if (!granted(Manifest.permission.ACCESS_FINE_LOCATION)) {
            needed += Manifest.permission.ACCESS_FINE_LOCATION
            needed += Manifest.permission.ACCESS_COARSE_LOCATION
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !granted(Manifest.permission.POST_NOTIFICATIONS)) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        if (needed.isNotEmpty()) {
            requestForegroundPermissions.launch(needed.toTypedArray())
        } else {
            requestBackgroundLocationIfNeeded()
        }
    }

    private fun requestBackgroundLocationIfNeeded() {
        val ask = RecordingRules.shouldAskBackgroundLocation(
            Build.VERSION.SDK_INT,
            LocationAccess.declaresBackgroundLocation(activity),
            granted("android.permission.ACCESS_BACKGROUND_LOCATION"),
        )
        if (!ask) {
            requestBatteryOptimizationExemptionIfNeeded()
            return
        }
        android.app.AlertDialog.Builder(activity)
            .setMessage(backgroundExplanation)
            .setCancelable(false)
            .setPositiveButton("Continue") { _, _ ->
                try {
                    requestBackgroundLocation.launch("android.permission.ACCESS_BACKGROUND_LOCATION")
                } catch (e: Exception) {
                    requestBatteryOptimizationExemptionIfNeeded()
                }
            }
            .show()
    }

    private fun requestBatteryOptimizationExemptionIfNeeded() {
        val ignoring = try {
            BatteryOptimizationHelper.isIgnoringBatteryOptimizations(activity)
        } catch (e: Exception) {
            true
        }
        if (ignoring) {
            finish()
            return
        }
        try {
            batteryOptimizationSettings.launch(BatteryOptimizationHelper.exemptionRequestIntent(activity))
        } catch (e: Exception) {
            // Some makers have no battery page. Recording still starts.
            Log.w("StartPermissionFlow", "No battery page on this phone", e)
            finish()
        }
    }

    private fun finish() {
        if (pending) {
            pending = false
            onReady()
        }
    }

    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED
}
