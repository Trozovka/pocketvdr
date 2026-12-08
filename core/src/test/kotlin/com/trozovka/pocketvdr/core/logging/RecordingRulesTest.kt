package com.trozovka.pocketvdr.core.logging

import com.trozovka.pocketvdr.core.logging.RecordingRules.Start
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingRulesTest {
    @Test
    fun noLocationPermissionNeverStartsTheService() {
        // "Only this time" ran out, or Location switched off for the app: starting would crash.
        for (sdk in listOf(26, 29, 33, 34, 35, 36)) {
            assertEquals(Start.NO_LOCATION, RecordingRules.canStart(sdk, hasLocation = false, hasBackgroundLocation = false, fromBackground = false))
            assertEquals(Start.NO_LOCATION, RecordingRules.canStart(sdk, hasLocation = false, hasBackgroundLocation = true, fromBackground = true))
        }
    }

    @Test
    fun openingTheAppWithLocationStarts() {
        for (sdk in listOf(26, 30, 34, 36)) {
            assertEquals(Start.OK, RecordingRules.canStart(sdk, hasLocation = true, hasBackgroundLocation = false, fromBackground = false))
        }
    }

    @Test
    fun phoneRestartOnNewAndroidWithoutAllTheTimeWaitsForTheUser() {
        assertEquals(Start.NEEDS_APP_OPEN, RecordingRules.canStart(34, hasLocation = true, hasBackgroundLocation = false, fromBackground = true))
        assertEquals(Start.NEEDS_APP_OPEN, RecordingRules.canStart(30, hasLocation = true, hasBackgroundLocation = false, fromBackground = true))
        assertEquals(Start.OK, RecordingRules.canStart(34, hasLocation = true, hasBackgroundLocation = true, fromBackground = true))
        assertEquals(Start.OK, RecordingRules.canStart(29, hasLocation = true, hasBackgroundLocation = false, fromBackground = true))
    }

    @Test
    fun allTheTimeIsAskedOnlyWhereItExistsAndIsListed() {
        assertTrue(RecordingRules.shouldAskBackgroundLocation(29, declaredInManifest = true, alreadyGranted = false))
        assertFalse(RecordingRules.shouldAskBackgroundLocation(34, declaredInManifest = false, alreadyGranted = false))
        assertFalse(RecordingRules.shouldAskBackgroundLocation(28, declaredInManifest = true, alreadyGranted = false))
        assertFalse(RecordingRules.shouldAskBackgroundLocation(34, declaredInManifest = true, alreadyGranted = true))
    }

    @Test
    fun pausedNotesGoAwayWhenRecordingRunsAgain() {
        assertEquals(null, RecordingRules.noteAfterRecordingStarts(RecordingRules.NOTE_LOCATION_MISSING))
        assertEquals(null, RecordingRules.noteAfterRecordingStarts(RecordingRules.NOTE_PAUSED))
        assertEquals(null, RecordingRules.noteAfterRecordingStarts(RecordingRules.NOTE_COULD_NOT_START))
        assertEquals(null, RecordingRules.noteAfterRecordingStarts(null))
        // A storage warning is still true after a start: it stays until dismissed.
        val storage = "Couldn't save some recorded positions"
        assertEquals(storage, RecordingRules.noteAfterRecordingStarts(storage))
    }

    @Test
    fun theServiceShowsTheSameNoteTheRuleClears() {
        assertEquals(RecordingRules.NOTE_LOCATION_MISSING, VoyageLoggerService.LOCATION_MISSING)
    }
}
