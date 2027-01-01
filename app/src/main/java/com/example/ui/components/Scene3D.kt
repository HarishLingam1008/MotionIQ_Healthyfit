package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextStyle
import kotlin.math.cos
import kotlin.math.sin

/**
 * MotionIQ v1.3.0 per-screen 3D scene system.
 *
 * Every screen gets its OWN identity: palette + background animation variant
 * + card tilt direction + card entrance direction. Scenes are pure Canvas
 * (no pointer input), so they never block taps, and draw counts are kept
 * modest (~40-70 primitives) for smooth performance on mid-range phones.
 */
enum class SceneVariant {
    NebulaSpheres,   // Login / Splash: deep aurora nebula + glossy spheres
    OrbitRings,      // Home: blue/violet step-ring orbit
    PulseRings,      // Activity: orange/red pulsing rings + heartbeat line
    DataBars,        // Analytics: teal/green 3D bars + floating data points
    FloatingOrbs,    // Health / Calorie: warm rising glossy orbs
    SparkleOrbit,    // AI Coach: purple/pink orbit + sparkles
    DnaHelix,        // Fitness Twin / Motion DNA: cyan/magenta helix
    GoldConfetti,    // Goals / Achievements: gold glow + confetti sparkles
    RouteGrid,       // Map: blue/teal perspective grid + route wave
    LayeredGlass,    // Profile: indigo layered glass + avatar ring
    CalmWaves        // Settings: slate/violet calm waves
}

data class SceneSpec(
    val id: String,
    val variant: SceneVariant,
    val sky: List<Color>,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    /** Continuous card tilt direction/magnitude (degrees). */
    val tiltX: Float,
    val tiltY: Float,
    /** Card entrance: +1 rises from below, -1 drops from above. */
    val entranceY: Float,
    /** Card entrance rotationX sign/magnitude (degrees). */
    val entranceRotX: Float,
    val seed: Int = 0
)

private fun spec(
    id: String, variant: SceneVariant, sky: List<Long>,
    primary: Long, secondary: Long, accent: Long,
    tiltX: Float, tiltY: Float, entranceY: Float, entranceRotX: Float, seed: Int = 0
) = SceneSpec(
    id, variant, sky.map { Color(it) },
    Color(primary), Color(secondary), Color(accent),
    tiltX, tiltY, entranceY, entranceRotX, seed
)

object ScreenScenes {
    val Login = spec(
        "login", SceneVariant.NebulaSpheres,
        listOf(0xFF05082B, 0xFF1D0B4E, 0xFF06304F, 0xFF0B1E4B),
        0xFF00C2FF, 0xFF8B5CF6, 0xFFFF4D8D, 2.2f, -2.0f, 1f, 16f, 7
    )
    val Splash = spec(
        "splash", SceneVariant.NebulaSpheres,
        listOf(0xFF0B0633, 0xFF2A0E5E, 0xFF073B5C, 0xFF120A3D),
        0xFF8B5CF6, 0xFF00C2FF, 0xFF00E5A0, -2.0f, 2.2f, -1f, -14f, 13
    )
    val Home = spec(
        "home", SceneVariant.OrbitRings,
        listOf(0xFFBFE3FF, 0xFFD9CCFF, 0xFFEAF7FF),
        0xFF0091FF, 0xFF7C3AED, 0xFF00C896, 1.6f, 1.6f, 1f, 10f, 1
    )
    val Activity = spec(
        "activity", SceneVariant.PulseRings,
        listOf(0xFFFFE3C2, 0xFFFFC9B8, 0xFFFFF1E6),
        0xFFFF6A00, 0xFFE63946, 0xFFFFB703, -2.4f, 1.2f, 1f, -14f, 2
    )
    val Analytics = spec(
        "analytics", SceneVariant.DataBars,
        listOf(0xFFC8F7E8, 0xFFBDEBFF, 0xFFEFFFF8),
        0xFF00A896, 0xFF02C39A, 0xFF0284C7, 1.2f, -2.4f, 1f, 12f, 3
    )
    val Health = spec(
        "health", SceneVariant.FloatingOrbs,
        listOf(0xFFD9F99D, 0xFFFFF3C4, 0xFFF2FFE8),
        0xFF22C55E, 0xFFF59E0B, 0xFF84CC16, -1.8f, -1.8f, -1f, -12f, 4
    )
    val Calorie = spec(
        "calorie_calculator", SceneVariant.FloatingOrbs,
        listOf(0xFFFFEDC2, 0xFFD9F99D, 0xFFFFF8E6),
        0xFFF59E0B, 0xFF65A30D, 0xFFFF7A45, 1.8f, 1.8f, 1f, 14f, 5
    )
    val AiCoach = spec(
        "ai_coach", SceneVariant.SparkleOrbit,
        listOf(0xFFF3D9FF, 0xFFFFD6EC, 0xFFF7EFFF),
        0xFF9333EA, 0xFFEC4899, 0xFF6366F1, 2.4f, -1.2f, -1f, 16f, 6
    )
    val FitnessTwin = spec(
        "fitness_twin", SceneVariant.DnaHelix,
        listOf(0xFFC9F6FF, 0xFFFBD3FF, 0xFFEFFBFF),
        0xFF06B6D4, 0xFFD946EF, 0xFF2563EB, -1.4f, 2.6f, 1f, -16f, 8
    )
    val MotionDna = spec(
        "motion_dna", SceneVariant.DnaHelix,
        listOf(0xFFFBD3FF, 0xFFC9F6FF, 0xFFFFF0FF),
        0xFFD946EF, 0xFF06B6D4, 0xFF7C3AED, 1.4f, -2.6f, -1f, 16f, 9
    )
    val Goals = spec(
        "goals", SceneVariant.GoldConfetti,
        listOf(0xFFFFF0B3, 0xFFFFDF9E, 0xFFFFFAE6),
        0xFFF5A623, 0xFFFFC93C, 0xFFFF7A45, -2.0f, 0.8f, 1f, -10f, 10
    )
    val Achievements = spec(
        "achievements", SceneVariant.GoldConfetti,
        listOf(0xFFFFE29A, 0xFFFFF3C4, 0xFFFFF9E0),
        0xFFFFB703, 0xFFFB8500, 0xFFFFD60A, 2.0f, -0.8f, 1f, 18f, 11
    )
    val Map = spec(
        "map", SceneVariant.RouteGrid,
        listOf(0xFFBFEBFF, 0xFFC8F7E8, 0xFFEFFBFF),
        0xFF0284C7, 0xFF0D9488, 0xFF38BDF8, 0.8f, 2.2f, -1f, 8f, 12
    )
    val Profile = spec(
        "profile", SceneVariant.LayeredGlass,
        listOf(0xFFD6D9FF, 0xFFE3D7FF, 0xFFF1F2FF),
        0xFF4F46E5, 0xFF818CF8, 0xFF06B6D4, -1.0f, -2.2f, 1f, -14f, 14
    )
    val Settings = spec(
        "settings", SceneVariant.CalmWaves,
        listOf(0xFFDDE3F0, 0xFFE6DFF7, 0xFFF3F5FA),
        0xFF64748B, 0xFF8B7BC7, 0xFF94A3B8, 0.7f, 0.7f, -1f, 6f, 15
    )

    fun forRoute(route: String?): SceneSpec = when (route) {
        "home" -> Home
        "activity" -> Activity
        "analytics" -> Analytics
        "health" -> Health
        "calorie_calculator" -> Calorie
        "ai_coach" -> AiCoach
        "fitness_twin" -> FitnessTwin
        "motion_dna" -> MotionDna
        "goals" -> Goals
        "achievements" -> Achievements
        "map" -> Map
        "profile" -> Profile
        "settings" -> Settings
        "splash" -> Splash
        else -> Home
    }
}

/** Current screen's scene; GlassCard reads it for tilt/entrance/glow identity. */
val LocalSceneSpec = staticCompositionLocalOf { ScreenScenes.Home }

/** Animated gradient text (login/splash titles). */
@Composable
fun GradientText(text: String, style: TextStyle, colors: List<Color>, modifier: Modifier = Modifier) {
    val shift = if (AnimationPrefs.fullAnimations) {
        val transition = rememberInfiniteTransition(label = "gradientTitle")
        val animated by transition.animateFloat(
            initialValue = 0f, targetValue = 600f,
            animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Reverse),
            label = "gradientShift"
        )
        animated
    } else 300f // Calm: static gradient
    Text(
        text = text,
        modifier = modifier,
        style = style.copy(
            brush = Brush.linearGradient(
                colors = colors + colors.first(),
                start = Offset(shift - 300f, 0f),
                end = Offset(shift + 300f, 120f)
            )
        )
    )
}

/** Rotating elliptical orbit rings + satellite dots, for logo decoration. */
@Composable
fun OrbitRingDecoration(colors: List<Color>, modifier: Modifier = Modifier) {
    val spin = if (AnimationPrefs.fullAnimations) {
        val transition = rememberInfiniteTransition(label = "logoOrbit")
        val animated by transition.animateFloat(
            initialValue = 0f, targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
            label = "logoOrbitSpin"
        )
        animated
    } else 35f // Calm: still rings
    // Decorative only: behind content, no semantics, never intercepts touches.
    Canvas(modifier = modifier.zIndex(-1f).clearAndSetSemantics {}) {
        val cx = size.width / 2f; val cy = size.height / 2f
        for (ring in 0 until 3) {
            val rx = size.width * (0.34f + ring * 0.07f)
            val ry = rx * (0.42f + ring * 0.1f)
            val tilt = Math.toRadians((ring * 38f - 30f).toDouble())
            drawOval(
                color = colors[ring % colors.size].copy(alpha = 0.55f - ring * 0.1f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 2.5f)
            )
            for (d in 0 until 3) {
                val a = Math.toRadians((spin * (1f + ring * 0.35f) + d * 120f + ring * 50f).toDouble())
                val ex = rx * cos(a); val ey = ry * sin(a)
                val px = cx + (ex * cos(tilt) - ey * sin(tilt)).toFloat()
                val py = cy + (ex * sin(tilt) + ey * cos(tilt)).toFloat()
                drawCircle(colors[(ring + d) % colors.size], radius = 6f - ring, center = Offset(px, py))
                drawCircle(Color.White.copy(alpha = 0.9f), radius = 2f, center = Offset(px - 1.5f, py - 1.5f))
            }
        }
    }
}

/** Full-screen animated 3D background for one screen identity. Non-interactive. */
@Composable
fun SceneBackground(spec: SceneSpec, modifier: Modifier = Modifier) {
    // Calm (default): one still frame of the scene — identity colours and
    // shapes remain, nothing drifts/spins/pulses. Full: original motion.
    val drift: Float
    val spin: Float
    val pulse: Float
    if (AnimationPrefs.fullAnimations) {
        val transition = rememberInfiniteTransition(label = "scene-${spec.id}")
        val d by transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(8500, easing = LinearEasing), RepeatMode.Reverse),
            label = "sceneDrift"
        )
        val s by transition.animateFloat(
            initialValue = 0f, targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(30000, easing = LinearEasing), RepeatMode.Restart),
            label = "sceneSpin"
        )
        val p by transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
            label = "scenePulse"
        )
        drift = d; spin = s; pulse = p
    } else {
        drift = 0.5f; spin = 40f; pulse = 0.5f
    }
    // Decorative only: pinned behind content (zIndex -1), no semantics,
    // no pointer input — can never block taps on any screen.
    Canvas(modifier = modifier.zIndex(-1f).clearAndSetSemantics {}.fillMaxSize()) {
        val w = size.width; val h = size.height
        drawRect(brush = Brush.verticalGradient(spec.sky))
        // Shared parallax colour orbs (two depth layers, opposite drift).
        orb(Offset(w * (0.02f + 0.3f * drift), h * 0.06f), w * 0.85f, spec.primary, 0.55f)
        orb(Offset(w * (1.02f - 0.3f * drift), h * 0.36f), w * 0.9f, spec.secondary, 0.5f)
        orb(Offset(w * (0.08f + 0.25f * drift), h * 0.94f), w * 0.75f, spec.accent, 0.42f)
        when (spec.variant) {
            SceneVariant.NebulaSpheres -> nebula(spec, drift, spin)
            SceneVariant.OrbitRings -> orbitRings(spec, drift, spin)
            SceneVariant.PulseRings -> pulseRings(spec, drift, pulse)
            SceneVariant.DataBars -> dataBars(spec, drift, spin)
            SceneVariant.FloatingOrbs -> floatingOrbs(spec, drift)
            SceneVariant.SparkleOrbit -> sparkleOrbit(spec, drift, spin)
            SceneVariant.DnaHelix -> dnaHelix(spec, spin)
            SceneVariant.GoldConfetti -> goldConfetti(spec, drift, spin)
            SceneVariant.RouteGrid -> routeGrid(spec, drift, spin)
            SceneVariant.LayeredGlass -> layeredGlass(spec, drift)
            SceneVariant.CalmWaves -> calmWaves(spec, drift)
        }
        sparkles(spec, drift, count = if (AnimationPrefs.fullAnimations) (if (spec.variant == SceneVariant.NebulaSpheres) 42 else 20) else 10)
    }
}

// ---------- drawing helpers ----------

private fun DrawScope.orb(center: Offset, radius: Float, color: Color, alpha: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.35f), Color.Transparent),
            center = center, radius = radius
        ),
        radius = radius, center = center
    )
}

private fun DrawScope.sphere(cx: Float, cy: Float, r: Float, color: Color, alpha: Float = 0.9f) {
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.95f * alpha), color.copy(alpha = alpha), color.copy(alpha = 0.3f * alpha)),
            center = Offset(cx - r * 0.35f, cy - r * 0.35f), radius = r * 1.45f
        ),
        radius = r, center = Offset(cx, cy)
    )
    drawCircle(Color.White.copy(alpha = 0.9f * alpha), radius = r * 0.17f, center = Offset(cx - r * 0.38f, cy - r * 0.42f))
}

private fun DrawScope.sparkles(spec: SceneSpec, drift: Float, count: Int) {
    val w = size.width; val h = size.height
    val dark = spec.variant == SceneVariant.NebulaSpheres
    for (i in 0 until count) {
        val fx = ((i * 137 + spec.seed * 31) % 100) / 100f
        val fy = (((i * 89 + spec.seed * 17) % 100) / 100f + drift * 0.04f) % 1f
        val twinkle = 0.35f + 0.45f * ((sin((drift * 6.28f + i).toDouble()).toFloat() + 1f) / 2f)
        drawCircle(
            color = (if (dark) Color.White else spec.primary).copy(alpha = twinkle * if (dark) 0.9f else 0.45f),
            radius = 1.8f + (i % 3),
            center = Offset(w * fx, h * fy)
        )
    }
}

private fun DrawScope.orbitDots(center: Offset, rx: Float, ry: Float, spin: Float, color: Color, dots: Int = 26, r: Float = 3.5f) {
    for (i in 0 until dots) {
        val a = Math.toRadians((spin + i * (360f / dots)).toDouble())
        drawCircle(
            color = color.copy(alpha = 0.35f + 0.4f * ((i % 5) / 5f)),
            radius = r,
            center = Offset(center.x + (rx * cos(a)).toFloat(), center.y + (ry * sin(a)).toFloat())
        )
    }
}

private fun DrawScope.nebula(spec: SceneSpec, drift: Float, spin: Float) {
    val w = size.width; val h = size.height
    orb(Offset(w * (0.85f - 0.25f * drift), h * 0.18f), w * 0.7f, spec.accent, 0.5f)
    orb(Offset(w * (0.15f + 0.2f * drift), h * 0.62f), w * 0.65f, spec.secondary, 0.55f)
    orbitDots(Offset(w * 0.5f, h * 0.2f), w * 0.46f, w * 0.2f, spin, Color.White, 30, 3f)
    orbitDots(Offset(w * 0.5f, h * 0.2f), w * 0.34f, w * 0.3f, -spin * 1.4f, spec.primary, 22, 2.6f)
    val spheres = listOf(
        Triple(0.84f - 0.08f * drift, 0.13f, 0.105f) to spec.secondary,
        Triple(0.12f + 0.06f * drift, 0.34f, 0.075f) to spec.primary,
        Triple(0.9f - 0.05f * drift, 0.52f, 0.06f) to spec.accent,
        Triple(0.08f + 0.04f * drift, 0.78f, 0.09f) to spec.primary,
        Triple(0.82f - 0.07f * drift, 0.88f, 0.11f) to spec.secondary,
        Triple(0.3f + 0.05f * drift, 0.93f, 0.05f) to spec.accent
    )
    spheres.forEach { (p, c) -> sphere(w * p.first, h * p.second, w * p.third, c) }
}

private fun DrawScope.orbitRings(spec: SceneSpec, drift: Float, spin: Float) {
    val w = size.width; val h = size.height
    val center = Offset(w * 0.5f, h * 0.3f)
    for (ring in 0 until 3) {
        val rx = w * (0.3f + ring * 0.13f); val ry = rx * 0.55f
        drawOval(
            color = listOf(spec.primary, spec.secondary, spec.accent)[ring].copy(alpha = 0.4f),
            topLeft = Offset(center.x - rx, center.y - ry), size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 14f), spin * (ring + 1)))
        )
    }
    orbitDots(center, w * 0.43f, w * 0.24f, spin, spec.secondary, 28, 4f)
    sphere(w * (0.84f - 0.08f * drift), h * 0.15f, w * 0.09f, spec.secondary)
    sphere(w * (0.13f + 0.06f * drift), h * 0.5f, w * 0.065f, spec.primary)
    sphere(w * (0.88f - 0.05f * drift), h * 0.72f, w * 0.055f, spec.accent)
}

private fun DrawScope.pulseRings(spec: SceneSpec, drift: Float, pulse: Float) {
    val w = size.width; val h = size.height
    val center = Offset(w * 0.78f, h * 0.2f)
    for (i in 0 until 4) {
        val t = (pulse + i * 0.25f) % 1f
        drawCircle(
            color = spec.secondary.copy(alpha = 0.5f * (1f - t)),
            radius = w * (0.08f + 0.42f * t), center = center,
            style = Stroke(width = 5f)
        )
    }
    // Heartbeat polyline sweeping across the upper third.
    val baseY = h * 0.42f
    val path = Path()
    val pts = listOf(0f to 0f, 0.18f to 0f, 0.26f to -0.05f, 0.34f to 0.09f, 0.42f to -0.14f, 0.5f to 0.04f, 0.58f to 0f, 0.78f to 0f, 0.86f to -0.1f, 0.94f to 0.05f, 1f to 0f)
    pts.forEachIndexed { i, (fx, fy) ->
        val x = w * fx; val y = baseY + h * fy * (0.7f + 0.5f * pulse)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, spec.secondary.copy(alpha = 0.55f), style = Stroke(width = 5f))
    drawPath(path, spec.primary.copy(alpha = 0.35f), style = Stroke(width = 11f))
    // Flame-like rising orbs at the bottom.
    for (i in 0 until 9) {
        val fx = (i * 0.12f + 0.04f)
        val rise = ((drift + i * 0.13f) % 1f)
        sphere(w * fx, h * (1.02f - 0.3f * rise), w * (0.035f + 0.02f * (i % 3)), if (i % 2 == 0) spec.primary else spec.accent, 0.75f * (1f - rise * 0.5f))
    }
}

private fun DrawScope.dataBars(spec: SceneSpec, drift: Float, spin: Float) {
    val w = size.width; val h = size.height
    val baseY = h * 0.97f
    val bars = 7
    val slot = w / bars
    val depth = 16f
    for (i in 0 until bars) {
        val grow = 0.55f + 0.45f * ((sin(Math.toRadians((spin * 2f + i * 55f).toDouble())).toFloat() + 1f) / 2f)
        val barH = h * (0.16f + 0.3f * ((i * 37 % 10) / 10f)) * grow
        val bw = slot * 0.52f
        val x = slot * i + slot * 0.24f
        val y = baseY - barH
        val color = if (i % 2 == 0) spec.primary else spec.secondary
        // 3D side + top faces, then front face.
        drawPath(Path().apply {
            moveTo(x + bw, y); lineTo(x + bw + depth, y - depth); lineTo(x + bw + depth, baseY - depth); lineTo(x + bw, baseY); close()
        }, color.copy(alpha = 0.35f))
        drawPath(Path().apply {
            moveTo(x, y); lineTo(x + depth, y - depth); lineTo(x + bw + depth, y - depth); lineTo(x + bw, y); close()
        }, Color.White.copy(alpha = 0.65f))
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.75f), spec.accent.copy(alpha = 0.45f))),
            topLeft = Offset(x, y), size = Size(bw, barH), cornerRadius = CornerRadius(10f, 10f)
        )
        sphere(x + bw / 2f, y - 26f - 10f * drift, 6f, color, 0.9f)
    }
    // Floating data points joined by a trend line.
    var prev: Offset? = null
    for (i in 0 until 8) {
        val p = Offset(w * (0.06f + i * 0.125f), h * (0.3f - 0.16f * ((i * 53 % 10) / 10f) - 0.02f * drift))
        prev?.let { drawLine(spec.accent.copy(alpha = 0.5f), it, p, strokeWidth = 3.5f) }
        drawCircle(Color.White.copy(alpha = 0.9f), 7f, p)
        drawCircle(spec.primary, 4.5f, p)
        prev = p
    }
}

private fun DrawScope.floatingOrbs(spec: SceneSpec, drift: Float) {
    val w = size.width; val h = size.height
    val colors = listOf(spec.primary, spec.secondary, spec.accent)
    for (i in 0 until 15) {
        val fx = ((i * 61 + spec.seed * 23) % 100) / 100f
        val rise = ((i * 0.17f + drift * 0.55f) % 1f)
        val sway = sin((drift * 6.28f + i * 1.7f).toDouble()).toFloat() * 0.03f
        sphere(
            w * (fx + sway), h * (1.05f - 1.15f * rise),
            w * (0.03f + 0.045f * ((i * 29 % 10) / 10f)),
            colors[i % 3], 0.55f + 0.35f * ((i % 4) / 4f)
        )
    }
}

private fun DrawScope.sparkleOrbit(spec: SceneSpec, drift: Float, spin: Float) {
    val w = size.width; val h = size.height
    val center = Offset(w * 0.5f, h * 0.26f)
    orbitDots(center, w * 0.46f, w * 0.2f, spin, spec.primary, 30, 4f)
    orbitDots(center, w * 0.34f, w * 0.3f, -spin * 1.5f, spec.secondary, 24, 3.4f)
    orbitDots(Offset(w * 0.5f, h * 0.78f), w * 0.42f, w * 0.16f, spin * 0.7f, spec.accent, 22, 3f)
    sphere(w * (0.85f - 0.07f * drift), h * 0.14f, w * 0.08f, spec.secondary)
    sphere(w * (0.14f + 0.06f * drift), h * 0.55f, w * 0.06f, spec.primary)
    // Four-point sparkle stars.
    for (i in 0 until 12) {
        val fx = ((i * 83 + 9) % 100) / 100f
        val fy = ((i * 47 + 5) % 100) / 100f
        val s = 10f + 14f * ((sin((drift * 6.28f + i * 2.1f).toDouble()).toFloat() + 1f) / 2f)
        val cx = w * fx; val cy = h * fy
        drawPath(Path().apply {
            moveTo(cx, cy - s); quadraticBezierTo(cx, cy, cx + s, cy); quadraticBezierTo(cx, cy, cx, cy + s)
            quadraticBezierTo(cx, cy, cx - s, cy); quadraticBezierTo(cx, cy, cx, cy - s); close()
        }, (if (i % 2 == 0) spec.secondary else spec.primary).copy(alpha = 0.65f))
    }
}

private fun DrawScope.dnaHelix(spec: SceneSpec, spin: Float) {
    val w = size.width; val h = size.height
    fun helix(cx: Float, amp: Float, alpha: Float, phase: Float) {
        val steps = 26
        var prevA: Offset? = null; var prevB: Offset? = null
        for (i in 0 until steps) {
            val t = i / (steps - 1f)
            val y = h * (0.04f + 0.92f * t)
            val a = Math.toRadians((spin * 2f + phase + t * 540f).toDouble())
            val pa = Offset(cx + (amp * sin(a)).toFloat(), y)
            val pb = Offset(cx - (amp * sin(a)).toFloat(), y)
            if (i % 2 == 0) drawLine(spec.accent.copy(alpha = 0.4f * alpha), pa, pb, strokeWidth = 3f)
            prevA?.let { drawLine(spec.primary.copy(alpha = 0.55f * alpha), it, pa, strokeWidth = 4f) }
            prevB?.let { drawLine(spec.secondary.copy(alpha = 0.55f * alpha), it, pb, strokeWidth = 4f) }
            val depthScale = 0.6f + 0.4f * ((cos(a).toFloat() + 1f) / 2f)
            sphere(pa.x, pa.y, 9f * depthScale, spec.primary, alpha)
            sphere(pb.x, pb.y, 9f * (1.6f - depthScale), spec.secondary, alpha)
            prevA = pa; prevB = pb
        }
    }
    helix(w * 0.86f, w * 0.11f, 0.95f, 0f)
    helix(w * 0.1f, w * 0.08f, 0.45f, 140f)
}

private fun DrawScope.goldConfetti(spec: SceneSpec, drift: Float, spin: Float) {
    val w = size.width; val h = size.height
    // Trophy glow halo top-centre.
    orb(Offset(w * 0.5f, h * 0.14f), w * 0.55f, spec.accent, 0.75f)
    drawCircle(spec.primary.copy(alpha = 0.5f), radius = w * 0.2f, center = Offset(w * 0.5f, h * 0.14f), style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), spin)))
    val colors = listOf(spec.primary, spec.secondary, spec.accent, Color(0xFFFF7A45))
    for (i in 0 until 34) {
        val fx = ((i * 71 + spec.seed * 19) % 100) / 100f
        val fall = ((i * 0.23f + drift * 0.8f) % 1f)
        val cx = w * fx + sin((drift * 6.28f + i).toDouble()).toFloat() * 14f
        val cy = h * fall
        withTransform({ rotate(spin * (1f + (i % 3) * 0.5f) + i * 40f, Offset(cx, cy)) }) {
            if (i % 3 == 0) drawCircle(colors[i % 4].copy(alpha = 0.8f), radius = 5f, center = Offset(cx, cy))
            else drawRoundRect(colors[i % 4].copy(alpha = 0.75f), topLeft = Offset(cx - 7f, cy - 3.5f), size = Size(14f, 7f), cornerRadius = CornerRadius(3f, 3f))
        }
    }
}

private fun DrawScope.routeGrid(spec: SceneSpec, drift: Float, spin: Float) {
    val w = size.width; val h = size.height
    val horizon = h * 0.55f
    // Perspective floor grid.
    for (i in 0..8) {
        val t = i / 8f
        val y = horizon + (h - horizon) * t * t
        drawLine(spec.primary.copy(alpha = 0.18f + 0.3f * t), Offset(0f, y), Offset(w, y), strokeWidth = 2.5f)
    }
    for (i in -6..6) {
        drawLine(
            spec.secondary.copy(alpha = 0.3f),
            Offset(w * 0.5f + i * w * 0.03f, horizon),
            Offset(w * 0.5f + i * w * 0.22f, h), strokeWidth = 2.5f
        )
    }
    // Animated dashed route wave with pins.
    val route = Path().apply {
        moveTo(w * 0.05f, h * 0.82f)
        cubicTo(w * 0.3f, h * (0.55f + 0.05f * drift), w * 0.45f, h * 0.85f, w * 0.65f, h * 0.5f)
        cubicTo(w * 0.8f, h * 0.28f, w * 0.88f, h * 0.4f, w * 0.95f, h * 0.22f)
    }
    drawPath(route, spec.primary.copy(alpha = 0.35f), style = Stroke(width = 13f))
    drawPath(route, spec.primary.copy(alpha = 0.85f), style = Stroke(width = 6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(26f, 20f), -spin * 2f)))
    listOf(0.05f to 0.82f, 0.65f to 0.5f, 0.95f to 0.22f).forEachIndexed { i, (fx, fy) ->
        sphere(w * fx, h * fy, 13f + 3f * drift, if (i == 2) Color(0xFFE63946) else spec.secondary)
    }
    sphere(w * (0.16f + 0.05f * drift), h * 0.16f, w * 0.055f, spec.accent, 0.8f)
}

private fun DrawScope.layeredGlass(spec: SceneSpec, drift: Float) {
    val w = size.width; val h = size.height
    // Avatar ring glow.
    orb(Offset(w * 0.5f, h * 0.16f), w * 0.42f, spec.secondary, 0.65f)
    drawCircle(spec.primary.copy(alpha = 0.55f), radius = w * 0.17f, center = Offset(w * 0.5f, h * 0.16f), style = Stroke(width = 5f))
    drawCircle(spec.accent.copy(alpha = 0.45f), radius = w * 0.22f, center = Offset(w * 0.5f, h * 0.16f), style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), drift * 120f)))
    // Stacked tilted glass sheets.
    for (i in 0 until 5) {
        val cx = w * (0.5f + (i - 2) * 0.09f) + (drift - 0.5f) * 30f * (i - 2)
        val cy = h * (0.42f + i * 0.13f)
        withTransform({ rotate(-9f + i * 4.5f, Offset(cx, cy)) }) {
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.5f), spec.secondary.copy(alpha = 0.22f))),
                topLeft = Offset(cx - w * 0.42f, cy - h * 0.055f), size = Size(w * 0.84f, h * 0.11f),
                cornerRadius = CornerRadius(36f, 36f)
            )
            drawRoundRect(
                color = spec.primary.copy(alpha = 0.35f),
                topLeft = Offset(cx - w * 0.42f, cy - h * 0.055f), size = Size(w * 0.84f, h * 0.11f),
                cornerRadius = CornerRadius(36f, 36f), style = Stroke(width = 2.5f)
            )
        }
    }
}

private fun DrawScope.calmWaves(spec: SceneSpec, drift: Float) {
    val w = size.width; val h = size.height
    val colors = listOf(spec.primary, spec.secondary, spec.accent, spec.secondary)
    for (band in 0 until 4) {
        val baseY = h * (0.62f + band * 0.1f)
        val amp = h * (0.035f + band * 0.012f)
        val path = Path().apply {
            moveTo(0f, h)
            var x = 0f
            while (x <= w) {
                val y = baseY + sin((x / w * 6.28f + drift * 6.28f * (1f + band * 0.3f) + band * 1.4f).toDouble()).toFloat() * amp
                lineTo(x, y)
                x += w / 24f
            }
            lineTo(w, h); close()
        }
        drawPath(path, colors[band].copy(alpha = 0.14f + band * 0.05f))
    }
    // One gentle wave line near the top.
    val top = Path()
    var x = 0f
    while (x <= w) {
        val y = h * 0.18f + sin((x / w * 6.28f - drift * 6.28f).toDouble()).toFloat() * h * 0.03f
        if (x == 0f) top.moveTo(x, y) else top.lineTo(x, y)
        x += w / 24f
    }
    drawPath(top, spec.secondary.copy(alpha = 0.5f), style = Stroke(width = 4f))
    sphere(w * (0.84f - 0.04f * drift), h * 0.12f, w * 0.05f, spec.secondary, 0.7f)
    sphere(w * (0.14f + 0.04f * drift), h * 0.4f, w * 0.04f, spec.primary, 0.6f)
}
