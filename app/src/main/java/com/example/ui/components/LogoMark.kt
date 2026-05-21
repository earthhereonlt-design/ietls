package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * A beautiful, geometric reproduction of the official "IELTS Journey" brand logo shown in Image 1.
 * Consists of a central black sun-core and 18 precisely spaced radiating rounded rounded rods/petals.
 */
@Composable
fun LogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    tint: Color = Color(0xFF262135) // Deep luxury violet-slate
) {
    Canvas(modifier = modifier.size(size)) {
        val width = this.size.width
        val height = this.size.height
        val center = Offset(width / 2f, height / 2f)
        
        // Central hub radius (approximately 42% of total half-width)
        val hubRadius = width * 0.22f
        
        // Draw central solid circular hub
        drawCircle(
            color = tint,
            radius = hubRadius,
            center = center
        )
        
        // Spokes/petals configuration: 18 spokes total (360 / 18 = 20 degrees each)
        val numSpokes = 18
        val spokeStartRadius = hubRadius * 0.85f // Slight overlap into the hub for visual integrity
        val spokeEndRadius = width * 0.48f // Extend to almost the outer edge
        val spokeWidth = width * 0.045f // Rounded capsule width
        
        for (i in 0 until numSpokes) {
            val angleDegrees = i * (360f / numSpokes)
            rotate(degrees = angleDegrees, pivot = center) {
                drawLine(
                    color = tint,
                    start = Offset(center.x, center.y - spokeStartRadius),
                    end = Offset(center.x, center.y - spokeEndRadius),
                    strokeWidth = spokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
