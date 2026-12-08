package com.trozovka.pocketvdr.core.ui

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.trozovka.pocketvdr.core.entitlement.EntitlementHost
import com.trozovka.pocketvdr.core.logging.VoyageLoggerService
import com.trozovka.pocketvdr.core.util.appDisplayName
import com.trozovka.pocketvdr.core.util.appVersionName
import com.trozovka.pocketvdr.core.util.formatDurationShort
import com.trozovka.pocketvdr.core.util.formatLatDegMin
import com.trozovka.pocketvdr.core.util.formatLonDegMin
import kotlinx.coroutines.delay

@Composable
fun MainScreen(
    onStartRequested: () -> Unit,
    onStopRequested: () -> Unit,
    onSendTrack: () -> Unit = {},
    onFlagTapped: () -> Unit,
    onNoteSaved: (flagId: Long, note: String) -> Unit,
    onViewVoyages: () -> Unit,
    onOpenSettings: () -> Unit,
    permissionMessage: String? = null,
    onDismissPermissionMessage: () -> Unit = {},
) {
    val context = LocalContext.current
    val isRunning by VoyageLoggerService.isRunning.collectAsState()
    val startTimeMillis by VoyageLoggerService.startTimeMillis.collectAsState()
    val fixCount by VoyageLoggerService.fixCount.collectAsState()
    val latestFix by VoyageLoggerService.latestFix.collectAsState()
    val lastFlagId by VoyageLoggerService.lastFlagId.collectAsState()
    val loggingError by VoyageLoggerService.errorMessage.collectAsState()

    var showNoteDialog by remember { mutableStateOf(false) }
    var showStopDialog by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(lastFlagId) {
        if (lastFlagId != null) {
            noteText = ""
            showNoteDialog = true
        }
    }

    LaunchedEffect(Unit) {
        statusMessage = EntitlementHost.current().statusMessage(System.currentTimeMillis())
    }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            nowMillis = System.currentTimeMillis()
            delay(1000)
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        // safeDrawingPadding: newer Android draws apps under the status/navigation bars (edge-to-edge).
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding().sideCutoutPadding()) {
        // Header: app name centered and bold, version small below, Settings gear on the right.
        Box(modifier = Modifier.fillMaxWidth().background(TealBar).statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp)) {
            Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(appDisplayName(context), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                Text("v${appVersionName(context)}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.align(Alignment.CenterEnd)) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
            }
        }
        val joinWords: @Composable () -> Unit = {
                // First thing on the screen: what the app is, in one sentence. The rest is in How to use.
                Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your own record of the voyage", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("The phone saves the ship's position and time, offline.", style = MaterialTheme.typography.bodyLarge)
                }
        }
        val joinStart: @Composable () -> Unit = {
                Button(onClick = onStartRequested, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text("I HAVE JOINED THE SHIP: START RECORDING", fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                }
                // The status, right under the button.
                Text("Not recording", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
        val joinDays: @Composable () -> Unit = {
                Button(onClick = onViewVoyages, colors = ButtonDefaults.buttonColors(containerColor = QuietButton, contentColor = Color.White), modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text("Recorded days", fontWeight = FontWeight.Bold)
                }
        }
        val recStatus: @Composable () -> Unit = {
                val days = startTimeMillis?.let { ((nowMillis - it) / 86_400_000L).toInt() } ?: 0
                // The state and the Stop control on one line, so recording can always be stopped from here.
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("RECORDING", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = RecordingGreen)
                    OutlinedButton(
                        onClick = { showStopDialog = true },
                        border = androidx.compose.foundation.BorderStroke(2.dp, Orange),
                    ) {
                        Text("STOP", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                startTimeMillis?.let {
                    Text(
                        "since ${com.trozovka.pocketvdr.core.util.formatLocalTimestamp(it).dropLast(3)}" + if (days >= 1) " ($days day${if (days == 1) "" else "s"})" else "",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                val fixForDisplay = latestFix
                if (fixForDisplay != null) {
                    val age = ((nowMillis - fixForDisplay.timestampMillis) / 1000).coerceAtLeast(0)
                    val ageText = if (age < 90) "$age second${if (age == 1L) "" else "s"}" else "${age / 60} minutes"
                    Text("Last position $ageText ago", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    // Lat and Lon stay whole: on a narrow phone Lon moves to the next line after the comma.
                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        Text("${formatLatDegMin(fixForDisplay.latitude)}, ", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        Text(formatLonDegMin(fixForDisplay.longitude), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                } else {
                    Text("Waiting for the first GPS position. Near a window or on deck is best.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                }

        }
        val recButtons: @Composable () -> Unit = {
                Button(
                    onClick = onFlagTapped,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                ) {
                    Text("MARK AN INCIDENT NOW", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Button(onClick = onSendTrack, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Text("SEND THE TRACK TO OPENCPN OR GOOGLE EARTH", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
                Button(onClick = onViewVoyages, colors = ButtonDefaults.buttonColors(containerColor = QuietButton, contentColor = Color.White), modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Text("Recorded days", fontWeight = FontWeight.Bold)
                }
        }
        val notes: @Composable () -> Unit = {
            permissionMessage?.let { message ->
                Text(
                    message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
                TextButton(onClick = onDismissPermissionMessage) {
                    Text("OK")
                }
            }

            if (statusMessage.isNotBlank()) {
                Text(
                    statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            loggingError?.let { message ->
                Text(
                    message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
                TextButton(onClick = { VoyageLoggerService.acknowledgeError() }) {
                    Text("Dismiss")
                }
            }
        }
        val cfg = androidx.compose.ui.platform.LocalConfiguration.current
        if (cfg.screenWidthDp > cfg.screenHeightDp && cfg.screenWidthDp >= 560) {
            // Phone held sideways: the words on the left, the buttons on the right.
            androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxSize()) {
                androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val room = maxHeight - 32.dp
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, top = 16.dp, end = 12.dp, bottom = 16.dp),
                    ) {
                        // The drawing shows only when it fits without scrolling.
                        DrawingIfRoom(room) {
                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (!isRunning) joinWords() else recStatus()
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 12.dp, top = 0.dp, end = 24.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (!isRunning) { joinStart(); joinDays() } else recButtons()
                    notes()
                }
            }
        } else {
        // Upright: drawing, then the words or the RECORDING line, then the buttons. On a tall
        // screen the three parts sit in the middle with even gaps instead of crowding the top.
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = screenHeight)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            ) {
                MainDrawing()
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!isRunning) joinWords() else recStatus()
                }
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!isRunning) { joinStart(); joinDays() } else recButtons()
                    notes()
                }
            }
        }
        }
        }
    }

    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text("Stop recording?") },
            text = { Text("The recorded days stay on the phone. Tap START to record again.") },
            confirmButton = {
                Button(onClick = {
                    showStopDialog = false
                    onStopRequested()
                }) { Text("Stop") }
            },
            dismissButton = {
                TextButton(onClick = { showStopDialog = false }) { Text("Keep recording") }
            },
        )
    }

    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = {
                showNoteDialog = false
                VoyageLoggerService.acknowledgeFlag()
            },
            title = { Text("Incident marked") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Optional note") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    lastFlagId?.let { onNoteSaved(it, noteText) }
                    showNoteDialog = false
                    VoyageLoggerService.acknowledgeFlag()
                }) {
                    Text("Save note")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showNoteDialog = false
                    VoyageLoggerService.acknowledgeFlag()
                }) {
                    Text("Skip")
                }
            },
        )
    }
}

/** Keeps the page clear of the camera cut-out when the phone is held sideways. The top is left alone. */
@Composable
private fun Modifier.sideCutoutPadding(): Modifier = this.then(
    Modifier.windowInsetsPadding(
        androidx.compose.foundation.layout.WindowInsets.displayCutout.only(androidx.compose.foundation.layout.WindowInsetsSides.Horizontal),
    ),
)
