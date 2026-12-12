package com.trozovka.pocketvdr.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trozovka.pocketvdr.core.data.DaySummary
import com.trozovka.pocketvdr.core.data.FixEntity
import com.trozovka.pocketvdr.core.data.VoyageRepository
import com.trozovka.pocketvdr.core.entitlement.EntitlementHost
import com.trozovka.pocketvdr.core.export.CsvExporter
import com.trozovka.pocketvdr.core.export.ExportFileSharer
import com.trozovka.pocketvdr.core.export.GpxExporter
import com.trozovka.pocketvdr.core.export.KmlExporter
import com.trozovka.pocketvdr.core.util.formatFileTimestamp
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone

private val DAY_FORMAT = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)
private val CLOCK_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private fun clock(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(CLOCK_FORMAT)

/** The three buttons of the Send the track page, word for word. */
object SendChoices {
    const val GPX = "Save as .gpx for OpenCPN"
    const val KML = "Save as .kml for Google Earth"
    const val CSV = "Save as .csv for Excel"
    const val PREPARING = "Preparing..."
}

/** No file sent from the phone holds more positions than this; longer periods are thinned evenly. */
const val MAX_POSITIONS_PER_FILE = 20_000

/** Keeps at most [max] positions, evenly spread, always with the first and the last. */
fun thin(fixes: List<FixEntity>, max: Int = MAX_POSITIONS_PER_FILE): List<FixEntity> {
    if (fixes.size <= max || max < 2) return fixes
    val step = (fixes.size - 1).toDouble() / (max - 1)
    return List(max) { i -> fixes[(i * step).toInt().coerceAtMost(fixes.size - 1)] }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Bar(title: String, onBack: () -> Unit) = TopAppBar(
    colors = TopAppBarDefaults.topAppBarColors(containerColor = TealBar, titleContentColor = Color.White, navigationIconContentColor = Color.White, actionIconContentColor = Color.White),
    title = { Text(title) },
    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") } },
)

/**
 * The record, one line per day. Send a day, delete a day, or delete everything.
 * [onSend] gets the start and end of the day and a label for the file name.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaysScreen(onBack: () -> Unit, onSend: (fromMillis: Long, toMillis: Long, label: String) -> Unit) {
    val context = LocalContext.current
    val repository = remember { VoyageRepository(context) }
    val offset = remember { TimeZone.getDefault().getOffset(System.currentTimeMillis()).toLong() }
    val days by repository.observeDays(offset).collectAsState(initial = emptyList())
    var cutoff by remember { mutableStateOf<Long?>(null) }
    var deleteDay by remember { mutableStateOf<DaySummary?>(null) }
    var deleteAll by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { cutoff = EntitlementHost.current().historicalAccessCutoffMillis(System.currentTimeMillis()) }

    Scaffold(topBar = { Bar("Recorded days", onBack) }) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (days.isEmpty()) {
                Text("Nothing recorded yet. Press the start button on the first page when you join the ship.")
            } else {
                Text("One line for each day. The newest is on top.", style = MaterialTheme.typography.bodySmall)
            }
            days.forEach { day ->
                val locked = cutoff != null && day.lastMillis < cutoff!!
                val date = LocalDate.ofEpochDay(day.day).format(DAY_FORMAT)
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(date, fontWeight = FontWeight.Bold)
                        Text(
                            "${clock(day.firstMillis)} to ${clock(day.lastMillis)}, ${day.count} position${if (day.count == 1) "" else "s"}" + if (locked) "  (sending older days needs Pro)" else "",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    IconButton(enabled = !locked, onClick = { onSend(day.firstMillis, day.lastMillis, LocalDate.ofEpochDay(day.day).toString()) }) {
                        Icon(Icons.Filled.Share, contentDescription = "Send the track of $date")
                    }
                    IconButton(onClick = { deleteDay = day }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete $date")
                    }
                }
                HorizontalDivider()
            }
            if (days.isNotEmpty()) {
                OutlinedButton(onClick = { deleteAll = true }, border = androidx.compose.foundation.BorderStroke(2.dp, LocalScreenColors.current.attentionEdge), modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text("Delete all recorded days", color = LocalScreenColors.current.onAttentionOutlined, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
                Text(
                    "To have old days delete themselves, see Keep in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }

    deleteDay?.let { day ->
        val date = LocalDate.ofEpochDay(day.day).format(DAY_FORMAT)
        AlertDialog(
            onDismissRequest = { deleteDay = null },
            title = { Text("Delete $date?") },
            text = { Text("The ${day.count} position${if (day.count == 1) "" else "s"} of this day are removed from the phone. This cannot be undone.") },
            confirmButton = {
                Button(onClick = {
                    scope.launch { repository.deleteRange(day.firstMillis, day.lastMillis) }
                    deleteDay = null
                }) { Text("Delete this day") }
            },
            dismissButton = { TextButton(onClick = { deleteDay = null }) { Text("Keep") } },
        )
    }
    if (deleteAll) {
        AlertDialog(
            onDismissRequest = { deleteAll = false },
            title = { Text("Delete all recorded days?") },
            text = { Text("Every recorded position and marked incident is removed from the phone. This cannot be undone. Recording, if it is on, carries on from now.") },
            confirmButton = {
                Button(onClick = {
                    scope.launch { repository.deleteEverything() }
                    deleteAll = false
                }) { Text("Delete all") }
            },
            dismissButton = { TextButton(onClick = { deleteAll = false }) { Text("Keep") } },
        )
    }
}

/**
 * Send part of the track: to OpenCPN, to Google Earth, or as a position list.
 * With [fixedFrom] and [fixedTo] (a chosen day, or the whole record) there is no choice of period.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendScreen(onBack: () -> Unit, fixedFrom: Long? = null, fixedTo: Long? = null, fixedLabel: String? = null) {
    val context = LocalContext.current
    val repository = remember { VoyageRepository(context) }
    val scope = rememberCoroutineScope()
    val periods = remember { listOf(12 to "12 hours", 24 to "24 hours", 48 to "2 days") }
    var hours by remember { mutableIntStateOf(24) }
    var cutoff by remember { mutableStateOf<Long?>(null) }
    var count by remember { mutableStateOf<Int?>(null) }
    // The extension of the file being made, so the tapped button shows Preparing... at once.
    var working by remember { mutableStateOf<String?>(null) }
    val busy = working != null
    var message by remember { mutableStateOf<String?>(null) }

    val now = remember(hours) { System.currentTimeMillis() }
    val from = fixedFrom ?: (now - hours * 3_600_000L)
    val to = fixedTo ?: now
    val label = fixedLabel ?: "last-${hours}h"
    // Without the Pro unlock, once the first month is over, only the last 24 hours can be sent.
    val locked = cutoff != null && from < cutoff!! - 60_000L

    LaunchedEffect(Unit) { cutoff = EntitlementHost.current().historicalAccessCutoffMillis(System.currentTimeMillis()) }
    LaunchedEffect(from, to) { count = repository.fixCountInRange(from, to) }

    fun send(extension: String, mime: String, build: (name: String, fixes: List<FixEntity>, flags: List<com.trozovka.pocketvdr.core.data.FlagEventEntity>) -> String) {
        if (busy) return
        working = extension // shows at once, before any file work
        message = null
        scope.launch {
            try {
                // Reading, building and writing the file all happen off the screen's thread,
                // so the page never freezes, even for a long record.
                val intent = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val all = repository.fixesInRange(from, to)
                    if (all.isEmpty()) {
                        null
                    } else {
                        val fixes = thin(all)
                        val name = "PocketVDR_${label}_${formatFileTimestamp(fixes.first().timestampMillis)}"
                        val flags = repository.flagsInRange(from, to)
                        ExportFileSharer.writeAndBuildShareIntent(context, "$name.$extension", build(name, fixes, flags), mime)
                    }
                }
                if (intent == null) {
                    message = "No positions were recorded in this period."
                } else {
                    context.startActivity(intent)
                }
            } catch (e: Exception) {
                message = "The file could not be made. Free some storage on the phone and try again."
            } finally {
                working = null
            }
        }
    }

    Scaffold(topBar = { Bar("Send the track", onBack) }) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (fixedFrom == null) {
                Text("Which part? The last:", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    periods.forEach { (h, text) ->
                        FilterChip(
                            selected = hours == h,
                            onClick = { hours = h },
                            label = { Text(text, maxLines = 1, fontWeight = if (hours == h) FontWeight.Bold else FontWeight.Normal) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = androidx.compose.ui.graphics.Color.White,
                            ),
                        )
                    }
                }
                Text("For one chosen day, go back and open Recorded days.", style = MaterialTheme.typography.bodySmall)
            } else {
                Text(if (fixedLabel == "whole-record") "The whole record" else "Day $fixedLabel", fontWeight = FontWeight.Bold)
            }
            count?.let { n ->
                Text(
                    if (n == 0) "No positions in this period." else "$n position${if (n == 1) "" else "s"}" + if (n > MAX_POSITIONS_PER_FILE) ". The file will hold $MAX_POSITIONS_PER_FILE of them, evenly spread." else ".",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (locked) {
                Text(
                    "Free sends the last 24 hours. Pro sends any day and the whole record.",
                    color = MaterialTheme.colorScheme.error,
                )
            }
            val can = !locked && !busy && (count ?: 0) > 0
            // The tapped button keeps its colour and reads Preparing... while the file is made.
            @Composable
            fun SendButton(extension: String, label: String, onClick: () -> Unit) {
                val mine = working == extension
                Button(
                    enabled = can || mine,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { if (!busy) onClick() },
                ) {
                    if (mine) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.padding(end = 10.dp).size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    }
                    Text(if (mine) SendChoices.PREPARING else label)
                }
            }
            SendButton("gpx", SendChoices.GPX) {
                send("gpx", "application/gpx+xml") { name, fixes, flags -> GpxExporter.build(name, fixes, flags) }
            }
            Text("In OpenCPN: Route and Mark Manager, Tracks, Import GPX.", style = MaterialTheme.typography.bodySmall)

            SendButton("kml", SendChoices.KML) {
                send("kml", "application/vnd.google-earth.kml+xml") { name, fixes, flags -> KmlExporter.build(name, fixes, flags) }
            }
            Text("Opens in Google Earth on the phone or on a computer.", style = MaterialTheme.typography.bodySmall)

            SendButton("csv", SendChoices.CSV) {
                send("csv", "text/csv") { _, fixes, flags -> CsvExporter.build(fixes, flags) }
            }
            Text("Time (UTC), latitude, longitude, speed, heading.", style = MaterialTheme.typography.bodySmall)

            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}
