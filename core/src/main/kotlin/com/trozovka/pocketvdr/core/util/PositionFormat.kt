package com.trozovka.pocketvdr.core.util

import kotlin.math.abs

/**
 * Mariner-style "xx.xxxxx N/S, yyy.yyyyy E/W" instead of raw signed decimal degrees.
 * Negative latitude is South, negative longitude is West -- standard convention, so the sign
 * carries the same meaning it always did; this just spells the hemisphere out instead of
 * relying on the reader to know the sign convention.
 */
fun formatLatLon(latitude: Double, longitude: Double): String {
    val latHemisphere = if (latitude >= 0) "N" else "S"
    val lonHemisphere = if (longitude >= 0) "E" else "W"
    return "%.5f %s, %.5f %s".format(abs(latitude), latHemisphere, abs(longitude), lonHemisphere)
}

/**
 * Degrees and decimal minutes for the screen, as on a chart: "Lat 14°-19.42' N" and
 * "Lon 120°-57.03' E". Minutes are rounded to 2 decimals and never show 60.00 (the minute
 * carries into the degrees). Always a decimal point and plain digits, whatever the phone language.
 * The files (GPX, KML, CSV) keep decimal degrees: this is for the screen only.
 */
fun formatLatDegMin(latitude: Double): String = "Lat " + degMin(latitude, 2, if (latitude >= 0) "N" else "S")

fun formatLonDegMin(longitude: Double): String = "Lon " + degMin(longitude, 3, if (longitude >= 0) "E" else "W")

/** Both on one line: "Lat 14°-19.42' N, Lon 120°-57.03' E". */
fun formatLatLonDegMin(latitude: Double, longitude: Double): String =
    "${formatLatDegMin(latitude)}, ${formatLonDegMin(longitude)}"

private fun degMin(value: Double, degreeDigits: Int, hemisphere: String): String {
    // Whole hundredths of a minute, rounded half up in decimal (not binary) arithmetic.
    val hundredths = java.math.BigDecimal.valueOf(abs(value))
        .multiply(java.math.BigDecimal.valueOf(6000))
        .setScale(0, java.math.RoundingMode.HALF_UP)
        .toLong()
    val degrees = hundredths / 6000
    val minuteHundredths = hundredths % 6000
    return String.format(
        java.util.Locale.ROOT,
        "%0${degreeDigits}d°-%02d.%02d' %s",
        degrees, minuteHundredths / 100, minuteHundredths % 100, hemisphere,
    )
}
