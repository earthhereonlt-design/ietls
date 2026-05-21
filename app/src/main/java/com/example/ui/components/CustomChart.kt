package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dashboard.MockRecord
import com.example.ui.glass.GlassTheme

/**
 * Custom Bezier-curve line chart that renders the historical overall band score trajectory (Y scale: 4.0 to 9.0).
 * Draws grid coordinates, smooth curves, glowing connection dots, and soft bottom gradient fills.
 * Animate entry coordinates beautifully!
 */
@Composable
fun CustomChart(
    records: List<MockRecord>,
    modifier: Modifier = Modifier
) {
    val animateProgress = remember { Animatable(0f) }
    
    // Animate graph draw sequence when records are updated or first composed
    LaunchedEffect(records.size) {
        animateProgress.snapTo(0f)
        animateProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000)
        )
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "OVERALL BAND TREND",
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlassTheme.TextPrimary,
                    letterSpacing = 1.2.sp
                )
            )
            Text(
                text = "Target ${records.firstOrNull()?.overall ?: 7.5f} Target: 7.5",
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GlassTheme.AccentPurple
                )
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .padding(top = 12.dp, bottom = 16.dp, start = 8.dp, end = 8.dp)
        ) {
            val width = size.width
            val height = size.height

            // Calculate coordinates
            val minY = 4.0f
            val maxY = 9.0f
            val yRange = maxY - minY

            val spacingX = width / (records.size - 1).coerceAtLeast(1)

            // Draw clean background horizontal baseline grid (representing bands 5, 6, 7, 8, 9)
            val gridLines = listOf(5.0f, 6.0f, 7.0f, 8.0f, 9.0f)
            gridLines.forEach { score ->
                val ratio = (score - minY) / yRange
                val yCoord = height - (ratio * height)
                
                // Draw light gray-white thin line
                drawLine(
                    color = Color.White.copy(alpha = 0.15f),
                    start = Offset(0f, yCoord),
                    end = Offset(width, yCoord),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            }

            if (records.isNotEmpty()) {
                val points = records.mapIndexed { index, record ->
                    val x = index * spacingX
                    // Normalize Y coord (higher index draws lower in coordinates on screen)
                    val scoreRatio = (record.overall - minY) / yRange
                    val y = height - (scoreRatio * height)
                    Offset(x, y)
                }

                // Create smooth Bezier path
                val connectionPath = Path()
                val fillPath = Path()

                if (points.size > 1) {
                    connectionPath.moveTo(points[0].x, points[0].y)
                    fillPath.moveTo(points[0].x, height) // Starting floor for fill
                    fillPath.lineTo(points[0].x, points[0].y)

                    for (i in 0 until points.size - 1) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        
                        // Control points for bezier curve smoothing
                        val controlX1 = p0.x + (p1.x - p0.x) / 2f
                        val controlY1 = p0.y
                        val controlX2 = p0.x + (p1.x - p0.x) / 2f
                        val controlY2 = p1.y

                        connectionPath.cubicTo(
                            controlX1, controlY1,
                            controlX2, controlY2,
                            p1.x, p1.y
                        )
                        
                        fillPath.cubicTo(
                            controlX1, controlY1,
                            controlX2, controlY2,
                            p1.x, p1.y
                        )
                    }
                    
                    // Finalize the bottom fill path
                    fillPath.lineTo(points.last().x, height)
                    fillPath.lineTo(points.first().x, height)
                    fillPath.close()
                } else {
                    val p = points[0]
                    connectionPath.moveTo(0f, p.y)
                    connectionPath.lineTo(width, p.y)
                }

                // Draw linear gradients and curves with entry loading animations
                val currentWidth = width * animateProgress.value
                
                // Set custom clipping bounds to animate coordinate lines drawing left-to-right
                drawContext.canvas.save()
                drawContext.canvas.clipRect(0f, 0f, currentWidth, height)

                // Fill area below the curve with soft lavender light glow
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            GlassTheme.SoftLavender.copy(alpha = 0.25f),
                            GlassTheme.SoftLavender.copy(alpha = 0.01f)
                        )
                    )
                )

                // Draw actual sleek neon pathway curve
                drawPath(
                    path = connectionPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            GlassTheme.AccentPurple,
                            GlassTheme.SoftLavender,
                            GlassTheme.CoralAccent
                        )
                    ),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                drawContext.canvas.restore()

                // Draw gorgeous connection nodes (Image 4 pathway style)
                points.forEachIndexed { idx, point ->
                    if (point.x <= currentWidth) {
                        // Drawing coordinates
                        val score = records[idx].overall

                        // Glowing external ring
                        drawCircle(
                            color = GlassTheme.SoftLavender.copy(alpha = 0.35f),
                            center = point,
                            radius = 11.dp.toPx()
                        )

                        // White solid core dot
                        drawCircle(
                            color = Color.White,
                            center = point,
                            radius = 4.dp.toPx()
                        )
                    }
                }
            }
        }
        
        // Add dates axis labels at the bottom of the canvas
        if (records.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                records.forEach { record ->
                    Text(
                        text = record.date,
                        style = TextStyle(
                            fontSize = 10.sp,
                            color = GlassTheme.TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}
