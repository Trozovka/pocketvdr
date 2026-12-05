package com.trozovka.pocketvdr.core.entitlement

import androidx.compose.runtime.Composable

/**
 * The difference between free and Pro lives entirely behind this interface, so :core never links
 * against Google Play Billing. Each build installs its own implementation at runtime from its
 * Application subclass.
 *
 * Marked suspend since the Google Play build asks Google Play whether the Pro unlock is owned;
 * the free implementation never actually suspends, it's just pure local arithmetic against a
 * first-launch timestamp.
 */
interface EntitlementManager {
    val tierName: String

    /**
     * Null means unlimited historical access (Pro unlocked, or still inside the first 30 days
     * window). A non-null value means voyages that started before this cutoff are locked for
     * review/export -- logging itself is never gated by this, only reviewing/exporting old data.
     */
    suspend fun historicalAccessCutoffMillis(nowMillis: Long): Long?

    /** One-line status shown on the main screen -- trial countdown, or the lapsed-tier message. */
    suspend fun statusMessage(nowMillis: Long): String

    /** Extension point for tier-specific settings UI (e.g. the Buy Pro button of the Google Play build) without forking the shared Settings screen. */
    @Composable
    fun SettingsExtras() {}
}
