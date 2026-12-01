package com.trozovka.pocketvdr.core.export

import com.trozovka.pocketvdr.core.data.FixEntity
import com.trozovka.pocketvdr.core.data.FlagEventEntity
import com.trozovka.pocketvdr.core.ui.thin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackFilesTest {
    private val t0 = 1_796_169_600_000L // 2026-12-02T00:00:00Z

    private fun fix(i: Int) = FixEntity(
        voyageId = 1, timestampMillis = t0 + i * 30_000L, latitude = 14.5 + i * 0.001, longitude = 120.9 - i * 0.001,
        speedMetersPerSecond = 6.173f, headingDegrees = 225f, satellitesUsed = 11,
    )

    @Test
    fun kmlHasTheTrackInGoogleEarthOrderAndTheIncidentAsAPin() {
        val fixes = List(3) { fix(it) }
        val flags = listOf(FlagEventEntity(voyageId = 1, timestampMillis = t0 + 45_000L, latitude = 14.501, longitude = 120.899, note = "Near miss <tug> & barge"))
        val kml = KmlExporter.build("PocketVDR test", fixes, flags)
        assertTrue(kml.startsWith("<?xml"))
        assertTrue(kml.contains("<kml xmlns=\"http://www.opengis.net/kml/2.2\">"))
        // KML wants longitude first, then latitude
        assertTrue(kml.contains("120.9,14.5,0"))
        assertTrue(kml.contains("<LineString>"))
        assertTrue(kml.contains("Near miss &lt;tug&gt; &amp; barge"))
        assertTrue(kml.contains("<Point><coordinates>120.899,14.501,0</coordinates></Point>"))
        assertTrue(kml.trimEnd().endsWith("</kml>"))
        // well-formed XML
        javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(kml.byteInputStream())
    }

    /** Writes sample files (Manila Bay towards Corregidor, 2 hours) to try in Google Earth and OpenCPN. */
    @Test
    fun writeSampleFiles() {
        val fixes = List(240) { i ->
            FixEntity(voyageId = 1, timestampMillis = t0 + i * 30_000L, latitude = 14.55 - i * 0.00075, longitude = 120.90 - i * 0.00125, speedMetersPerSecond = 6.2f, headingDegrees = 238f, satellitesUsed = 12)
        }
        val flags = listOf(FlagEventEntity(voyageId = 1, timestampMillis = t0 + 3_600_000L, latitude = fixes[120].latitude, longitude = fixes[120].longitude, note = "Sample incident: fishing boat crossed close ahead"))
        val dir = java.io.File("build/sample-track").apply { mkdirs() }
        java.io.File(dir, "PocketVDR_sample.kml").writeText(KmlExporter.build("PocketVDR sample", fixes, flags))
        java.io.File(dir, "PocketVDR_sample.gpx").writeText(GpxExporter.build("PocketVDR sample", fixes, flags))
        java.io.File(dir, "PocketVDR_sample.csv").writeText(CsvExporter.build(fixes, flags))
        assertTrue(java.io.File(dir, "PocketVDR_sample.kml").length() > 5000)
    }

    @Test
    fun kmlWithNoPositionsIsStillAValidFile() {
        val kml = KmlExporter.build("empty", emptyList(), emptyList())
        javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(kml.byteInputStream())
    }

    @Test
    fun csvHasOneLinePerPositionInUtcWithSpeedInKnots() {
        val csv = CsvExporter.build(List(3) { fix(it) }, listOf(FlagEventEntity(voyageId = 1, timestampMillis = t0 + 31_000L, latitude = null, longitude = null, note = "Engine \"stop\"")))
        val lines = csv.trimEnd().split("\r\n")
        assertEquals(4, lines.size)
        assertEquals("UTC time,Latitude,Longitude,Speed (kn),Heading (deg),Satellites,Incident note", lines[0])
        assertEquals("2026-12-02T00:00:00Z,14.500000,120.900000,12.0,225,11,\"\"", lines[1])
        // the incident at 00:00:31 is written on the next position, 00:01:00, with quotes doubled
        assertEquals("2026-12-02T00:00:30Z,14.501000,120.899000,12.0,225,11,\"\"", lines[2])
        assertTrue(lines[3].endsWith(",\"INCIDENT: Engine \"\"stop\"\"\""))
    }

    @Test
    fun thinningKeepsFirstAndLastAndTheNumberAsked() {
        val all = List(100_001) { fix(it) }
        val out = thin(all, 20_000)
        assertEquals(20_000, out.size)
        assertEquals(all.first(), out.first())
        assertEquals(all.last(), out.last())
        assertTrue(out.zipWithNext().all { (a, b) -> b.timestampMillis > a.timestampMillis })
        assertEquals(50, thin(all.take(50), 20_000).size) // a short track is left alone
    }

    @Test
    fun sixMonthsAtThirtySecondsIsAboutHalfAMillionPositions() {
        // the figure behind "about 100 MB for a six-month contract" must be checked on a phone;
        // this only pins the count the estimate starts from
        assertEquals(518_400, 180 * 24 * 3600 / 30)
    }
}
