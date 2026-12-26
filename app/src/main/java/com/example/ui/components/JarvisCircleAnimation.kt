package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun JarvisCircleAnimation(
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    state: String = "idle" // "idle", "listening", "thinking"
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_anim")

    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (state == "thinking") 2000 else 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = if (state == "listening") 1.08f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (state == "listening") 600 else 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val accentColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.toPx() / 2f, size.toPx() / 2f)
            val baseRadius = (size.toPx() / 2f) * 0.85f * pulseScale

            // Outer ring
            drawCircle(
                color = primaryColor.copy(alpha = 0.25f),
                radius = baseRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // Middle dashed/segmented ring rotating
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(primaryColor, Color.Transparent, secondaryColor, Color.Transparent),
                    center = center
                ),
                startAngle = rotation,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(center.x - baseRadius * 0.75f, center.y - baseRadius * 0.75f),
                size = androidx.compose.ui.geometry.Size(baseRadius * 1.5f, baseRadius * 1.5f),
                style = Stroke(width = 4.dp.toPx())
            )

            // Inner rotating counter ring
            drawArc(
                color = accentColor.copy(alpha = 0.7f),
                startAngle = -rotation * 1.5f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(center.x - baseRadius * 0.5f, center.y - baseRadius * 0.5f),
                size = androidx.compose.ui.geometry.Size(baseRadius * 1.0f, baseRadius * 1.0f),
                style = Stroke(width = 3.dp.toPx())
            )

            // Core glow circle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (state == "listening") 0.8f else 0.5f),
                        primaryColor.copy(alpha = 0.1f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 0.4f * pulseScale
                ),
                radius = baseRadius * 0.4f * pulseScale,
                center = center
            )

            // Center solid core
            drawCircle(
                color = primaryColor,
                radius = 12.dp.toPx(),
                center = center
            )
        }
    }
}
