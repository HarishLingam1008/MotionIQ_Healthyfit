package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.rememberInfiniteTransition
import kotlin.math.sin
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlin.random.Random

/**
 * Premium 3D Glassmorphic Card Container
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(28.dp),
    glowColor: Color = CyberPrimaryCyan,
    onClick: (() -> Unit)? = null,
    testTag: String = "glass_card",
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.96f else 1f,
        animationSpec = springAnimationSpec(),
        label = "glassCardScale"
    )
    // Gentle continuous 3D tilt so every card visibly floats in space.
    val tiltTransition = rememberInfiniteTransition(label = "glassTilt")
    val tiltPhase by tiltTransition.animateFloat(
        initialValue = 0f, targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "glassTiltPhase"
    )
    val shimmer by tiltTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "glassShimmer"
    )

    val borderGradient = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.95f),
            glowColor.copy(alpha = 0.35f + 0.45f * shimmer),
            CyberSecondaryViolet.copy(alpha = 0.55f),
            Color.White.copy(alpha = 0.7f)
        )
    )

    // Translucent frosted glass tinted by the glow colour: the animated
    // aurora behind shows through, giving real depth.
    val backgroundGradient = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.82f),
            glowColor.copy(alpha = 0.16f),
            Color.White.copy(alpha = 0.55f),
            CyberSecondaryViolet.copy(alpha = 0.12f)
        )
    )

    Card(
        modifier = modifier
            .graphicsLayer {
                rotationX = sin(tiltPhase) * 1.6f
                rotationY = sin(tiltPhase + 1.3f) * 1.6f
                cameraDistance = 18f * density
            }
            .shadow(
                elevation = 18.dp,
                shape = shape,
                clip = false,
                ambientColor = glowColor.copy(alpha = 0.55f),
                spotColor = glowColor.copy(alpha = 0.75f)
            )
            .scale(scale)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .testTag(testTag),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.5.dp, borderGradient),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(backgroundGradient),
            content = content
        )
    }
}

/**
 * Bobbing floating glass chip used around the hero step ring.
 */
@Composable
fun FloatingChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    phaseOffset: Float = 0f
) {
    val transition = rememberInfiniteTransition(label = "chipBob")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "chipPhase"
    )
    val bob = sin(phase + phaseOffset) * 7f
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
        shadowElevation = 10.dp,
        modifier = modifier
            .offset(y = bob.dp)
            .graphicsLayer {
                rotationZ = sin(phase + phaseOffset) * 3f
                rotationX = sin(phase + phaseOffset + 0.8f) * 8f
                cameraDistance = 14f * density
            }
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = color
        )
    }
}

/**
 * Animated Integer Counter for Steps, Calories, Distance
 */
@Composable
fun AnimatedCountUpText(
    targetValue: Int,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.headlineLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    formatPattern: String = "%,d"
) {
    val animatedValue by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "countUpText"
    )

    Text(
        text = formatPattern.format(animatedValue),
        style = style,
        color = color,
        modifier = modifier
    )
}

/**
 * Futuristic Glassmorphic Button
 */
@Composable
fun FuturisticButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primaryColor: Color = CyberPrimaryCyan,
    secondaryColor: Color = CyberSecondaryViolet,
    enabled: Boolean = true,
    testTag: String = "futuristic_button"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = springAnimationSpec(),
        label = "futuristicBtnScale"
    )

    val gradient = Brush.horizontalGradient(
        colors = if (enabled) listOf(primaryColor, secondaryColor) else listOf(Color.Gray, Color.DarkGray)
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .scale(scale)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .background(gradient)
                .heightIn(min = 54.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = text.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 3D Health Score Indicator Ring
 */
@Composable
fun AnimatedHealthScoreRing(
    score: Int, // 0 to 100
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    strokeWidth: Dp = 12.dp
) {
    val progress = (score.coerceIn(0, 100) / 100f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
        label = "healthScore"
    )

    val scoreColor = when {
        score >= 80 -> CyberAccentMint
        score >= 60 -> CyberPrimaryCyan
        score >= 40 -> CyberWarning
        else -> CyberDanger
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()

            // Outer subtle track
            drawCircle(
                color = scoreColor.copy(alpha = 0.15f),
                style = Stroke(width = strokePx)
            )

            // Progress Arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(scoreColor.copy(alpha = 0.4f), scoreColor, CyberSecondaryViolet)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedCountUpText(
                targetValue = score,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 32.sp
                ),
                color = scoreColor
            )
            Text(
                text = "HEALTH INDEX",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Confetti Celebration Canvas Overlay
 */
private data class Particle(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float,
    var alpha: Float = 1f
)

@Composable
fun ConfettiOverlay(
    trigger: Boolean,
    onFinished: () -> Unit = {}
) {
    if (!trigger) return

    val particles = remember { mutableStateListOf<Particle>() }
    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        particles.clear()
        val colors = listOf(CyberPrimaryCyan, CyberSecondaryViolet, CyberAccentMint, CyberPinkGlow, CyberWarning)
        for (i in 0..60) {
            particles.add(
                Particle(
                    x = Random.nextFloat(),
                    y = Random.nextFloat() * 0.3f,
                    vx = (Random.nextFloat() - 0.5f) * 0.015f,
                    vy = Random.nextFloat() * 0.02f + 0.005f,
                    color = colors.random(),
                    size = Random.nextFloat() * 16f + 8f
                )
            )
        }

        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2500, easing = LinearEasing)
        )
        onFinished()
    }

    if (animProgress.value < 1f) {
        Canvas(modifier = Modifier.fillMaxSize().testTag("confetti_overlay")) {
            val width = size.width
            val height = size.height

            particles.forEach { p ->
                p.x += p.vx
                p.y += p.vy
                p.alpha = (1f - animProgress.value).coerceIn(0f, 1f)

                drawCircle(
                    color = p.color.copy(alpha = p.alpha),
                    radius = p.size,
                    center = Offset(p.x * width, p.y * height)
                )
            }
        }
    }
}

private fun springAnimationSpec() = androidx.compose.animation.core.spring<Float>(
    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
    stiffness = androidx.compose.animation.core.Spring.StiffnessLow
)

/**
 * Animated aurora gradient backdrop: slowly drifting colour orbs give the
 * whole app a living 3D depth feel behind glass cards.
 */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "auroraDrift"
    )
    val spin by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "auroraSpin"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        // Rich sky gradient (not washed-out white) so the 3D scene reads
        // immediately at first glance.
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFBFE3FF), Color(0xFFD9CCFF), Color(0xFFBFF5E2), Color(0xFFFFE3C2))
            )
        )
        val w = size.width; val h = size.height
        // Large saturated parallax orbs, two depth layers moving opposite.
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xCC00B4FF), Color(0x3300B4FF), Color.Transparent)),
            radius = w * 0.85f,
            center = Offset(w * (0.05f + 0.35f * drift), h * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xCC7C3AED), Color(0x337C3AED), Color.Transparent)),
            radius = w * 0.95f,
            center = Offset(w * (1.05f - 0.35f * drift), h * 0.34f)
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xBB00D9A5), Color.Transparent)),
            radius = w * 0.8f,
            center = Offset(w * (0.1f + 0.3f * drift), h * 0.92f)
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xAAFF9F1C), Color.Transparent)),
            radius = w * 0.65f,
            center = Offset(w * (1.0f - 0.25f * drift), h * 0.8f)
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0x99FF4D7E), Color.Transparent)),
            radius = w * 0.5f,
            center = Offset(w * (0.55f - 0.2f * drift), h * 0.58f)
        )
        // Glossy 3D spheres with a specular highlight.
        listOf(
            Triple(w * (0.82f - 0.1f * drift), h * 0.16f, w * 0.11f) to Color(0xFF7C3AED),
            Triple(w * (0.14f + 0.08f * drift), h * 0.46f, w * 0.08f) to Color(0xFF00B4FF),
            Triple(w * (0.88f - 0.06f * drift), h * 0.66f, w * 0.07f) to Color(0xFF00D9A5)
        ).forEach { (pos, color) ->
            val (cx, cy, r) = pos
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.95f), color.copy(alpha = 0.85f), color.copy(alpha = 0.25f)),
                    center = Offset(cx - r * 0.35f, cy - r * 0.35f), radius = r * 1.4f
                ),
                radius = r, center = Offset(cx, cy)
            )
            drawCircle(Color.White.copy(alpha = 0.9f), radius = r * 0.18f, center = Offset(cx - r * 0.38f, cy - r * 0.42f))
        }
        // Slowly rotating dashed orbit rings.
        val ringCenter = Offset(w * 0.5f, h * 0.3f)
        for (i in 0 until 24) {
            val ang = Math.toRadians((spin + i * 15f).toDouble())
            val rr = w * 0.46f
            drawCircle(
                color = Color.White.copy(alpha = 0.5f),
                radius = 3.5f,
                center = Offset(ringCenter.x + (rr * kotlin.math.cos(ang)).toFloat(), ringCenter.y + (rr * 0.55f * kotlin.math.sin(ang)).toFloat())
            )
        }
        // Drifting sparkles.
        for (i in 0 until 28) {
            val fx = ((i * 137) % 100) / 100f
            val fy = (((i * 89) % 100) / 100f + drift * 0.05f) % 1f
            drawCircle(
                color = Color.White.copy(alpha = 0.35f + 0.4f * drift),
                radius = 2f + (i % 3),
                center = Offset(w * fx, h * fy)
            )
        }
    }
}
