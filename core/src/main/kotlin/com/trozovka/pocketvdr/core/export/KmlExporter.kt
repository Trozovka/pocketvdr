package com.trozovka.pocketvdr.core.export

import com.trozovka.pocketvdr.core.data.FixEntity
import com.trozovka.pocketvdr.core.data.FlagEventEntity
import java.time.Instant

/** The track as a KML file: opens in Google Earth (phone, web or desktop) as a line, with marked incidents as pins. */
object KmlExporter {

    fun build(name: String, fixes: List<FixEntity>, flags: List<FlagEventEntity>): String {
        val b = StringBuilder()
        b.append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        b.append("""<kml xmlns="http://www.opengis.net/kml/2.2">""").append('\n')
        b.append("<Document>\n")
        b.append("  <name>${escapeXml(name)}</name>\n")
        b.append("  <Style id=\"track\"><LineStyle><color>ff0000ff</color><width>3</width></LineStyle></Style>\n")
        flags.forEach { flag ->
            val lat = flag.latitude
            val lon = flag.longitude
            if (lat != null && lon != null) {
                b.append("  <Placemark>\n")
                b.append("    <name>${escapeXml("Incident " + isoTime(flag.timestampMillis))}</name>\n")
                if (!flag.note.isNullOrBlank()) b.append("    <description>${escapeXml(flag.note)}</description>\n")
                b.append("    <TimeStamp><when>${isoTime(flag.timestampMillis)}</when></TimeStamp>\n")
                b.append("    <Point><coordinates>$lon,$lat,0</coordinates></Point>\n")
                b.append("  </Placemark>\n")
            }
        }
        if (fixes.isNotEmpty()) {
            b.append("  <Placemark>\n")
            b.append("    <name>${escapeXml("Track " + isoTime(fixes.first().timestampMillis) + " to " + isoTime(fixes.last().timestampMillis))}</name>\n")
            b.append("    <styleUrl>#track</styleUrl>\n")
            b.append("    <LineString><tessellate>1</tessellate><coordinates>\n")
            fixes.forEach { b.append("${it.longitude},${it.latitude},0\n") }
            b.append("    </coordinates></LineString>\n")
            b.append("  </Placemark>\n")
        }
        b.append("</Document>\n</kml>\n")
        return b.toString()
    }

    private fun isoTime(millis: Long): String = Instant.ofEpochMilli(millis).toString()

    private fun escapeXml(text: String): String = text
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
