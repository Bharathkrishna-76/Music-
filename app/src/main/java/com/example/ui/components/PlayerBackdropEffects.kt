package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal data class StarSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val twinkleSpeed: Float,
    val phase: Float,
    val driftX: Float,
    val driftY: Float,
    val color: Color
)

internal data class LavaBlobSpec(
    val xFraction: Float,
    val yOffset: Float,
    val radiusFraction: Float,
    val speed: Float,
    val stretchFactor: Float,
    val swayAmplitude: Float,
    val phase: Float,
    val coreColor: Color,
    val edgeColor: Color
)

internal data class FireflySpec(
    val centerX: Float,
    val centerY: Float,
    val ampX: Float,
    val ampY: Float,
    val freqX: Float,
    val freqY: Float,
    val phase: Float,
    val size: Float,
    val color: Color
)

internal data class PetalSpec(
    val xOffset: Float,
    val yOffset: Float,
    val sizeFraction: Float,
    val fallSpeed: Float,
    val driftSpeed: Float,
    val spinSpeed: Float,
    val phase: Float,
    val color: Color,
    val depthAlpha: Float
)

internal data class BackdropEffectSpecs(
    val stars: List<StarSpec>,
    val lavaBlobs: List<LavaBlobSpec>,
    val fireflies: List<FireflySpec>,
    val petals: List<PetalSpec>
)

@Composable
internal fun rememberBackdropEffectSpecs(): BackdropEffectSpecs = remember {
    val starPalette = listOf(
        Color.White,
        CyanAccent,
        Color(0xFFC4B5FD),
        ElectricBlue,
        Color(0xFFFDE68A)
    )
    val stars = List(28) { i ->
        StarSpec(
            xFraction = ((i * 0.271f + 0.09f) % 0.90f) + 0.05f,
            yFraction = ((i * 0.193f + 0.06f) % 0.86f) + 0.06f,
            radius = 2.0f + (i % 4) * 1.15f,
            twinkleSpeed = 1f + (i % 3),
            phase = i * 0.83f,
            driftX = 0.015f + (i % 3) * 0.008f,
            driftY = 0.012f + (i % 4) * 0.006f,
            color = starPalette[i % starPalette.size]
        )
    }

    val lavaPalette = listOf(
        Color(0xFFFF6B35) to RoseFavourite,
        AmberWarning to Color(0xFFFF4D6D),
        Color(0xFFE879F9) to VioletPrimary,
        RoseFavourite to Color(0xFFFF9E00),
        Color(0xFFFB7185) to Color(0xFF9333EA),
        Color(0xFFF59E0B) to Color(0xFFEC4899)
    )
    val lavaBlobs = List(11) { i ->
        val (core, edge) = lavaPalette[i % lavaPalette.size]
        LavaBlobSpec(
            xFraction = ((i * 0.17f + 0.11f) % 0.80f) + 0.10f,
            yOffset = (i * 0.19f) % 1f,
            radiusFraction = 0.085f + (i % 4) * 0.036f,
            speed = 0.45f + (i % 5) * 0.11f,
            stretchFactor = 1.12f + (i % 3) * 0.14f,
            swayAmplitude = 0.04f + (i % 3) * 0.018f,
            phase = i * 1.15f,
            coreColor = core,
            edgeColor = edge
        )
    }

    val fireflyPalette = listOf(
        Color(0xFFFDE047),
        EmeraldSuccess,
        AmberWarning,
        Color(0xFF6EE7B7),
        CyanAccent
    )
    val fireflies = List(22) { i ->
        FireflySpec(
            centerX = ((i * 0.23f + 0.08f) % 0.84f) + 0.08f,
            centerY = ((i * 0.17f + 0.10f) % 0.80f) + 0.10f,
            ampX = 0.06f + (i % 4) * 0.032f,
            ampY = 0.05f + (i % 3) * 0.035f,
            freqX = 1f + (i % 3),
            freqY = 1f + ((i + 1) % 3),
            phase = i * 0.92f,
            size = 3.2f + (i % 4) * 1.4f,
            color = fireflyPalette[i % fireflyPalette.size]
        )
    }

    val petalPalette = listOf(
        Color(0xFFF9A8D4),
        Color(0xFFFBCFE8),
        RoseFavourite,
        Color(0xFFFDE68A),
        Color(0xFFE9D5FF)
    )
    val petals = List(20) { i ->
        PetalSpec(
            xOffset = (i * 0.173f) % 1f,
            yOffset = (i * 0.127f) % 1f,
            sizeFraction = 0.022f + (i % 4) * 0.009f,
            fallSpeed = 0.55f + (i % 5) * 0.12f,
            driftSpeed = 0.28f + (i % 3) * 0.10f,
            spinSpeed = if (i % 2 == 0) 1f else -1f,
            phase = i * 0.77f,
            color = petalPalette[i % petalPalette.size],
            depthAlpha = 0.55f + (i % 4) * 0.14f
        )
    }

    BackdropEffectSpecs(
        stars = stars,
        lavaBlobs = lavaBlobs,
        fireflies = fireflies,
        petals = petals
    )
}

/**
 * 1. COSMIC NEBULA: Twinkling starfield with constellation links, spiral galaxy halo, and shooting stars.
 */
internal fun DrawScope.drawCosmicNebula(
    stars: List<StarSpec>,
    phase: Float,
    pulse: Float,
    alphaMult: Float
) {
    val w = size.width
    val h = size.height
    val twoPi = 2f * PI.toFloat()
    val galaxyCenter = Offset(w * 0.5f, h * 0.36f)
    val maxOrbit = minOf(w, h) * 0.55f

    // Subtle spiraling nebula arms behind the vinyl platter
    val armColors = listOf(VioletPrimary, CyanAccent, ElectricBlue)
    for (arm in 0 until 3) {
        val armPath = Path()
        val baseAngle = phase * twoPi * 0.5f + arm * (twoPi / 3f)
        val steps = 28
        for (s in 0..steps) {
            val t = s.toFloat() / steps.toFloat()
            val theta = baseAngle + t * 3.4f
            val r = maxOrbit * (0.12f + t * 0.92f)
            val px = galaxyCenter.x + cos(theta) * r
            val py = galaxyCenter.y + sin(theta) * r * 0.68f
            if (s == 0) armPath.moveTo(px, py) else armPath.lineTo(px, py)
        }
        drawPath(
            path = armPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    armColors[arm].copy(alpha = 0.28f * alphaMult),
                    armColors[arm].copy(alpha = 0.08f * alphaMult),
                    Color.Transparent
                ),
                center = galaxyCenter,
                radius = maxOrbit
            ),
            style = Stroke(width = 18f + 6f * pulse, cap = StrokeCap.Round)
        )
    }

    // Compute live star positions & draw constellation edges between close neighbors
    val maxLinkDist = minOf(w, h) * 0.22f
    val xs = FloatArray(stars.size)
    val ys = FloatArray(stars.size)
    stars.forEachIndexed { idx, s ->
        xs[idx] = w * s.xFraction + sin(phase * twoPi + s.phase) * (w * s.driftX)
        ys[idx] = h * s.yFraction + cos(phase * twoPi + s.phase) * (h * s.driftY)
    }

    for (i in stars.indices) {
        for (j in i + 1 until stars.size) {
            val dist = hypot(xs[i] - xs[j], ys[i] - ys[j])
            if (dist < maxLinkDist) {
                val edgeAlpha = (1f - dist / maxLinkDist) * 0.20f * alphaMult
                drawLine(
                    color = CyanAccent.copy(alpha = edgeAlpha),
                    start = Offset(xs[i], ys[i]),
                    end = Offset(xs[j], ys[j]),
                    strokeWidth = 1.4f
                )
            }
        }
    }

    // Draw twinkling stars with soft halos
    stars.forEachIndexed { idx, s ->
        val twinkle = 0.35f + 0.65f * ((sin(phase * twoPi * s.twinkleSpeed + s.phase) + 1f) * 0.5f)
        val center = Offset(xs[idx], ys[idx])
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(s.color.copy(alpha = 0.42f * twinkle * alphaMult), Color.Transparent),
                center = center,
                radius = s.radius * 4.2f
            ),
            radius = s.radius * 4.2f,
            center = center
        )
        drawCircle(
            color = s.color.copy(alpha = 0.85f * twinkle * alphaMult),
            radius = s.radius,
            center = center
        )
    }

    // Two periodic diagonal shooting stars
    for (m in 0 until 2) {
        val cycle = (phase * 2f + m * 0.52f) % 1f
        if (cycle < 0.32f) {
            val t = cycle / 0.32f
            val fade = sin(t * PI.toFloat()).coerceIn(0f, 1f)
            val startX = w * (if (m == 0) 0.88f else 0.72f)
            val startY = h * (if (m == 0) 0.10f else 0.26f)
            val headX = startX - t * w * 0.62f
            val headY = startY + t * h * 0.24f
            val tailX = headX + w * 0.16f
            val tailY = headY - h * 0.062f
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.82f * fade * alphaMult),
                        CyanAccent.copy(alpha = 0.36f * fade * alphaMult),
                        Color.Transparent
                    ),
                    start = Offset(headX, headY),
                    end = Offset(tailX, tailY)
                ),
                start = Offset(headX, headY),
                end = Offset(tailX, tailY),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.90f * fade * alphaMult),
                radius = 3.6f,
                center = Offset(headX, headY)
            )
        }
    }
}

/**
 * 2. LIQUID LAVA: Warm viscous metaball-style lava lamp orbs rising and morphing smoothly.
 */
internal fun DrawScope.drawLiquidLava(
    blobs: List<LavaBlobSpec>,
    phase: Float,
    pulse: Float,
    alphaMult: Float
) {
    val w = size.width
    val h = size.height
    val minDim = minOf(w, h)
    val twoPi = 2f * PI.toFloat()

    // Warm thermal glow pool at the base
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFFFF5E3A).copy(alpha = 0.10f * alphaMult),
                RoseFavourite.copy(alpha = 0.22f * alphaMult)
            ),
            startY = h * 0.62f,
            endY = h
        ),
        topLeft = Offset(0f, h * 0.62f),
        size = Size(w, h * 0.38f)
    )

    blobs.forEach { b ->
        // Smooth vertical pendulum travel like a real lava lamp
        val wave = (sin(phase * twoPi * b.speed + b.phase) + 1f) * 0.5f
        val rBase = minDim * b.radiusFraction * (0.94f + 0.12f * pulse)
        val cx = w * b.xFraction + cos(phase * twoPi * 0.7f + b.phase) * (w * b.swayAmplitude)
        val cy = h * (0.14f + 0.72f * wave)

        // Vertical velocity stretches the molten blob dynamically
        val stretch = b.stretchFactor + 0.16f * abs(cos(phase * twoPi * b.speed + b.phase))
        val rx = rBase / kotlin.math.sqrt(stretch)
        val ry = rBase * stretch

        // Outer molten heat halo
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    b.coreColor.copy(alpha = 0.34f * alphaMult),
                    b.edgeColor.copy(alpha = 0.18f * alphaMult),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = maxOf(rx, ry) * 1.45f
            ),
            topLeft = Offset(cx - rx * 1.35f, cy - ry * 1.35f),
            size = Size(rx * 2.7f, ry * 2.7f)
        )

        // Translucent liquid wax body
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(
                    b.coreColor.copy(alpha = 0.44f * alphaMult),
                    b.edgeColor.copy(alpha = 0.32f * alphaMult)
                ),
                startY = cy - ry,
                endY = cy + ry
            ),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f)
        )

        // Glossy molten rim highlight
        drawOval(
            color = Color.White.copy(alpha = 0.24f * alphaMult),
            topLeft = Offset(cx - rx * 0.52f, cy - ry * 0.65f),
            size = Size(rx * 0.55f, ry * 0.36f)
        )
    }
}

/**
 * 3. FIREFLY GLOW: Bioluminescent fireflies weaving organic Lissajous paths with soft fading trails.
 */
internal fun DrawScope.drawFireflyMeadow(
    fireflies: List<FireflySpec>,
    phase: Float,
    pulse: Float,
    alphaMult: Float
) {
    val w = size.width
    val h = size.height
    val twoPi = 2f * PI.toFloat()

    fireflies.forEach { f ->
        val blink = 0.30f + 0.70f * ((sin(phase * twoPi * 3f + f.phase * 1.7f) + 1f) * 0.5f)
        val a = (blink * alphaMult).coerceIn(0f, 1f)

        // Draw 4 fading motion trail sparks behind each firefly
        for (step in 4 downTo 1) {
            val lagPhase = phase - step * 0.014f
            val tx = w * (f.centerX + sin(lagPhase * twoPi * f.freqX + f.phase) * f.ampX)
            val ty = h * (f.centerY + cos(lagPhase * twoPi * f.freqY + f.phase * 1.3f) * f.ampY)
            val trailAlpha = (1f - step / 5f) * 0.30f * a
            drawCircle(
                color = f.color.copy(alpha = trailAlpha),
                radius = f.size * (1f - step * 0.16f),
                center = Offset(tx, ty)
            )
        }

        val cx = w * (f.centerX + sin(phase * twoPi * f.freqX + f.phase) * f.ampX)
        val cy = h * (f.centerY + cos(phase * twoPi * f.freqY + f.phase * 1.3f) * f.ampY)
        val center = Offset(cx, cy)
        val haloRadius = f.size * (5.2f + 1.8f * pulse)

        // Soft bioluminescent aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    f.color.copy(alpha = 0.52f * a),
                    f.color.copy(alpha = 0.14f * a),
                    Color.Transparent
                ),
                center = center,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = center
        )

        // Bright warm core
        drawCircle(
            color = Color.White.copy(alpha = 0.88f * a),
            radius = f.size * 0.78f,
            center = center
        )
    }
}

/**
 * 4. SOUND SPECTRUM: 360° radial audio spectrum orbiting behind the vinyl + mirrored horizon equalizer.
 */
internal fun DrawScope.drawSoundSpectrum(
    phase: Float,
    pulse: Float,
    alphaMult: Float
) {
    val w = size.width
    val h = size.height
    val minDim = minOf(w, h)
    val twoPi = 2f * PI.toFloat()

    // 360-degree radial frequency ring centered behind the vinyl platter
    val platterCenter = Offset(w * 0.5f, h * 0.36f)
    val innerR = minDim * 0.24f
    val maxBarLen = minDim * 0.19f
    val radialBars = 40
    val barPalette = listOf(VioletPrimary, CyanAccent, ElectricBlue, RoseFavourite, EmeraldSuccess)

    for (i in 0 until radialBars) {
        val frac = i.toFloat() / radialBars.toFloat()
        val angle = frac * twoPi - PI.toFloat() / 2f
        val energy = (
            0.35f +
                0.35f * sin(phase * twoPi * 3f + frac * twoPi * 3f) +
                0.30f * cos(phase * twoPi * 5f - frac * twoPi * 5f)
            ).coerceIn(0.14f, 1f) * (0.72f + 0.28f * pulse)

        val len = maxBarLen * energy
        val sx = platterCenter.x + cos(angle) * innerR
        val sy = platterCenter.y + sin(angle) * innerR
        val ex = platterCenter.x + cos(angle) * (innerR + len)
        val ey = platterCenter.y + sin(angle) * (innerR + len)
        val color = barPalette[i % barPalette.size]

        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    color.copy(alpha = 0.52f * alphaMult),
                    Color.White.copy(alpha = 0.42f * alphaMult)
                ),
                start = Offset(sx, sy),
                end = Offset(ex, ey)
            ),
            start = Offset(sx, sy),
            end = Offset(ex, ey),
            strokeWidth = (minDim * 0.011f).coerceIn(3.5f, 6.5f),
            cap = StrokeCap.Round
        )
    }

    // Mirrored glowing horizon equalizer bars across the lower third
    val barCount = 24
    val slotW = w / (barCount + 2f)
    val barW = (slotW * 0.54f).coerceIn(4f, 14f)
    val baselineY = h * 0.82f
    val maxEqH = h * 0.13f

    for (i in 0 until barCount) {
        val norm = i.toFloat() / (barCount - 1).toFloat()
        val centerWeight = 1f - abs(norm - 0.5f) * 1.15f
        val wave = (
            0.38f +
                0.36f * sin(phase * twoPi * 4f + i * 0.65f) +
                0.26f * cos(phase * twoPi * 2f - i * 1.1f)
            ).coerceIn(0.15f, 1f)
        val barH = (maxEqH * wave * centerWeight.coerceAtLeast(0.32f)) * (0.78f + 0.22f * pulse)
        val left = slotW * (i + 1.2f)
        val barColor = barPalette[i % barPalette.size]

        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    CyanAccent.copy(alpha = 0.46f * alphaMult),
                    barColor.copy(alpha = 0.24f * alphaMult)
                ),
                startY = baselineY - barH,
                endY = baselineY
            ),
            topLeft = Offset(left, baselineY - barH),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
        // Subtle mirrored reflection below baseline
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    barColor.copy(alpha = 0.18f * alphaMult),
                    Color.Transparent
                ),
                startY = baselineY + 3f,
                endY = baselineY + barH * 0.48f
            ),
            topLeft = Offset(left, baselineY + 3f),
            size = Size(barW, barH * 0.48f),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
    }
}

/**
 * 5. SAKURA DRIFT: Curved luminous blossom petals fluttering diagonally across a twilight breeze.
 */
internal fun DrawScope.drawSakuraDrift(
    petals: List<PetalSpec>,
    phase: Float,
    pulse: Float,
    alphaMult: Float
) {
    val w = size.width
    val h = size.height
    val minDim = minOf(w, h)
    val twoPi = 2f * PI.toFloat()

    petals.forEach { p ->
        val progressY = (p.yOffset + phase * p.fallSpeed) % 1f
        val progressX = (p.xOffset + phase * p.driftSpeed) % 1f
        val sway = sin(progressY * twoPi * 2f + p.phase) * (w * 0.06f)

        val cx = ((progressX * (w + 120f)) - 60f + sway)
        val cy = (progressY * (h + 120f)) - 60f

        val edgeFade = when {
            progressY < 0.10f -> progressY / 0.10f
            progressY > 0.88f -> ((1f - progressY) / 0.12f).coerceAtLeast(0f)
            else -> 1f
        }
        val a = (edgeFade * p.depthAlpha * alphaMult).coerceIn(0f, 1f)
        if (a <= 0.01f) return@forEach

        val petalSize = minDim * p.sizeFraction * (0.95f + 0.10f * pulse)
        val rotDeg = (phase * 360f * p.spinSpeed) + p.phase * 57f
        // Simulated 3D flutter tilt via horizontal scale oscillation
        val flutterScaleX = 0.42f + 0.58f * abs(cos(phase * twoPi * 2f + p.phase))

        withTransform({
            translate(left = cx, top = cy)
            rotate(degrees = rotDeg, pivot = Offset.Zero)
            scale(scaleX = flutterScaleX, scaleY = 1f, pivot = Offset.Zero)
        }) {
            val petalPath = Path().apply {
                moveTo(0f, -petalSize)
                cubicTo(
                    petalSize * 0.92f, -petalSize * 0.55f,
                    petalSize * 0.82f, petalSize * 0.65f,
                    0f, petalSize
                )
                cubicTo(
                    -petalSize * 0.82f, petalSize * 0.65f,
                    -petalSize * 0.92f, -petalSize * 0.55f,
                    0f, -petalSize
                )
                close()
            }
            drawPath(
                path = petalPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.58f * a),
                        p.color.copy(alpha = 0.52f * a),
                        p.color.copy(alpha = 0.24f * a)
                    ),
                    startY = -petalSize,
                    endY = petalSize
                )
            )
            // Delicate central vein highlight
            drawLine(
                color = Color.White.copy(alpha = 0.35f * a),
                start = Offset(0f, -petalSize * 0.65f),
                end = Offset(0f, petalSize * 0.72f),
                strokeWidth = 1.2f
            )
        }
    }
}

/**
 * 6. LASER GRID: Synthwave perspective floor grid scrolling forward with glowing horizon sun & beams.
 */
internal fun DrawScope.drawLaserGrid(
    phase: Float,
    pulse: Float,
    alphaMult: Float
) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.60f
    val vanishX = w * 0.5f

    // Glowing retro-wave striped sun resting behind the horizon
    val sunRadius = minOf(w, h) * (0.20f + 0.015f * pulse)
    val sunCenter = Offset(vanishX, horizonY - sunRadius * 0.25f)
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(
                AmberWarning.copy(alpha = 0.32f * alphaMult),
                RoseFavourite.copy(alpha = 0.26f * alphaMult),
                VioletPrimary.copy(alpha = 0.14f * alphaMult)
            ),
            startY = sunCenter.y - sunRadius,
            endY = horizonY
        ),
        radius = sunRadius,
        center = sunCenter
    )

    // Sweeping diagonal neon laser beams in the upper atmosphere
    val beamColors = listOf(CyanAccent, RoseFavourite, VioletPrimary)
    for (b in 0 until 3) {
        val sweep = sin(phase * 2f * PI.toFloat() + b * 2.1f)
        val topX = w * (0.20f + b * 0.30f + sweep * 0.16f)
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(
                    beamColors[b].copy(alpha = 0.26f * alphaMult),
                    beamColors[b].copy(alpha = 0.08f * alphaMult),
                    Color.Transparent
                ),
                startY = 0f,
                endY = horizonY
            ),
            start = Offset(topX, 0f),
            end = Offset(vanishX + sweep * w * 0.28f, horizonY),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round
        )
    }

    // Glowing horizon separator line
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                CyanAccent.copy(alpha = 0.62f * alphaMult),
                RoseFavourite.copy(alpha = 0.62f * alphaMult),
                Color.Transparent
            )
        ),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 2.6f
    )

    // Perspective vertical grid rails fanning out from the vanishing point
    val floorHeight = h - horizonY
    val verticalLines = 10
    for (i in -verticalLines / 2..verticalLines / 2) {
        val spread = i.toFloat() / (verticalLines / 2f)
        val bottomX = vanishX + spread * w * 1.45f
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(
                    CyanAccent.copy(alpha = 0.14f * alphaMult),
                    VioletPrimary.copy(alpha = 0.36f * alphaMult)
                ),
                startY = horizonY,
                endY = h
            ),
            start = Offset(vanishX + spread * w * 0.12f, horizonY),
            end = Offset(bottomX, h),
            strokeWidth = 1.8f
        )
    }

    // Scrolling horizontal perspective lines accelerating quadratically toward the bottom edge
    val horizontalLines = 8
    for (i in 0 until horizontalLines) {
        val raw = (i.toFloat() / horizontalLines.toFloat() + phase * 2f) % 1f
        val depth = raw * raw // Perspective foreshortening
        val y = horizonY + depth * floorHeight
        val lineAlpha = (0.12f + 0.34f * depth) * alphaMult
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    CyanAccent.copy(alpha = lineAlpha),
                    RoseFavourite.copy(alpha = lineAlpha * 0.9f),
                    Color.Transparent
                )
            ),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.4f + depth * 1.8f
        )
    }
}
