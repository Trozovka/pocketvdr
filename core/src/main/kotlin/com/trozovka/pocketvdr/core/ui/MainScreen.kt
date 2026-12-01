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
import com.trozovka.pocketvdr.core.util.formatLatLon
import kotlinx.coroutines.delay

@Composable
fun MainScreen(
    onStartRequested: () -> Unit,
    onStopRequested: () -> Unit,
    onStopAndDelete: () -> Unit = {},
    onSendTrack: () -> Unit = {},
    onSaveCopy: () -> Unit = {},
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
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            if (!isRunning) {
                // First thing on the screen: what the app is, why, and the one button.
                Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your own record of the voyage", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Set it and forget it. Press the button when you join the ship. Press stop when you sign off.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Button(onClick = onStartRequested, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                    Text("I HAVE JOINED THE SHIP: START RECORDING", fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                }
                Text(
                    "Records position, speed, heading and time. Uses no mobile data.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text(
                    "Why: after an incident the first question is where the ship was, and when. If the ship's VDR data was not saved in time, " +
                        "or the VDR was not working, you still have your own track.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Button(onClick = onViewVoyages, colors = ButtonDefaults.buttonColors(containerColor = QuietButton, contentColor = Color.White), modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                    Text("Recorded days", fontWeight = FontWeight.Bold)
                }
            } else {
                val days = startTimeMillis?.let { ((nowMillis - it) / 86_400_000L).toInt() } ?: 0
                Text("RECORDING", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = RecordingGreen)
                startTimeMillis?.let {
                    Text(
                        "since ${com.trozovka.pocketvdr.core.util.formatLocalTimestamp(it).dropLast(3)}" + if (days >= 1) " ($days day${if (days == 1) "" else "s"})" else "",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                val fixForDisplay = latestFix
                if (fixForDisplay != null) {
                    val age = ((nowMillis - fixForDisplay.timestampMillis) / 1000).coerceAtLeast(0)
                    Text(
                        "Last position ${if (age < 90) "$age seconds" else "${age / 60} minutes"} ago: ${formatLatLon(fixForDisplay.latitude, fixForDisplay.longitude)}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                } else {
                    Text("Waiting for the first GPS position. Near a window or on deck is best.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                }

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
                Text(
                    "If the ship's VDR data was not saved in time, or the VDR was not working: you have your own track. " +
                        "Open it in OpenCPN or Google Earth.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 16.dp),
                )
                OutlinedButton(
                    onClick = { showStopDialog = true },
                    border = androidx.compose.foundation.BorderStroke(2.dp, Orange),
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                ) {
                    Text("I am leaving the ship: stop recording", color = Color.White, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }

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
                    modifier = Modifier.padding(top = 16.dp),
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
        }
    }

    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text("Stop recording and clear this phone?") },
            text = { Text("This stops recording and deletes all recorded days from the phone. Claims and questions can come months after you sign off: save a copy first if you may need the record.") },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    Button(onClick = {
                        showStopDialog = false
                        onSaveCopy()
                    }) { Text("Save a copy first") }
                    TextButton(onClick = {
                        showStopDialog = false
                        onStopAndDelete()
                    }) { Text("Stop and delete") }
                    TextButton(onClick = { showStopDialog = false }) { Text("Cancel") }
                }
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
