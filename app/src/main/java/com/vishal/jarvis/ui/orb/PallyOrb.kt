package com.vishal.jarvis.ui.orb

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.vishal.jarvis.ui.theme.LocalReduceMotion
import com.vishal.jarvis.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

enum class PallyOrbState(val label: String) {
    Idle("Idle"),
    Listening("Sun raha hoon"),
    Transcribing("Likh raha hoon"),
    Thinking("Soch raha hoon"),
    Speaking("Bol raha hoon"),
    ToolRunning("Tool chal raha hai"),
    Error("Error"),
    Offline("Offline")
}

/**
 * Custom Compose Canvas ORB. No stock image, no shader dependence:
 * a radial-gradient sphere + state rings driven by one animator.
 * Reduced-motion mode freezes the ambient motion.
 */
@Composable
fun PallyOrb(
    state: PallyOrbState,
    modifier: Modifier = Modifier,
    amplitude: Float = 0f,
    reduceMotion: Boolean = LocalReduceMotion.current,
    onErrorTimeout: (() -> Unit)? = null
) {
    val amp = amplitude.coerceIn(0f, 1f)
    val transition = rememberInfiniteTransition(label = "pallyOrb")
    val breathRaw by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath"
    )
    val spinRaw by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "spin"
    )
    val pulseRaw by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "pulse"
    )
    val breath = if (reduceMotion) 0.5f else breathRaw
    val spin = if (reduceMotion) 0f else spinRaw
    val pulse = if (reduceMotion) 0.35f else pulseRaw

    LaunchedEffect(state) {
        if (state == PallyOrbState.Error) {
            delay(1600)
            onErrorTimeout?.invoke()
        }
    }

    val accent = when (state) {
        PallyOrbState.Idle -> Palette.Cyan
        PallyOrbState.Listening -> Palette.Cyan
        PallyOrbState.Transcribing -> Palette.Cyan
        PallyOrbState.Thinking -> Palette.Violet
        PallyOrbState.Speaking -> Palette.Blue
        PallyOrbState.ToolRunning -> Palette.Violet
        PallyOrbState.Error -> Palette.Error
        PallyOrbState.Offline -> Palette.TextMuted
    }
    val second = when (state) {
        PallyOrbState.Idle -> Palette.Blue
        PallyOrbState.Listening -> Palette.Blue
        PallyOrbState.Transcribing -> Palette.Violet
        PallyOrbState.Thinking -> Palette.Blue
        PallyOrbState.Speaking -> Palette.Cyan
        PallyOrbState.ToolRunning -> Palette.Cyan
        PallyOrbState.Error -> Palette.Warning
        PallyOrbState.Offline -> Palette.TextMuted
    }

    Canvas(modifier = modifier) {
        val c = center
        val radius = size.minDimension / 2f
        val core = radius * (0.44f + 0.04f * (breath - 0.5f) + 0.14f * amp)
        val thin = Stroke(width = 2.dp.toPx())

        // Ambient glow (gradient as ambient light, never a substitute for hierarchy)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.26f + 0.10f * breath), Color.Transparent),
                center = c,
                radius = radius
            ),
            radius = radius,
            center = c
        )

        when (state) {
            PallyOrbState.Idle -> {
                drawCircle(
                    color = accent.copy(alpha = 0.16f + 0.10f * breath),
                    radius = core * 1.22f,
                    center = c,
                    style = thin
                )
            }
            PallyOrbState.Listening -> {
                drawCircle(
                    color = accent.copy(alpha = (1f - pulse) * 0.55f),
                    radius = core + (radius - core) * pulse,
                    center = c,
                    style = thin
                )
                drawCircle(
                    color = second.copy(alpha = 0.40f),
                    radius = core * (1.05f + 0.20f * amp),
                    center = c,
                    style = thin
                )
            }
            PallyOrbState.Transcribing -> {
                rotate(degrees = spin, pivot = c) {
                    drawArc(
                        color = accent.copy(alpha = 0.9f),
                        startAngle = -90f,
                        sweepAngle = 100f,
                        useCenter = false,
                        topLeft = Offset(c.x - core * 1.32f, c.y - core * 1.32f),
                        size = Size(core * 2.64f, core * 2.64f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            PallyOrbState.Thinking -> {
                val orbit = core * 1.42f
                for (i in 0..2) {
                    val angle = Math.toRadians((spin + i * 120f).toDouble())
                    val p = Offset(
                        c.x + (orbit * cos(angle)).toFloat(),
                        c.y + (orbit * sin(angle)).toFloat()
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.92f - i * 0.22f),
                        radius = radius * 0.06f,
                        center = p
                    )
                }
            }
            PallyOrbState.Speaking -> {
                drawCircle(
                    color = accent.copy(alpha = (1f - pulse) * 0.5f),
                    radius = core * (1.05f + 0.45f * pulse + 0.20f * amp),
                    center = c,
                    style = thin
                )
                drawCircle(
                    color = second.copy(alpha = 0.30f),
                    radius = core * (1.25f + 0.25f * amp),
                    center = c,
                    style = thin
                )
            }
            PallyOrbState.ToolRunning -> {
                drawCircle(
                    color = second.copy(alpha = 0.22f),
                    radius = core * 1.34f,
                    center = c,
                    style = Stroke(width = 3.dp.toPx())
                )
                rotate(degrees = spin, pivot = c) {
                    drawArc(
                        color = accent,
                        startAngle = 0f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(c.x - core * 1.34f, c.y - core * 1.34f),
                        size = Size(core * 2.68f, core * 2.68f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            PallyOrbState.Error -> {
                drawCircle(
                    color = accent.copy(alpha = 0.40f + 0.15f * breath),
                    radius = core * 1.26f,
                    center = c,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
            PallyOrbState.Offline -> {
                for (i in 0 until 8) {
                    drawArc(
                        color = accent.copy(alpha = 0.55f),
                        startAngle = i * 45f + 10f,
                        sweepAngle = 24f,
                        useCenter = false,
                        topLeft = Offset(c.x - core * 1.32f, c.y - core * 1.32f),
                        size = Size(core * 2.64f, core * 2.64f),
                        style = thin
                    )
                }
            }
        }

        // Core sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent, second, second.copy(alpha = 0.70f)),
                center = Offset(c.x - core * 0.25f, c.y - core * 0.30f),
                radius = core * 1.9f
            ),
            radius = core,
            center = c
        )
        // Soft highlight (not a neon rim)
        drawCircle(
            color = Color.White.copy(alpha = 0.20f),
            radius = core * 0.22f,
            center = Offset(c.x - core * 0.28f, c.y - core * 0.32f)
        )
        if (state == PallyOrbState.Offline) {
            drawCircle(color = Color(0x99050812), radius = core, center = c)
        }
    }
}
