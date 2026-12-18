package com.trozovka.pocketvdr.core.logging

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * When the recording service may be started. Pure rules, so they can be tested on the computer.
 *
 * Why this matters: Android throws a SecurityException (the app closes with "keeps stopping")
 * when a location foreground service starts without location permission, and from Android 14
 * also when it starts from the background (phone restart) without "Allow all the time".
 */
object RecordingRules {
    enum class Start {
        /** Start the service. */
        OK,

        /** The app has no location permission at all (for example "Only this time" ran out). */
        NO_LOCATION,

        /** Started from the background without background location: the user must open the app. */
        NEEDS_APP_OPEN,
    }

    const val NOTE_LOCATION_MISSING = "Recording is paused: Location is not allowed for the app. Tap the Start button and allow Location to carry on."
    const val NOTE_PAUSED = "Recording is paused. Open the app and tap the Start button to carry on."
    const val NOTE_COULD_NOT_START = "Recording could not start. Check that Location is on and the phone has free storage, then tap the Start button."

    /**
     * The front-page note once recording is running again: notes that say recording is paused
     * or could not start are no longer true and go away. Other notes (for example a storage
     * warning) stay until the user dismisses them.
     */
    fun noteAfterRecordingStarts(note: String?): String? =
        if (note == NOTE_LOCATION_MISSING || note == NOTE_PAUSED || note == NOTE_COULD_NOT_START) null else note

    /** Android 11 (API 30) stopped giving location to a service started from the background; Android 14 made it a crash. */
    private const val BACKGROUND_LIMIT_SDK = 30

    fun canStart(sdkInt: Int, hasLocation: Boolean, hasBackgroundLocation: Boolean, fromBackground: Boolean): Start = when {
        !hasLocation -> Start.NO_LOCATION
        fromBackground && sdkInt >= BACKGROUND_LIMIT_SDK && !hasBackgroundLocation -> Start.NEEDS_APP_OPEN
        else -> Start.OK
    }

    /**
     * Ask for "Allow all the time" only where it exists (Android 10, API 29, and later) and only
     * when the build lists it in its manifest. The Google Play build does not list it: asking
     * there only showed a page with no such choice.
     */
    fun shouldAskBackgroundLocation(sdkInt: Int, declaredInManifest: Boolean, alreadyGranted: Boolean): Boolean =
        sdkInt >= 29 && declaredInManifest && !alreadyGranted
}

/** What the phone allows right now. */
object LocationAccess {
    fun hasLocation(context: Context): Boolean =
        granted(context, Manifest.permission.ACCESS_FINE_LOCATION) || granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    fun hasBackgroundLocation(context: Context): Boolean =
        android.os.Build.VERSION.SDK_INT < 29 || granted(context, "android.permission.ACCESS_BACKGROUND_LOCATION")

    fun declaresBackgroundLocation(context: Context): Boolean = try {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions?.contains("android.permission.ACCESS_BACKGROUND_LOCATION") == true
    } catch (e: Exception) {
        false
    }

    private fun granted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
