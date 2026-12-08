package com.trozovka.pocketvdr.core.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class DegMinFormatTest {
    @Test
    fun johnsExample() {
        assertEquals("Lat 14°-19.42' N, Lon 120°-57.03' E", formatLatLonDegMin(14 + 19.42 / 60, 120 + 57.03 / 60))
    }

    @Test
    fun equatorAndGreenwich() {
        assertEquals("Lat 00°-00.00' N, Lon 000°-00.00' E", formatLatLonDegMin(0.0, 0.0))
        assertEquals("Lat 00°-00.00' N", formatLatDegMin(-0.0))
    }

    @Test
    fun dateLine() {
        assertEquals("Lon 180°-00.00' E", formatLonDegMin(180.0))
        assertEquals("Lon 180°-00.00' W", formatLonDegMin(-180.0))
    }

    @Test
    fun southAndWest() {
        assertEquals("Lat 33°-51.36' S, Lon 151°-12.30' E", formatLatLonDegMin(-(33 + 51.36 / 60), 151 + 12.30 / 60))
        assertEquals("Lat 40°-42.77' N, Lon 074°-00.36' W", formatLatLonDegMin(40 + 42.77 / 60, -(74 + 0.36 / 60)))
        assertEquals("Lon 005°-07.00' W", formatLonDegMin(-(5 + 7.0 / 60)))
    }

    @Test
    fun minutesNeverShowSixty() {
        assertEquals("Lat 15°-00.00' N", formatLatDegMin(14 + 59.995 / 60))
        assertEquals("Lon 121°-00.00' W", formatLonDegMin(-(120 + 59.999 / 60)))
        assertEquals("Lat 14°-59.99' N", formatLatDegMin(14 + 59.994 / 60))
    }

    @Test
    fun alwaysAPointWhateverThePhoneLanguage() {
        val saved = Locale.getDefault()
        try {
            for (locale in listOf(Locale.GERMANY, Locale.FRANCE, Locale("ar", "EG"), Locale("fa", "IR"))) {
                Locale.setDefault(locale)
                assertEquals("Lat 14°-19.42' N, Lon 120°-57.03' E", formatLatLonDegMin(14 + 19.42 / 60, 120 + 57.03 / 60))
            }
        } finally {
            Locale.setDefault(saved)
        }
    }
}
