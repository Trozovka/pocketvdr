package com.trozovka.pocketvdr.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.TopAppBarDefaults
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.font.FontWeight
import com.trozovka.pocketvdr.core.util.appDisplayName
import com.trozovka.pocketvdr.core.util.appVersionName
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.trozovka.pocketvdr.core.settings.AppPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    nightScreen: Boolean,
    onNightScreenChange: (Boolean) -> Unit,
    onOpenDays: () -> Unit,
    onSendTrack: () -> Unit,
) {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    var intervalSeconds by remember { mutableIntStateOf(preferences.logIntervalSeconds) }
    var showHowTo by remember { mutableStateOf(false) }
    if (showHowTo) {
        HowToScreen(onBack = { showHowTo = false })
        return
    }
    var showAbout by remember { mutableStateOf(false) }
    if (showAbout) {
        AboutScreen(onBack = { showAbout = false })
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TealBar, titleContentColor = Color.White, navigationIconContentColor = Color.White, actionIconContentColor = Color.White),
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Surface(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                SettingsRowButton("Recorded days", onOpenDays)
                SettingsRowButton("Send the track to OpenCPN or Google Earth", onSendTrack)
                SettingsRowButton("How to use") { showHowTo = true }
                UpdateAndSuggestRows(appDisplayName(context), appVersionName(context))
                SettingsRowButton("About") { showAbout = true }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Text(
                    "Log interval: ${intervalSeconds}s",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Slider(
                    value = intervalSeconds.toFloat(),
                    onValueChange = {
                        intervalSeconds = it.toInt()
                        preferences.logIntervalSeconds = intervalSeconds
                    },
                    valueRange = AppPreferences.MIN_LOG_INTERVAL_SECONDS.toFloat()..AppPreferences.MAX_LOG_INTERVAL_SECONDS.toFloat(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "How often a position is saved. 30 seconds is right for a ship. It takes effect the next time recording starts.",
                    style = MaterialTheme.typography.bodySmall,
                )

                Text("Keep", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 24.dp))
                Text(
                    "How much of the record stays on the phone. Older days delete themselves.",
                    style = MaterialTheme.typography.bodySmall,
                )
                var keepDays by remember { mutableIntStateOf(preferences.keepDays) }
                AppPreferences.KEEP_CHOICES.forEach { (days, label) ->
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            keepDays = days
                            preferences.keepDays = days
                        },
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.RadioButton(selected = keepDays == days, onClick = {
                            keepDays = days
                            preferences.keepDays = days
                        })
                        Text(label)
                    }
                }

                NightScreenRow(nightScreen) { on ->
                    onNightScreenChange(on)
                    android.widget.Toast.makeText(context, if (on) "Night screen on" else "Day screen on", android.widget.Toast.LENGTH_SHORT).show()
                }

            }
        }
    }
}

/** One on/off line: Night screen. Tapping the words or the switch does the same. */
@Composable
private fun NightScreenRow(on: Boolean, onChange: (Boolean) -> Unit) {
    // By day the switch's grey parts are made darker, so the off position is clear on white.
    val switchColors = if (LocalScreenColors.current.night) {
        SwitchDefaults.colors()
    } else {
        SwitchDefaults.colors(
            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
            uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
            .heightIn(min = 52.dp)
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text("Night screen", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = null, colors = switchColors)
    }
}

/** About: its own page, opened from the About line in Settings. Text in reading size, one fact a line. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val body = MaterialTheme.typography.bodyLarge
    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TealBar, titleContentColor = Color.White, navigationIconContentColor = Color.White),
                title = { Text("About") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Surface(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                Text("${appDisplayName(context)} v${appVersionName(context)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "A personal voyage recorder: it logs your position, speed, heading and altitude offline, " +
                        "so you have your own record of the voyage. Free: every recorded day can be sent. " +
                        "No account, no ads, no internet, nothing leaves your phone unless you send it.",
                    style = body,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text("Made by a Master Mariner for seafarers.", style = body, modifier = Modifier.padding(top = 16.dp))
                Text("Developer: John Winsome Munar.", style = body)
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 12.dp))
                AboutWebsiteAndEmail(body)
                Text("GitHub: github.com/Trozovka", style = body)
                // The one place the app carries this note.
                Text(
                    "A personal record. Not a type-approved VDR or S-VDR under SOLAS.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
        }
    }
}

/** The How to use page: cards swiped sideways. Opened from the first page and from Settings. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowToScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val cards = listOf(
        HowToCard(
            "Your own record of the voyage",
            listOf(
                "The phone saves the ship's position, speed, heading and the time, with no internet, no SIM and no account. Set it and forget it.",
                "Why: after an incident the first question is where the ship was, and when. You then have your own track with exact times, beside the ship's own records.",
            ),
        ),
        HowToCard("When you join the ship", listOf("Tap the round Start button."), number = 1),
        HowToCard(
            "Allow what the phone asks",
            listOf(
                "Allow Location and choose Precise.",
                "Allow Notifications.",
                "When the phone asks about the battery, choose Allow, so Android does not stop the app.",
            ),
            number = 2,
        ),
        HowToCard(
            "That is all",
            listOf(
                "You can lock the phone and use it as usual.",
                "After the phone restarts, open the app once to check it says Recording.",
            ),
            number = 3,
        ),
        HowToCard(
            "If something happens",
            listOf("Tap MARK AN INCIDENT NOW.", "The exact time and position are saved. You can add a short note."),
        ),
        HowToCard(
            "Looking at the track",
            listOf(
                "Open Settings (the gear, top right) and tap Send the track to OpenCPN or Google Earth.",
                "Choose the last 12 hours, 24 hours or 2 days.",
                "For one chosen day, open Recorded days in Settings and tap the share arrow beside it.",
            ),
        ),
        HowToCard(
            "The three files",
            listOf(
                "${SendChoices.GPX}: in OpenCPN use Route and Mark Manager, Tracks, Import GPX.",
                "${SendChoices.KML}.",
                "${SendChoices.CSV}: every position and time.",
            ),
        ),
        HowToCard(
            "Recorded days",
            listOf(
                "In Settings. One line for each day. The bin deletes that day.",
                "Delete all recorded days clears the phone.",
                "In Settings, Keep decides how much stays: all days, or the last 30 days, 7 days or 24 hours.",
            ),
        ),
        HowToCard(
            "When you sign off",
            listOf(
                "Tap the round button to stop. The recorded days stay on the phone.",
                "Send a copy before you delete anything: claims can come months later.",
                "To clear the phone: Recorded days, Delete all recorded days.",
            ),
        ),
        HowToCard(
            "Tips",
            listOf(
                "GPS needs a view of the sky: a cabin with a window is usually enough.",
                "Do not put the app to sleep in the phone's battery settings.",
            ),
        ),
    )
    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TealBar, titleContentColor = Color.White, navigationIconContentColor = Color.White, actionIconContentColor = Color.White),
                title = { Text("How to use") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        HowToPager(cards, onDone = onBack, modifier = Modifier.padding(padding))
    }
}
