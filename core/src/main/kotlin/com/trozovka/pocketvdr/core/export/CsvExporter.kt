package com.trozovka.pocketvdr.core.export

import com.trozovka.pocketvdr.core.data.FixEntity
import com.trozovka.pocketvdr.core.data.FlagEventEntity
import java.time.Instant
import java.util.Locale

/** The positions as a list that opens in Excel or LibreOffice: one line per position, times in UTC. */
object CsvExporter {

    fun build(fixes: List<FixEntity>, flags: List<FlagEventEntity>): String {
        val b = StringBuilder()
        b.append("UTC time,Latitude,Longitude,Speed (kn),Heading (deg),Satellites,Incident note\r\n")
        val notes = flags.sortedBy { it.timestampMillis }
        var n = 0
        fixes.forEach { fix ->
            // an incident is written on the first position at or after its time
            var note = ""
            while (n < notes.size && notes[n].timestampMillis <= fix.timestampMillis) {
                note = (if (note.isEmpty()) "" else "$note; ") + "INCIDENT" + (notes[n].note?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: "")
                n++
            }
            b.append(Instant.ofEpochMilli(fix.timestampMillis).toString()).append(',')
            b.append(String.format(Locale.US, "%.6f,%.6f,", fix.latitude, fix.longitude))
            b.append(fix.speedMetersPerSecond?.let { String.format(Locale.US, "%.1f", it * 1.943844f) } ?: "").append(',')
            b.append(fix.headingDegrees?.let { String.format(Locale.US, "%.0f", it) } ?: "").append(',')
            b.append(fix.satellitesUsed?.toString() ?: "").append(',')
            b.append('"').append(note.replace("\"", "\"\"")).append('"').append("\r\n")
        }
        return b.toString()
    }
}
