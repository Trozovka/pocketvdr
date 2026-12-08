package com.trozovka.pocketvdr.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SendChoicesTest {
    @Test
    fun theThreeButtonsReadWordForWord() {
        assertEquals("Save as .gpx for OpenCPN", SendChoices.GPX)
        assertEquals("Save as .kml for Google Earth", SendChoices.KML)
        assertEquals("Save as .csv for Excel", SendChoices.CSV)
    }

    @Test
    fun noLongDashesInTheButtons() {
        listOf(SendChoices.GPX, SendChoices.KML, SendChoices.CSV, SendChoices.PREPARING).forEach {
            assertFalse(it, it.contains('—') || it.contains('–'))
        }
    }
}
