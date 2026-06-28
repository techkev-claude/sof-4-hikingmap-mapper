package de.techkev.hikingmapmapper.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import de.techkev.hikingmapmapper.ui.theme.LocationBlue
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LocationMarker(
    position: Offset,
    bearing: Float = 0f,
    accuracyRadius: Float = 0f,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Canvas(modifier = modifier) {
        if (accuracyRadius > 20f) {
            drawCircle(
                color = LocationBlue.copy(alpha = 0.15f),
                radius = accuracyRadius,
                center = position
            )
        }

        drawCircle(
            color = LocationBlue.copy(alpha = 0.25f),
            radius = 24f * pulseScale,
            center = position
        )

        drawCircle(color = Color.White, radius = 14f, center = position)
        drawCircle(color = LocationBlue, radius = 10f, center = position)

        if (bearing != 0f) {
            val rad = Math.toRadians(bearing.toDouble())
            val tip = Offset(
                x = position.x + (22f * sin(rad)).toFloat(),
                y = position.y - (22f * cos(rad)).toFloat()
            )
            drawLine(color = LocationBlue, start = position, end = tip, strokeWidth = 3f)
        }
    }
}
