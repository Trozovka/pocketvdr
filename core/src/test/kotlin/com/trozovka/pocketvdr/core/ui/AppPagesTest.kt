package com.trozovka.pocketvdr.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPagesTest {
    @Test
    fun directDownloadBuildOpensTheGithubReleases() {
        assertFalse(AppPages.isPlayBuild("com.trozovka.pocketvdr.lite"))
        assertEquals(
            listOf("https://github.com/Trozovka/pocketvdr/releases/latest"),
            AppPages.updatePages("com.trozovka.pocketvdr.lite"),
        )
    }

    @Test
    fun playBuildOpensItsOwnPlayPageThenTheWebPage() {
        assertTrue(AppPages.isPlayBuild("com.trozovka.pocketvdr.play"))
        assertEquals(
            listOf(
                "market://details?id=com.trozovka.pocketvdr.play",
                "https://play.google.com/store/apps/details?id=com.trozovka.pocketvdr.play",
            ),
            AppPages.updatePages("com.trozovka.pocketvdr.play"),
        )
    }

    @Test
    fun onlyAPackageEndingInPlayCountsAsThePlayBuild() {
        assertFalse(AppPages.isPlayBuild("com.trozovka.playground"))
        assertFalse(AppPages.isPlayBuild("com.trozovka.pocketvdr.play.debug"))
        assertFalse(AppPages.isPlayBuild(""))
    }

    @Test
    fun suggestionMailCarriesAppNameAndVersion() {
        assertEquals("PocketVDR v1.2.3: suggestion", AppPages.suggestionSubject("PocketVDR", "1.2.3"))
        assertEquals(
            "mailto:hello@captainmunar.com?subject=PocketVDR%20v1.2.3%3A%20suggestion",
            AppPages.suggestionMail("PocketVDR", "1.2.3"),
        )
    }
}
