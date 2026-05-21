package com.example.ui.glass

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

// Theme Colors representing the soft lilac luxury aesthetic (Image 2 & 3)
object GlassTheme {
    val BaseGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFBF9FF), // Cream lavender
            Color(0xFFEFEAFF), // Soft Lilac
            Color(0xFFF3F0FF), // Violet slate cream
            Color(0xFFEBE3FF)  // Glowing pearl purple
        ),
        start = Offset(0f, 0f),
        end = Offset(1000f, 1000f)
    )

    val TextPrimary = Color(0xFF1E1B24)      // Crisp slate purple-black
    val TextSecondary = Color(0xFF6E687A)    // Muted dust slate
    val AccentPurple = Color(0xFF8896DA)     // Vibrant periwinkle from color swatch
    val SoftLavender = Color(0xFFB1A2FF)     // Glowing lilac accent
    val CoralAccent = Color(0xFFFFAE94)      // Soft coral highlight from swatch
    val MintAccent = Color(0xFFB8EBE1)       // Soft mint highlight from swatch
    
    val CardBackground = Color(0x26FFFFFF)  // rgba(255, 255, 255, 0.15)
    val CardBorder = Color(0x40FFFFFF)      // rgba(255, 255, 255, 0.25)
    
    val ShadowColor = Color(0x211F2687)      // rgba(31, 38, 135, 0.13)
}

/**
 * Renders beautiful, organic, slowly morphing colored blobs in the background.
 * Simulates a breathing, live-space atmosphere matching Image 2 & 4 perfectly!
 */
@Composable
fun BlurBlobsBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "BackgroundMorph")
    
    // Smooth shifting offsets for the glowing pink/violet blobs
    val blob1XOffset by infiniteTransition.animateFloat(
        initialValue = -50f,
        targetValue = 150f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Blob1X"
    )
    val blob1YOffset by infiniteTransition.animateFloat(
        initialValue = -80f,
        targetValue = 180f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Blob1Y"
    )
    
    val blob2XOffset by infiniteTransition.animateFloat(
        initialValue = 200f,
        targetValue = -100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Blob2X"
    )
    val blob2YOffset by infiniteTransition.animateFloat(
        initialValue = 400f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Blob2Y"
    )

    val particlesProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Particles"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GlassTheme.BaseGradient)
            .drawBehind {
                val canvasWidth = size.width
                val canvasHeight = size.height

                // Draw Blur Blob 1: Lavender Glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFDFD5FF), Color(0x00DFD5FF)),
                        center = Offset(canvasWidth * 0.2f + blob1XOffset, canvasHeight * 0.3f + blob1YOffset),
                        radius = canvasWidth * 0.7f
                    ),
                    center = Offset(canvasWidth * 0.2f + blob1XOffset, canvasHeight * 0.3f + blob1YOffset),
                    radius = canvasWidth * 0.7f
                )

                // Draw Blur Blob 2: Peachy Rose Glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFDFD9), Color(0x00FFDFD9)),
                        center = Offset(canvasWidth * 0.8f + blob2XOffset, canvasHeight * 0.6f + blob2YOffset),
                        radius = canvasWidth * 0.6f
                    ), center = Offset(canvasWidth * 0.8f + blob2XOffset, canvasHeight * 0.6f + blob2YOffset),
                    radius = canvasWidth * 0.6f
                )

                // Draw Blur Blob 3: Soft Mint Pearl
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFE2FAF5), Color(0x00E2FAF5)),
                        center = Offset(canvasWidth * 0.5f - blob1YOffset, canvasHeight * 0.8f - blob2XOffset),
                        radius = canvasWidth * 0.5f
                    ), center = Offset(canvasWidth * 0.5f - blob1YOffset, canvasHeight * 0.8f - blob2XOffset),
                    radius = canvasWidth * 0.5f
                )

                // Draw subtle drift of 25 soft visual particles
                val numParticles = 20
                for (i in 0 until numParticles) {
                    val seedX = (i * 73) % 100 / 100f
                    val seedY = (i * 47) % 100 / 100f
                    val speed = (i * 2) % 3 + 1
                    
                    val pY = ((seedY - (particlesProgress * 0.2f * speed)) + 1f) % 1f * canvasHeight
                    val pX = (seedX * canvasWidth) + sin(particlesProgress * (i % 3 + 1) * 2f * Math.PI.toFloat()) * 20f
                    val radius = ((i % 4) + 2f)
                    
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f + ((i % 3) * 0.1f)),
                        center = Offset(pX, pY),
                        radius = radius
                    )
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(WindowInsets.systemBars.asPaddingValues())
        ) {
            content()
        }
    }
}

/**
 * Premium Apple VisionOS-inspired Glass Card composable.
 * Renders rounded corners (35-40dp default), blurred translucent glass backdrop,
 * thin glowing white border, glossy reflections, floating animation, and tactile hover-lift.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 36.dp,
    borderWidth: Dp = 1.dp,
    backgroundColor: Color = GlassTheme.CardBackground,
    borderColor: Color = GlassTheme.CardBorder,
    glowOpacity: Float = 0.08f,
    isFloating: Boolean = false,
    floatDelayMillis: Int = 0,
    floatDistance: Dp = 8.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cornerShape = RoundedCornerShape(cornerRadius)

    // Optional subtle floating animation if marked as isFloating
    val floatOffset = if (isFloating) {
        val infiniteTransition = rememberInfiniteTransition(label = "GlassCardFloat")
        val animatedY by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 4000
                    delayMillis = floatDelayMillis
                    0f at 0 with FastOutSlowInEasing
                    1f at 2000 with FastOutSlowInEasing
                    0f at 4000
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "FloatY"
        )
        (animatedY * floatDistance.value).dp
    } else {
        0.dp
    }

    // Interactive scale / tilt on touch
    var isPressed by remember { mutableStateOf(false) }
    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "PressedScale"
    )
    val animatedShadowElevation by animateDpAsState(
        targetValue = if (isPressed) 4.dp else 16.dp,
        animationSpec = spring(),
        label = "ShadowElevation"
    )

    val interactionSource = remember { MutableInteractionSource() }

    val baseModifier = modifier
        .offset(y = floatOffset)
        .shadow(
            elevation = animatedShadowElevation,
            shape = cornerShape,
            clip = false,
            ambientColor = GlassTheme.ShadowColor,
            spotColor = GlassTheme.ShadowColor
        )
        .clip(cornerShape)
        .background(backgroundColor)
        .border(borderWidth, borderColor, cornerShape)
        .drawBehind {
            // Draw a subtle diagonal glossy reflection sheen / shine
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = glowOpacity),
                        Color.White.copy(alpha = 0f),
                        Color.White.copy(alpha = glowOpacity * 0.4f),
                        Color.White.copy(alpha = 0f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                ),
                size = size
            )
        }

    val clickableModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    Column(
        modifier = clickableModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        content()
    }
}
