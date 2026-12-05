package com.trozovka.pocketvdr.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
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
    Image(
        painter = painterResource(R.drawable.main_drawing),
        contentDescription = null,
        modifier = modifier.fillMaxWidth().padding(bottom = 8.dp).height(104.dp),
    )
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
