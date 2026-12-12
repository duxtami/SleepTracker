package com.sleeptracker.app.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The large expressive orb on the Home screen. It gently pulses and glows at rest,
 * and shifts to a brighter, faster-breathing palette while a sleep session is active.
 *
 * Tap feedback uses the default Material3 ripple supplied by clickable() via
 * LocalIndication, rather than a manually constructed ripple instance. This avoids
 * depending on any specific ripple API surface (rememberRipple / ripple()) that
 * varies across Compose versions, while still giving standard themed tap feedback.
 */
@Composable
fun SleepOrb(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "orb")

    val pulse: Float by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 4200 else 3800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val glow: Float by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 3600 else 3200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val morphRotation: Float by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 26000 else 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "morph"
    )

    // Preserve the selected accent while keeping the label readable on pale dynamic colors.
    val primary = MaterialTheme.colorScheme.primary
    val startColor = remember(primary, isActive) {
        readableOrbColor(if (isActive) primary else lerp(primary, Color.Black, 0.55f))
    }
    val endColor = remember(primary, isActive) {
        readableOrbColor(lerp(primary, Color.Black, if (isActive) 0.22f else 0.15f))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = if (isActive) "End sleep session" else "Start sleep session",
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val radius: Float = (this.size.minDimension / 2f) * pulse
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Outer soft glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(endColor.copy(alpha = 0.35f * glow), Color.Transparent),
                    center = center,
                    radius = radius * 1.6f
                ),
                radius = radius * 1.6f,
                center = center
            )

            // Morphing inner blob made of overlapping soft circles for an organic feel
            rotate(degrees = morphRotation, pivot = center) {
                for (i in 0 until 3) {
                    val angle: Double = (i * 120.0) * (Math.PI / 180.0)
                    val offset = Offset(
                        x = center.x + kotlin.math.cos(angle).toFloat() * radius * 0.18f,
                        y = center.y + kotlin.math.sin(angle).toFloat() * radius * 0.18f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(startColor.copy(alpha = 0.9f), endColor.copy(alpha = 0.6f)),
                            center = offset,
                            radius = radius * 0.85f
                        ),
                        radius = radius * 0.85f,
                        center = offset
                    )
                }
            }

            // Core solid gradient sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(endColor, startColor),
                    center = center.copy(y = center.y - radius * 0.3f),
                    radius = radius * 1.3f
                ),
                radius = radius * 0.72f,
                center = center
            )
        }

        Text(
            text = if (isActive) "Tap to end" else "Tap to sleep",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = size * 0.62f)
        )
    }
}

/** Darken only as far as needed to maintain 4.5:1 contrast with the white action label. */
private fun readableOrbColor(color: Color): Color {
    val white = Color.White.toArgb()
    val source = color.toArgb()
    if (ColorUtils.calculateContrast(white, source) >= 4.5) return color

    var lower = 0f
    var upper = 1f
    repeat(12) {
        val amount = (lower + upper) / 2f
        val candidate = ColorUtils.blendARGB(source, android.graphics.Color.BLACK, amount)
        if (ColorUtils.calculateContrast(white, candidate) >= 4.5) upper = amount else lower = amount
    }
    return Color(ColorUtils.blendARGB(source, android.graphics.Color.BLACK, upper))
}
