package com.trozovka.pocketvdr.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Trozovka maritime apps. Two looks: Day (white, the default, readable in sunlight) and
// Night (the calm dark look, easy on the eyes on a dark bridge).
// Teal = on / OK / navigation bar. Orange = attention only (alarm, stop, problems).
val TealBar = Color(0xFF00695C)
val Teal = Color(0xFF26A69A)
val Orange = Color(0xFFF4511E)
val Slate = Color(0xFF263238)
val SlateRaised = Color(0xFF2E3C43)
val OnDark = Color(0xFFECEFF1)
val OnDarkMuted = Color(0xFFB0BEC5)
// Clear on the dark background in a dim cabin and in daylight.
val RecordingGreen = Color(0xFF69F0AE)
val QuietButton = Color(0xFF546E7A)

// Day colours.
val DayText = Color(0xFF1B2B2E)
val DayTextMuted = Color(0xFF546E7A)
val DayRaised = Color(0xFFF4F7F7)
val DayPaleTeal = Color(0xFFE6F2F0)
val DayOutline = Color(0xFFB0BEC5)
// Darker orange: 5.0:1 on white, so orange words and lines pass contrast (#D84315 is 4.4:1).
val DayOrange = Color(0xFFC9400F)
// Dark green: the bright night green cannot be read on white.
val DayRecordingGreen = Color(0xFF2E7D32)

private val TrozovkaDark = darkColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Teal,
    onSecondary = Color.White,
    tertiary = Orange,
    background = Slate,
    onBackground = OnDark,
    surface = Slate,
    onSurface = OnDark,
    surfaceVariant = SlateRaised,
    onSurfaceVariant = OnDarkMuted,
    error = Orange,
    onError = Color.White,
    outline = Color(0xFF90A4AE),
)

private val TrozovkaLight = lightColorScheme(
    primary = TealBar,
    onPrimary = Color.White,
    primaryContainer = DayPaleTeal,
    onPrimaryContainer = DayText,
    inversePrimary = Color(0xFF80CBC4),
    secondary = TealBar,
    onSecondary = Color.White,
    secondaryContainer = DayPaleTeal,
    onSecondaryContainer = DayText,
    tertiary = DayOrange,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFBE9E7),
    onTertiaryContainer = Color(0xFFBF360C),
    background = Color.White,
    onBackground = DayText,
    surface = Color.White,
    onSurface = DayText,
    surfaceVariant = DayPaleTeal,
    onSurfaceVariant = DayTextMuted,
    surfaceTint = TealBar,
    inverseSurface = Slate,
    inverseOnSurface = OnDark,
    error = DayOrange,
    onError = Color.White,
    errorContainer = Color(0xFFFBE9E7),
    onErrorContainer = Color(0xFFBF360C),
    outline = DayOutline,
    outlineVariant = Color(0xFFCFD8DC),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFDDE3E3),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = DayRaised,
    surfaceContainer = DayRaised,
    surfaceContainerHigh = DayRaised,
    surfaceContainerHighest = DayPaleTeal,
)

/** The few colours Material has no slot for. Night values are exactly the old dark look. */
@Immutable
class ScreenColors(
    val night: Boolean,
    /** The word RECORDING. */
    val recording: Color,
    /** Second buttons (Recorded days, Settings rows): fill, words and edge. */
    val quietButton: Color,
    val onQuietButton: Color,
    val quietButtonEdge: Color?,
    /** Filled orange buttons with white words (MARK AN INCIDENT NOW). */
    val attentionFill: Color,
    /** Orange-edged buttons (STOP, Delete all): the edge and the words. */
    val attentionEdge: Color,
    val onAttentionOutlined: Color,
)

private val NightScreenColors = ScreenColors(
    night = true,
    recording = RecordingGreen,
    quietButton = QuietButton,
    onQuietButton = Color.White,
    quietButtonEdge = null,
    attentionFill = Orange,
    attentionEdge = Orange,
    onAttentionOutlined = Color.White,
)

private val DayScreenColors = ScreenColors(
    night = false,
    recording = DayRecordingGreen,
    quietButton = Color.White,
    onQuietButton = TealBar,
    quietButtonEdge = TealBar,
    attentionFill = Orange,
    attentionEdge = DayOrange,
    onAttentionOutlined = DayOrange,
)

val LocalScreenColors = staticCompositionLocalOf { DayScreenColors }

/** Colours and edge for second buttons: grey filled at night, white with a teal edge by day. */
@Composable
fun quietButtonColors(): ButtonColors {
    val c = LocalScreenColors.current
    return ButtonDefaults.buttonColors(containerColor = c.quietButton, contentColor = c.onQuietButton)
}

@Composable
fun quietButtonBorder(): BorderStroke? = LocalScreenColors.current.quietButtonEdge?.let { BorderStroke(2.dp, it) }

@Composable
fun TrozovkaTheme(night: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalScreenColors provides if (night) NightScreenColors else DayScreenColors) {
        MaterialTheme(colorScheme = if (night) TrozovkaDark else TrozovkaLight) { TabletFit(content) }
    }
}

/**
 * Tablets: the screens were laid out for a phone, so on a big screen they looked thin and empty.
 * Here everything is drawn larger (as if the screen were about 480 dp wide), so a tablet shows
 * the same screen as a phone, only bigger. Phones are not touched.
 */
@Composable
fun TabletFit(content: @Composable () -> Unit) {
    val sw = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp
    if (sw < 600) { content(); return }
    val k = (sw / 480f).coerceIn(1f, 1.7f)
    val d = androidx.compose.ui.platform.LocalDensity.current
    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density * k, d.fontScale),
        content = content,
    )
}
