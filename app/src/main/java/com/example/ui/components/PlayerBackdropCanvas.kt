package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class PlayerVisualStyle(
    val label: String,
    val subtitle: String,
    val primaryColor: Color,
    val secondaryColor: Color
) {
    COLOR_BUBBLES(
        label = "Color Bubbles",
        subtitle = "Iridescent soap orbs",
        primaryColor = VioletPrimary,
        secondaryColor = CyanAccent
    ),
    AURORA_WAVES(
        label = "Aurora Waves",
        subtitle = "Harmonic vinyl ripples",
        primaryColor = CyanAccent,
        secondaryColor = ElectricBlue
    ),
    PRISM_GLOW(
        label = "Prism Glow",
        subtitle = "Crystal facets & dust",
        primaryColor = ElectricBlue,
        secondaryColor = RoseFavourite
    ),
    COSMIC_NEBULA(
        label = "Cosmic Nebula",
        subtitle = "Constellations & meteors",
        primaryColor = Color(0xFF6366F1),
        secondaryColor = CyanAccent
    ),
    LIQUID_LAVA(
        label = "Liquid Lava",
        subtitle = "Morphing warm lava orbs",
        primaryColor = Color(0xFFFF6B35),
        secondaryColor = RoseFavourite
    ),
    FIREFLY_MEADOW(
        label = "Firefly Glow",
        subtitle = "Weaving neon fireflies",
        primaryColor = EmeraldSuccess,
        secondaryColor = AmberWarning
    ),
    SOUND_SPECTRUM(
        label = "Sound Spectrum",
        subtitle = "360° & horizon equalizer",
        primaryColor = VioletPrimary,
        secondaryColor = EmeraldSuccess
    ),
    SAKURA_DRIFT(
        label = "Sakura Drift",
        subtitle = "Tumbling silk petals",
        primaryColor = Color(0xFFF472B6),
        secondaryColor = Color(0xFFFDE68A)
    ),
    LASER_GRID(
        label = "Laser Grid",
        subtitle = "Synthwave horizon beams",
        primaryColor = RoseFavourite,
        secondaryColor = CyanAccent
    ),
    STUDIO_CALM(
        label = "Studio Calm",
        subtitle = "Minimal ambient glow",
        primaryColor = VioletPrimary,
        secondaryColor = Color(0xFF94A3B8)
    );

    fun next(): PlayerVisualStyle {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }

    companion object {
        fun fromRaw(raw: String?): PlayerVisualStyle {
            if (raw.isNullOrBlank()) return COLOR_BUBBLES
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
                ?: COLOR_BUBBLES
        }
    }
}

private data class BubbleSpec(
    val xFraction: Float,
    val yOffset: Float,
    val radiusFraction: Float,
    val speed: Float,
    val swayAmplitude: Float,
    val swayFrequency: Float,
    val phase: Float,
    val color: Color,
    val secondaryColor: Color,
    val alphaScale: Float
)

private data class PrismSpec(
    val xFraction: Float,
    val yFraction: Float,
    val sizeFraction: Float,
    val rotationSpeed: Float,
    val sides: Int,
    val color: Color,
    val driftPhase: Float
)

/**
 * Dynamic, translucent multi-color animated canvas backdrop rendered behind the Now Playing screen.
 * Supports 10 distinct live visual backdrops that respond smoothly to playback state and theme mode.
 */
@Composable
fun PlayerBackdropCanvas(
    isPlaying: Boolean,
    visualStyle: PlayerVisualStyle,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val reduceMotion = LocalReduceMotion.current

    val infinite = rememberInfiniteTransition(label = "player_backdrop_motion")
    val slowPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isPlaying) 14_000 else 28_000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_phase"
    )
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isPlaying) 3_600 else 7_200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_phase"
    )

    val effectivePhase = if (reduceMotion) 0.25f else slowPhase
    val effectivePulse = if (reduceMotion) 0.5f else pulsePhase
    val intensity = if (isPlaying) 1f else 0.58f
    val themeAlphaBoost = if (isDark) 1f else 0.72f

    val bubbles = remember {
        val palette = listOf(
            VioletPrimary to CyanAccent,
            CyanAccent to ElectricBlue,
            RoseFavourite to AmberWarning,
            ElectricBlue to VioletPrimary,
            EmeraldSuccess to CyanAccent,
            AmberWarning to RoseFavourite,
            Color(0xFFD946EF) to VioletPrimary,
            Color(0xFF38BDF8) to EmeraldSuccess
        )
        List(18) { i ->
            val (c1, c2) = palette[i % palette.size]
            BubbleSpec(
                xFraction = ((i * 0.19f + 0.07f) % 0.92f) + 0.04f,
                yOffset = (i * 0.137f) % 1f,
                radiusFraction = 0.045f + ((i * 37) % 100) / 100f * 0.095f,
                speed = 0.65f + ((i * 23) % 10) * 0.08f,
                swayAmplitude = 0.03f + ((i * 17) % 5) * 0.012f,
                swayFrequency = 1f + (i % 3),
                phase = i * 0.7f,
                color = c1,
                secondaryColor = c2,
                alphaScale = 0.75f + (i % 4) * 0.10f
            )
        }
    }

    val prisms = remember {
        val colors = listOf(VioletPrimary, CyanAccent, RoseFavourite, ElectricBlue, AmberWarning, EmeraldSuccess)
        List(11) { i ->
            PrismSpec(
                xFraction = ((i * 0.23f + 0.11f) % 0.86f) + 0.07f,
                yFraction = ((i * 0.17f + 0.08f) % 0.84f) + 0.08f,
                sizeFraction = 0.06f + (i % 4) * 0.035f,
                rotationSpeed = if (i % 2 == 0) 1f else -1f,
                sides = if (i % 3 == 0) 6 else 4,
                color = colors[i % colors.size],
                driftPhase = i * 0.9f
            )
        }
    }

    val effectSpecs = rememberBackdropEffectSpecs()

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val effectiveAlpha = intensity * themeAlphaBoost

        // Style-matched ambient shifting aurora clouds present behind all animations
        drawAuroraClouds(
            phase = effectivePhase,
            pulse = effectivePulse,
            intensity = effectiveAlpha,
            visualStyle = visualStyle
        )

        when (visualStyle) {
            PlayerVisualStyle.COLOR_BUBBLES -> {
                drawTranslucentColorBubbles(
                    bubbles = bubbles,
                    phase = effectivePhase,
                    pulse = effectivePulse,
                    alphaMult = effectiveAlpha
                )
            }

            PlayerVisualStyle.AURORA_WAVES -> {
                drawNeonSoundWavesAndRipples(
                    phase = effectivePhase,
                    pulse = effectivePulse,
                    alphaMult = effectiveAlpha
                )
            }

            PlayerVisualStyle.PRISM_GLOW -> {
                drawPrismGeometryAndStardust(
                    prisms = prisms,
                    phase = effectivePhase,
                    pulse = effectivePulse,
                    alphaMult = effectiveAlpha
                )
            }

            PlayerVisualStyle.COSMIC_NEBULA -> {
                drawCosmicNebula(
                    stars = effectSpecs.stars,
                    phase = effectivePhase,
                    pulse = effectivePulse,
                    alphaMult = effectiveAlpha
                )
            }

            PlayerVisualStyle.LIQUID_LAVA -> {
                drawLiquidLava(
                    blobs = effectSpecs.lavaBlobs,
                    phase = effectivePhase,
                    pulse = effectivePulse,
                    alphaMult = effectiveAlpha
                )
            }

            PlayerVisualStyle.FIREFLY_MEADOW -> {
                drawFireflyMeadow(
                    fireflies = effectSpecs.fireflies,
                    phase = effectivePhase,
                    pulse = effectivePulse,
                    alphaMult = effectiveAlpha
                )
            }

            PlayerVisualStyle.SOUND_SPECTRUM -> {
                drawSoundSpectrum(
                    phase = effectivePhase,
                    pulse = effectivePulse,
                    alphaMult = effectiveAlpha
                )
            }

            PlayerVisualStyle.SAKURA_DRIFT -> {
                drawSakuraDrift(
                    petals = effectSpecs.petals,
                    phase = effectivePhase,
                    pulse = effectivePulse,
                    alphaMult = effectiveAlpha
                )
            }

            PlayerVisualStyle.LASER_GRID -> {
                drawLaserGrid(
                    phase = effectivePhase,
                    pulse = effectivePulse,
                    alphaMult = effectiveAlpha
                )
            }

            PlayerVisualStyle.STUDIO_CALM -> Unit
        }
    }
}

private fun DrawScope.drawAuroraClouds(
    phase: Float,
    pulse: Float,
    intensity: Float,
    visualStyle: PlayerVisualStyle
) {
    val w = size.width
    val h = size.height
    val angle = phase * 2f * PI.toFloat()
    val subtleOnly = visualStyle == PlayerVisualStyle.STUDIO_CALM
    val alphaScale = if (subtleOnly) 0.14f * intensity else 0.23f * intensity

    val (cloud1, cloud2, cloud3) = when (visualStyle) {
        PlayerVisualStyle.LIQUID_LAVA -> Triple(Color(0xFFFF6B35), RoseFavourite, AmberWarning)
        PlayerVisualStyle.FIREFLY_MEADOW -> Triple(EmeraldSuccess, AmberWarning, CyanAccent)
        PlayerVisualStyle.SAKURA_DRIFT -> Triple(Color(0xFFF472B6), VioletPrimary, Color(0xFFFDE68A))
        PlayerVisualStyle.COSMIC_NEBULA -> Triple(Color(0xFF4F46E5), CyanAccent, VioletPrimary)
        PlayerVisualStyle.LASER_GRID -> Triple(RoseFavourite, VioletPrimary, CyanAccent)
        PlayerVisualStyle.SOUND_SPECTRUM -> Triple(ElectricBlue, VioletPrimary, EmeraldSuccess)
        else -> Triple(VioletPrimary, CyanAccent, RoseFavourite)
    }

    val c1Center = Offset(
        x = w * (0.25f + 0.18f * cos(angle)),
        y = h * (0.24f + 0.10f * sin(angle))
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(cloud1.copy(alpha = alphaScale), Color.Transparent),
            center = c1Center,
            radius = w * (0.68f + 0.08f * pulse)
        ),
        radius = w * (0.68f + 0.08f * pulse),
        center = c1Center
    )

    val c2Center = Offset(
        x = w * (0.76f + 0.16f * sin(angle * 0.9f)),
        y = h * (0.42f + 0.12f * cos(angle * 0.8f))
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(cloud2.copy(alpha = alphaScale * 0.95f), Color.Transparent),
            center = c2Center,
            radius = w * (0.62f + 0.06f * (1f - pulse))
        ),
        radius = w * (0.62f + 0.06f * (1f - pulse)),
        center = c2Center
    )

    val c3Center = Offset(
        x = w * (0.48f + 0.20f * cos(angle + 2.1f)),
        y = h * (0.78f + 0.08f * sin(angle + 1.4f))
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(cloud3.copy(alpha = alphaScale * 0.85f), Color.Transparent),
            center = c3Center,
            radius = w * 0.60f
        ),
        radius = w * 0.60f,
        center = c3Center
    )
}

private fun DrawScope.drawTranslucentColorBubbles(
    bubbles: List<BubbleSpec>,
    phase: Float,
    pulse: Float,
    alphaMult: Float
) {
    val w = size.width
    val h = size.height
    val minDim = minOf(w, h)

    bubbles.forEach { b ->
        // Continuous upward floating wrap-around
        val progress = (b.yOffset + phase * b.speed) % 1f
        val radius = minDim * b.radiusFraction * (0.94f + 0.12f * sin(pulse * PI.toFloat() + b.phase))
        val travelHeight = h + radius * 2.6f
        val cy = (h + radius * 1.3f) - (progress * travelHeight)
        val sway = sin((progress * 2f * PI.toFloat() * b.swayFrequency) + b.phase) * (w * b.swayAmplitude)
        val cx = (w * b.xFraction + sway).coerceIn(-radius, w + radius)
        val center = Offset(cx, cy)

        // Smooth fade in at bottom & fade out at top edge
        val edgeFade = when {
            progress < 0.12f -> progress / 0.12f
            progress > 0.86f -> ((1f - progress) / 0.14f).coerceAtLeast(0f)
            else -> 1f
        }
        val a = (edgeFade * b.alphaScale * alphaMult).coerceIn(0f, 1f)
        if (a <= 0.01f) return@forEach

        // Translucent iridescent glass bubble body
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.05f * a),
                    0.48f to b.color.copy(alpha = 0.14f * a),
                    0.82f to b.secondaryColor.copy(alpha = 0.28f * a),
                    1.0f to b.color.copy(alpha = 0.36f * a)
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // Luminous translucent rim stroke
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.45f * a),
                    b.color.copy(alpha = 0.42f * a),
                    b.secondaryColor.copy(alpha = 0.38f * a)
                ),
                start = Offset(cx - radius, cy - radius),
                end = Offset(cx + radius, cy + radius)
            ),
            radius = radius,
            center = center,
            style = Stroke(width = (radius * 0.055f).coerceIn(1.5f, 3.2f))
        )

        // Specular soap-bubble highlight glint (top-left)
        val glintCenter = Offset(cx - radius * 0.34f, cy - radius * 0.34f)
        drawCircle(
            color = Color.White.copy(alpha = 0.52f * a),
            radius = (radius * 0.17f).coerceAtLeast(2.2f),
            center = glintCenter
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.30f * a),
            radius = (radius * 0.08f).coerceAtLeast(1.4f),
            center = Offset(cx - radius * 0.12f, cy - radius * 0.52f)
        )
    }
}

private fun DrawScope.drawNeonSoundWavesAndRipples(
    phase: Float,
    pulse: Float,
    alphaMult: Float
) {
    val w = size.width
    val h = size.height
    val twoPi = 2f * PI.toFloat()

    // Expanding translucent pulse rings radiating behind the vinyl platter
    val platterCenter = Offset(w * 0.5f, h * 0.36f)
    val maxRingRadius = minOf(w, h) * 0.62f
    val ringColors = listOf(VioletPrimary, CyanAccent, RoseFavourite, ElectricBlue)
    for (i in 0 until 4) {
        val ringProgress = (phase * 2f + i * 0.25f) % 1f
        val r = minOf(w, h) * 0.16f + ringProgress * maxRingRadius
        val ringAlpha = (1f - ringProgress).coerceIn(0f, 1f) * 0.34f * alphaMult
        drawCircle(
            color = ringColors[i].copy(alpha = ringAlpha),
            radius = r,
            center = platterCenter,
            style = Stroke(width = 3.5f * (1f - ringProgress * 0.5f))
        )
    }

    // Layered translucent flowing harmonic soundwaves
    val waveConfigs = listOf(
        Triple(0.30f, VioletPrimary, 1.8f),
        Triple(0.46f, CyanAccent, 2.4f),
        Triple(0.62f, RoseFavourite, 1.5f),
        Triple(0.76f, AmberWarning, 2.1f)
    )
    val steps = 42
    waveConfigs.forEachIndexed { idx, (yFrac, color, freq) ->
        val path = Path()
        val baseY = h * yFrac
        val amp = h * (0.032f + 0.014f * pulse) * (if (idx % 2 == 0) 1f else -1f)
        val waveShift = phase * twoPi * (1f + idx * 0.5f)
        for (s in 0..steps) {
            val t = s.toFloat() / steps.toFloat()
            val x = t * w
            val y = baseY +
                sin(t * twoPi * freq + waveShift) * amp +
                cos(t * twoPi * (freq * 0.5f) - waveShift * 0.7f) * (amp * 0.45f)
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    color.copy(alpha = 0.36f * alphaMult),
                    Color.White.copy(alpha = 0.24f * alphaMult),
                    color.copy(alpha = 0.36f * alphaMult),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 4.5f)
        )
    }
}

private fun DrawScope.drawPrismGeometryAndStardust(
    prisms: List<PrismSpec>,
    phase: Float,
    pulse: Float,
    alphaMult: Float
) {
    val w = size.width
    val h = size.height
    val minDim = minOf(w, h)
    val twoPi = 2f * PI.toFloat()

    // Soft rotating translucent geometric polygons
    prisms.forEach { p ->
        val cx = w * p.xFraction + sin(phase * twoPi + p.driftPhase) * (w * 0.05f)
        val cy = h * p.yFraction + cos(phase * twoPi + p.driftPhase) * (h * 0.04f)
        val r = minDim * p.sizeFraction * (0.92f + 0.14f * pulse)
        val rotDeg = (phase * 360f * p.rotationSpeed) + (p.driftPhase * 40f)

        rotate(degrees = rotDeg, pivot = Offset(cx, cy)) {
            val poly = Path()
            for (k in 0 until p.sides) {
                val theta = (k.toFloat() / p.sides.toFloat()) * twoPi
                val px = cx + r * cos(theta)
                val py = cy + r * sin(theta)
                if (k == 0) poly.moveTo(px, py) else poly.lineTo(px, py)
            }
            poly.close()
            drawPath(
                path = poly,
                color = p.color.copy(alpha = 0.13f * alphaMult)
            )
            drawPath(
                path = poly,
                color = p.color.copy(alpha = 0.38f * alphaMult),
                style = Stroke(width = 2.2f)
            )
        }
    }

    // Drifting luminous stardust motes
    for (i in 0 until 24) {
        val sx = w * (((i * 0.31f + phase * 0.18f) % 1f))
        val sy = h * (((i * 0.19f + 1f - phase * (0.25f + (i % 3) * 0.12f)) % 1f))
        val twinkle = (0.35f + 0.65f * sin(phase * twoPi * 2f + i * 1.1f).let { (it + 1f) / 2f })
        drawCircle(
            color = Color.White.copy(alpha = 0.42f * twinkle * alphaMult),
            radius = (2.2f + (i % 4) * 1.4f),
            center = Offset(sx, sy)
        )
    }
}
