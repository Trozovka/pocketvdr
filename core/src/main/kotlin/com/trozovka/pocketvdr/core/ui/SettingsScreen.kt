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
import com.trozovka.pocketvdr.core.entitlement.EntitlementHost
import com.trozovka.pocketvdr.core.settings.AppPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, nightScreen: Boolean, onNightScreenChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    var intervalSeconds by remember { mutableIntStateOf(preferences.logIntervalSeconds) }
    var statusMessage by remember { mutableStateOf("") }
    var showHowTo by remember { mutableStateOf(false) }
    if (showHowTo) {
        HowToScreen(onBack = { showHowTo = false })
        return
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        statusMessage = EntitlementHost.current().statusMessage(System.currentTimeMillis())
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
                SettingsRowButton("How to use") { showHowTo = true }
                UpdateAndSuggestRows(appDisplayName(context), appVersionName(context))
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(statusMessage, style = MaterialTheme.typography.bodyMedium)

                Text(
                    "Log interval: ${intervalSeconds}s",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 24.dp),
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

                EntitlementHost.current().SettingsExtras()

                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                Text("About", fontWeight = FontWeight.Bold)
                Text("${appDisplayName(context)} v${appVersionName(context)}", style = MaterialTheme.typography.bodySmall)
                Text(
                    "A personal voyage recorder: it logs your position, speed, heading and altitude offline, " +
                        "so you have your own record of the voyage. No account, no ads, nothing leaves your phone unless you export it.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text("Made by a Master Mariner for seafarers. Developer: John Winsome Munar.", style = MaterialTheme.typography.bodySmall)
                AboutWebsiteAndEmail(MaterialTheme.typography.bodySmall)
                Text("GitHub: github.com/Trozovka", style = MaterialTheme.typography.bodySmall)
                // The one place the app carries this note.
                Text(
                    "A personal record. Not a type-approved VDR or S-VDR under SOLAS.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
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
        HowToCard("When you join the ship", listOf("Tap I HAVE JOINED THE SHIP: START RECORDING."), number = 1),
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
                "After the phone restarts, open the app once to check it says RECORDING.",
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
                "Tap SEND THE TRACK TO OPENCPN OR GOOGLE EARTH.",
                "Choose the last 12 hours, 24 hours or 2 days.",
                "For one chosen day, open Recorded days and tap the share arrow beside it.",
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
                "One line for each day. The bin deletes that day.",
                "Delete all recorded days clears the phone.",
                "In Settings, Keep decides how much stays: all days, or the last 30 days, 7 days or 24 hours.",
            ),
        ),
        HowToCard(
            "When you sign off",
            listOf(
                "Tap STOP beside RECORDING. The recorded days stay on the phone.",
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
        HowToCard(
            "Free and Pro",
            listOf(
                "Free: recording always works. The first 30 days you can look back at everything; after that, " +
                    "you can look back at and export the last 24 hours or the current voyage.",
                "Pro (one payment): look back at and export all your voyages, forever.",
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
