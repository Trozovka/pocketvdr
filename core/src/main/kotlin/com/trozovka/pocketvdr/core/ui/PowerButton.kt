package com.trozovka.pocketvdr.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The big round Start and Stop button, like the power button of a VPN app.
 * Stopped: a plain disc (dark at night, white by day) with a teal ring and a teal power sign.
 * Running (both): a filled teal disc, white power sign, a light ring and a slow glow around it.
 */
@Composable
fun PowerButton(
    running: Boolean,
    starting: Boolean,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val night = LocalScreenColors.current.night
    // Night: Teal and SlateRaised as before. Day: the darker TealBar, readable on white.
    val accent = MaterialTheme.colorScheme.primary
    val stoppedFill = if (night) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val fill by animateColorAsState(if (running) accent else stoppedFill, label = "fill")
    val sign by animateColorAsState(if (running) Color.White else accent, label = "sign")
    val glow = rememberInfiniteTransition(label = "glow")
    val pulse by glow.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size * 1.25f)) {
            if (running) {
                // A ring that grows and fades, so recording is seen from across the cabin.
                Canvas(Modifier.fillMaxSize()) {
                    val base = this.size.minDimension / 2.5f
                    drawCircle(
                        color = accent.copy(alpha = 0.35f * (1f - pulse)),
                        radius = base + (this.size.minDimension / 2f - base) * pulse,
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(fill)
                    .border(4.dp, if (running) Color.White.copy(alpha = 0.6f) else accent, CircleShape)
                    .clickable(
                        enabled = !starting,
                        role = Role.Button,
                        onClickLabel = if (running) "Stop" else "Start",
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    },
            ) {
                Canvas(Modifier.size(size * 0.42f)) {
                    val stroke = this.size.minDimension * 0.11f
                    val inset = stroke / 2
                    drawArc(
                        color = sign,
                        startAngle = -60f,
                        sweepAngle = 300f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawLine(
                        color = sign,
                        start = Offset(this.size.width / 2, inset),
                        end = Offset(this.size.width / 2, this.size.height * 0.48f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        Text(
            when {
                starting -> "Starting..."
                running -> "Recording"
                else -> "Start"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (running) accent else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            when {
                starting -> "Allow Location if the phone asks"
                running -> "Tap to stop"
                else -> "Tap the button"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
