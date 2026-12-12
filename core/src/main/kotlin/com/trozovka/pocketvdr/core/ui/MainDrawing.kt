package com.trozovka.pocketvdr.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.trozovka.pocketvdr.core.R

/**
 * The small drawing at the top of the main page. Asked for by a tester (6 Dec 2026), so the page
 * does not look like a settings page. It is only a picture: screen readers skip it.
 */
@Composable
fun MainDrawing(modifier: Modifier = Modifier) {
    // Position AND time: each ring on the track carries the time it was saved; the orange dot is now.
    Box(modifier = modifier.fillMaxWidth().padding(bottom = 8.dp).height(DRAWING_HEIGHT)) {
        Image(
            painter = painterResource(if (LocalScreenColors.current.night) R.drawable.main_drawing else R.drawable.main_drawing_day),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        TrackTimeLabels()
    }
}

private val DRAWING_HEIGHT = 104.dp

/** Ring marks in main_drawing.xml (viewport 240 x 120) and the time shown under each. */
private class TimeMark(val x: Float, val y: Float, val time: String, val dx: Float = 0f, val dy: Float = 6f)

// dx/dy (viewport units) move a label off the dotted track: the 16:00 label sits a little right and lower.
private val TIME_MARKS = listOf(TimeMark(24f, 92f, "08:00"), TimeMark(85.33f, 88.89f, "12:00"), TimeMark(136f, 71.56f, "16:00", dx = 9f, dy = 8f))

/**
 * Places each time label under its ring. The picture is drawn to fit the height
 * (Image's default ContentScale.Fit) and centred, so viewport units map to dp the same way
 * upright and sideways.
 */
@Composable
private fun TrackTimeLabels() {
    Layout(
        content = {
            TIME_MARKS.forEach { mark ->
                Text(mark.time, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 12.sp, maxLines = 1, softWrap = false)
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val boxW = constraints.maxWidth.toFloat()
        val boxH = constraints.maxHeight.toFloat()
        val scale = minOf(boxW / 240f, boxH / 120f)
        val left = (boxW - 240f * scale) / 2f
        val top = (boxH - 120f * scale) / 2f
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEachIndexed { i, p ->
                val mark = TIME_MARKS[i]
                val cx = left + (mark.x + mark.dx) * scale
                val below = top + (mark.y + mark.dy) * scale // just under the ring (radius 4.5)
                val yPos = minOf(below, boxH - p.height) // never cut off at the bottom
                p.placeRelative((cx - p.width / 2f).toInt(), yPos.toInt())
            }
        }
    }
}

/**
 * Sideways layout: shows the drawing above [content] only when both fit in [room] (the height of
 * the column on the screen). When they do not fit, only the content is shown, so the drawing
 * never adds scrolling.
 */
@Composable
fun DrawingIfRoom(room: Dp, content: @Composable () -> Unit) {
    Layout(content = { MainDrawing(); Box { content() } }) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0)
        val drawing = measurables[0].measure(loose)
        val body = measurables[1].measure(loose)
        val show = drawing.height + body.height <= room.roundToPx()
        val top = if (show) drawing.height else 0
        layout(maxOf(drawing.width, body.width), top + body.height) {
            if (show) drawing.placeRelative(0, 0)
            body.placeRelative(0, top)
        }
    }
}
