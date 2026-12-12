package com.trozovka.pocketvdr.core.settings

import android.content.Context

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var logIntervalSeconds: Int
        get() = prefs.getInt(KEY_LOG_INTERVAL_SECONDS, DEFAULT_LOG_INTERVAL_SECONDS)
        set(value) = prefs.edit().putInt(KEY_LOG_INTERVAL_SECONDS, value).apply()

    var useMetricUnits: Boolean
        get() = prefs.getBoolean(KEY_METRIC_UNITS, true)
        set(value) = prefs.edit().putBoolean(KEY_METRIC_UNITS, value).apply()

    /** How many days of the record to keep: 0 = every day (default), else 30, 7 or 1. Older days delete themselves. */
    var keepDays: Int
        get() = prefs.getInt(KEY_KEEP_DAYS, 0)
        set(value) = prefs.edit().putInt(KEY_KEEP_DAYS, value).apply()

    /** Night screen (dark). Off by default: the Day screen is white. */
    var nightScreen: Boolean
        get() = prefs.getBoolean(KEY_NIGHT_SCREEN, false)
        set(value) = prefs.edit().putBoolean(KEY_NIGHT_SCREEN, value).apply()

    companion object {
        private const val KEY_NIGHT_SCREEN = "night_screen"
        private const val KEY_KEEP_DAYS = "keep_days"
        val KEEP_CHOICES = listOf(0 to "All days", 30 to "Last 30 days", 7 to "Last 7 days", 1 to "Last 24 hours")
        private const val PREFS_NAME = "pocketvdr_app_prefs"
        private const val KEY_LOG_INTERVAL_SECONDS = "log_interval_seconds"
        private const val KEY_METRIC_UNITS = "use_metric_units"
        // 30 s: a ship at 12 knots moves about 185 m between positions. Easy on the battery over a whole contract.
        const val DEFAULT_LOG_INTERVAL_SECONDS = 30
        const val MIN_LOG_INTERVAL_SECONDS = 5
        const val MAX_LOG_INTERVAL_SECONDS = 120
    }
}
