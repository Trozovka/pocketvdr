package com.trozovka.pocketvdr.core.util

import android.content.Context
import android.content.pm.PackageManager

/** Reads the running app's own version dynamically via PackageManager -- never hardcoded, so it
 * can't drift out of sync with the actual build (the Google Play build and the direct-download build have their own version numbers). */
fun appVersionName(context: Context): String =
    try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    } catch (e: PackageManager.NameNotFoundException) {
        "?"
    }

/** The actual OS-visible app label, read dynamically rather than assuming which build is
 * running -- :core has no compile-time knowledge of that. */
fun appDisplayName(context: Context): String =
    context.applicationInfo.loadLabel(context.packageManager).toString()
