package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class StreakFlamePalette(
    val tierTitle: String,
    val outerColor: Color,
    val midColor: Color,
    val coreColor: Color,
    val sparkColor: Color
)

internal fun streakFlamePaletteFor(streakDays: Int, isActiveToday: Boolean): StreakFlamePalette = when {
    streakDays >= 30 -> StreakFlamePalette(
        tierTitle = "Blue Plasma",
        outerColor = ElectricBlue,
        midColor = CyanAccent,
        coreColor = Color(0xFFE0F7FF),
        sparkColor = CyanAccent
    )
    streakDays >= 7 -> StreakFlamePalette(
        tierTitle = "Supernova",
        outerColor = VioletPrimary,
        midColor = Color(0xFFFF5E7E),
        coreColor = Color(0xFFFFE082),
        sparkColor = Color(0xFFFFB830)
    )
    streakDays >= 3 -> StreakFlamePalette(
        tierTitle = "Blazing",
        outerColor = Color(0xFFE63946),
        midColor = Color(0xFFFF6B2B),
        coreColor = Color(0xFFFFE57F),
        sparkColor = Color(0xFFFFB830)
    )
    streakDays > 0 && isActiveToday -> StreakFlamePalette(
        tierTitle = "Lit Flame",
        outerColor = Color(0xFFFF5722),
        midColor = Color(0xFFFF8F00),
        coreColor = Color(0xFFFFF176),
        sparkColor = Color(0xFFFFB830)
    )
    streakDays > 0 -> StreakFlamePalette(
        tierTitle = "Warm Ember",
        outerColor = AmberWarning,
        midColor = Color(0xFFFFB74D),
        coreColor = Color(0xFFFFF59D),
        sparkColor = AmberWarning
    )
    else -> StreakFlamePalette(
        tierTitle = "Ready to Ignite",
        outerColor = Color(0xFF64748B),
        midColor = Color(0xFF94A3B8),
        coreColor = Color(0xFFCBD5E1),
        sparkColor = Color(0xFF94A3B8)
    )
}

private data class EmberParticleSpec(
    val startXOffset: Float,
    val phaseOffset: Float,
    val speed: Float,
    val swayAmp: Float,
    val radiusFrac: Float
)

private data class ConfettiSpec(
    val angleRad: Float,
    val speed: Float,
    val spinSpeed: Float,
    val width: Float,
    val height: Float,
    val color: Color,
    val isStar: Boolean
)

/**
 * Procedural living multi-layer Bezier flame with rising embers, heat-wave halo, and evolving
 * streak tiers (Lit Flame -> Blazing -> Supernova -> Legendary Blue Plasma).
 */
@Composable
fun LivingStreakFlame(
    streakDays: Int,
    isActiveToday: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val isLit = streakDays > 0
    val palette = remember(streakDays, isActiveToday) {
        streakFlamePaletteFor(streakDays, isActiveToday)
    }

    val embers = remember {
        List(7) { i ->
            EmberParticleSpec(
                startXOffset = ((i - 3) * 0.11f),
                phaseOffset = (i * 0.173f) % 1f,
                speed = 0.85f + (i % 3) * 0.22f,
                swayAmp = 0.08f + (i % 4) * 0.03f,
                radiusFrac = 0.032f + (i % 3) * 0.012f
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "living_streak_flame")
    val flowPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (streakDays >= 7) 2100 else 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flame_flow"
    )
    val flicker by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_flicker"
    )

    val phase = if (isLit && !reduceMotion) flowPhase else 0.2f
    val pulse = if (isLit && !reduceMotion) flicker else 0.5f
    val twoPi = 2f * PI.toFloat()

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = if (isLit) {
                    "$streakDays day ${palette.tierTitle} streak"
                } else {
                    "Start listening streak"
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val baseY = h * 0.86f
            val minDim = minOf(w, h)

            if (!isLit) {
                // Dormant metallic ember ring inviting first play
                drawCircle(
                    color = neu.elevated.copy(alpha = 0.85f),
                    radius = minDim * 0.42f,
                    center = Offset(cx, h * 0.5f)
                )
                drawCircle(
                    color = palette.outerColor.copy(alpha = 0.35f),
                    radius = minDim * 0.42f,
                    center = Offset(cx, h * 0.5f),
                    style = Stroke(width = minDim * 0.05f)
                )
                val dormantPath = buildFlamePath(
                    cx = cx,
                    baseY = h * 0.74f,
                    width = minDim * 0.34f,
                    height = minDim * 0.48f,
                    tipSway = 0f
                )
                drawPath(
                    path = dormantPath,
                    color = palette.midColor.copy(alpha = 0.55f)
                )
                return@Canvas
            }

            // 1. Expanding subtle heat-wave ring
            val ringProgress = (phase * 1.5f) % 1f
            val ringAlpha = (1f - ringProgress).coerceIn(0f, 1f) * 0.36f
            drawCircle(
                color = palette.outerColor.copy(alpha = ringAlpha),
                radius = minDim * (0.28f + ringProgress * 0.24f),
                center = Offset(cx, h * 0.56f),
                style = Stroke(width = (minDim * 0.035f).coerceAtLeast(1.2f))
            )

            // 2. Radiant ambient aura behind flame
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.midColor.copy(alpha = 0.42f + 0.16f * pulse),
                        palette.outerColor.copy(alpha = 0.22f + 0.08f * pulse),
                        Color.Transparent
                    ),
                    center = Offset(cx, h * 0.58f),
                    radius = minDim * (0.50f + 0.06f * pulse)
                ),
                radius = minDim * (0.50f + 0.06f * pulse),
                center = Offset(cx, h * 0.58f)
            )

            // 3. Outer dancing flame mantle
            val outerSway = sin(phase * twoPi * 2f) * (minDim * 0.085f)
            val outerHeight = minDim * (0.68f + 0.07f * pulse)
            val outerWidth = minDim * (0.52f + 0.03f * (1f - pulse))
            val outerPath = buildFlamePath(
                cx = cx,
                baseY = baseY,
                width = outerWidth,
                height = outerHeight,
                tipSway = outerSway
            )
            drawPath(
                path = outerPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.midColor,
                        palette.outerColor
                    ),
                    startY = baseY - outerHeight,
                    endY = baseY
                )
            )

            // 4. Secondary side flicker tongue (gives lively organic fire silhouette)
            val sideSway = cos(phase * twoPi * 3f + 0.8f) * (minDim * 0.06f)
            val sideHeight = minDim * (0.48f + 0.06f * (1f - pulse))
            val sidePath = buildFlamePath(
                cx = cx + minDim * 0.07f,
                baseY = baseY - minDim * 0.03f,
                width = minDim * 0.34f,
                height = sideHeight,
                tipSway = sideSway + minDim * 0.04f
            )
            drawPath(
                path = sidePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.coreColor.copy(alpha = 0.92f),
                        palette.midColor.copy(alpha = 0.85f)
                    ),
                    startY = baseY - sideHeight,
                    endY = baseY
                )
            )

            // 5. Incandescent white-hot inner core
            val coreSway = -outerSway * 0.45f
            val coreHeight = minDim * (0.36f + 0.05f * pulse)
            val corePath = buildFlamePath(
                cx = cx,
                baseY = baseY - minDim * 0.05f,
                width = minDim * 0.25f,
                height = coreHeight,
                tipSway = coreSway
            )
            drawPath(
                path = corePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        palette.coreColor
                    ),
                    startY = baseY - coreHeight,
                    endY = baseY
                )
            )

            // 6. Rising glowing ember sparks floating off the tip
            if (!reduceMotion) {
                embers.forEach { e ->
                    val prog = (e.phaseOffset + phase * e.speed) % 1f
                    val ex = cx + (e.startXOffset * minDim) +
                        sin(prog * twoPi * 1.5f + e.phaseOffset * 6f) * (minDim * e.swayAmp)
                    val ey = h * 0.56f - prog * (h * 0.52f)
                    val emberAlpha = when {
                        prog < 0.18f -> prog / 0.18f
                        else -> (1f - prog).coerceAtLeast(0f)
                    } * 0.92f
                    val r = (minDim * e.radiusFrac * (1f - prog * 0.45f)).coerceAtLeast(1.2f)
                    if (emberAlpha > 0.02f) {
                        drawCircle(
                            color = palette.sparkColor.copy(alpha = emberAlpha),
                            radius = r * 1.9f,
                            center = Offset(ex, ey)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = emberAlpha * 0.9f),
                            radius = r * 0.85f,
                            center = Offset(ex, ey)
                        )
                    }
                }
            }
        }
    }
}

private fun buildFlamePath(
    cx: Float,
    baseY: Float,
    width: Float,
    height: Float,
    tipSway: Float
): Path {
    val halfW = width * 0.5f
    val tipX = cx + tipSway
    val tipY = baseY - height
    return Path().apply {
        moveTo(cx, baseY)
        cubicTo(
            cx - halfW * 1.08f, baseY - height * 0.04f,
            cx - halfW * 1.02f, baseY - height * 0.58f,
            tipX, tipY
        )
        cubicTo(
            cx + halfW * 1.02f, baseY - height * 0.58f,
            cx + halfW * 1.08f, baseY - height * 0.04f,
            cx, baseY
        )
        close()
    }
}

/**
 * Animated glowing Streak Ring with a blazing comet orb riding the tip of the progress arc.
 */
@Composable
fun AnimatedStreakHeroRing(
    progress: Float,
    streakDays: Int,
    isActiveToday: Boolean,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val palette = remember(streakDays, isActiveToday) {
        streakFlamePaletteFor(streakDays, isActiveToday)
    }

    val infinite = rememberInfiniteTransition(label = "streak_hero_ring")
    val shimmerDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_shimmer"
    )
    val cometPulse by infinite.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "comet_pulse"
    )

    val effectiveSweep = 360f * progress.coerceIn(if (streakDays > 0) 0.10f else 0f, 1f)

    Canvas(modifier = modifier) {
        val strokeWidth = 11.dp.toPx()
        val inset = strokeWidth / 2f + 4.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = arcSize.minDimension / 2f

        // Soft glowing outer halo
        if (streakDays > 0) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.outerColor.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.54f
                ),
                radius = size.minDimension * 0.54f,
                center = center
            )
        }

        // Base track
        drawArc(
            color = neu.elevated,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Animated shimmer sweep gradient progress arc
        if (effectiveSweep > 0f) {
            rotate(degrees = if (reduceMotion) 0f else shimmerDeg * 0.25f, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            palette.outerColor,
                            palette.midColor,
                            palette.coreColor,
                            VioletPrimary,
                            palette.outerColor
                        ),
                        center = center
                    ),
                    startAngle = -90f - (if (reduceMotion) 0f else shimmerDeg * 0.25f),
                    sweepAngle = effectiveSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // Blazing comet head at the leading edge of the arc
            val tipAngleRad = (-90f + effectiveSweep) * (PI.toFloat() / 180f)
            val tipX = center.x + cos(tipAngleRad) * radius
            val tipY = center.y + sin(tipAngleRad) * radius
            val tipOffset = Offset(tipX, tipY)
            val pulseScale = if (reduceMotion) 1f else cometPulse

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.coreColor.copy(alpha = 0.85f),
                        palette.outerColor.copy(alpha = 0.40f),
                        Color.Transparent
                    ),
                    center = tipOffset,
                    radius = strokeWidth * 1.45f * pulseScale
                ),
                radius = strokeWidth * 1.45f * pulseScale,
                center = tipOffset
            )
            drawCircle(
                color = Color.White,
                radius = strokeWidth * 0.36f * pulseScale,
                center = tipOffset
            )
        }
    }
}

/**
 * Subtle warm floating ember spark shimmer rendered inside the Home Daily Streak Banner Card.
 */
@Composable
fun StreakCardEmberShimmer(
    streakDays: Int,
    isActiveToday: Boolean,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    if (streakDays <= 0) return
    val palette = remember(streakDays, isActiveToday) {
        streakFlamePaletteFor(streakDays, isActiveToday)
    }
    val infinite = rememberInfiniteTransition(label = "card_ember_shimmer")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "card_shimmer_phase"
    )
    val effectivePhase = if (reduceMotion) 0.3f else phase

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val twoPi = 2f * PI.toFloat()

        // Diagonal subtle light sheen sweeping across card
        val sweepX = w * (-0.3f + effectivePhase * 1.6f)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.coreColor.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                start = Offset(sweepX - w * 0.25f, 0f),
                end = Offset(sweepX + w * 0.25f, h)
            )
        )

        // 8 tiny warm floating embers along the right/top edge
        for (i in 0 until 8) {
            val p = (effectivePhase * (0.7f + (i % 3) * 0.2f) + i * 0.14f) % 1f
            val x = w * (0.12f + ((i * 0.13f) % 0.82f)) + sin(p * twoPi + i) * 10f
            val y = h * (0.95f - p * 0.90f)
            val a = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.42f
            drawCircle(
                color = palette.sparkColor.copy(alpha = a),
                radius = 2.4f + (i % 3) * 1.1f,
                center = Offset(x, y)
            )
        }
    }
}

/**
 * Celebratory sunburst rays + burst confetti/sparks rendered behind the AchievementCelebrationDialog.
 * Incrementing [burstTrigger] replays the radial confetti firework burst on tap!
 */
@Composable
fun StreakCelebrationFireworksCanvas(
    accentColor: Color,
    burstTrigger: Int,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(burstTrigger) {
        if (reduceMotion) {
            burstProgress.snapTo(0.45f)
        } else {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1550, easing = FastOutSlowInEasing)
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "celebration_rays")
    val rayAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sunburst_rotation"
    )

    val confetti = remember(accentColor) {
        val colors = listOf(
            accentColor,
            Color(0xFFFFB830),
            Color(0xFFFF6B2B),
            VioletPrimary,
            CyanAccent,
            RoseFavourite,
            EmeraldSuccess
        )
        List(28) { i ->
            ConfettiSpec(
                angleRad = (i.toFloat() / 28f) * 2f * PI.toFloat() + (i % 3) * 0.11f,
                speed = 0.55f + (i % 5) * 0.16f,
                spinSpeed = if (i % 2 == 0) 240f else -240f,
                width = 6f + (i % 3) * 3f,
                height = 10f + (i % 4) * 3f,
                color = colors[i % colors.size],
                isStar = i % 3 == 0
            )
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val origin = Offset(w * 0.5f, h * 0.24f)
        val maxR = maxOf(w, h) * 0.65f

        // 1. Rotating golden sunburst rays behind the emblem
        val rayCount = 12
        val baseRot = if (reduceMotion) 15f else rayAngle
        for (i in 0 until rayCount) {
            val angleDeg = baseRot + i * (360f / rayCount)
            rotate(degrees = angleDeg, pivot = origin) {
                val rayPath = Path().apply {
                    moveTo(origin.x, origin.y)
                    lineTo(origin.x - 16f, origin.y - maxR * 0.62f)
                    lineTo(origin.x + 16f, origin.y - maxR * 0.62f)
                    close()
                }
                drawPath(
                    path = rayPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = 0.11f)
                        ),
                        startY = origin.y - maxR * 0.62f,
                        endY = origin.y
                    )
                )
            }
        }

        // 2. Radial firework confetti & spark burst
        val t = burstProgress.value
        val fade = when {
            t < 0.12f -> t / 0.12f
            t > 0.72f -> ((1f - t) / 0.28f).coerceAtLeast(0f)
            else -> 1f
        }
        if (fade > 0.01f) {
            confetti.forEach { c ->
                val dist = maxR * 0.62f * c.speed * t
                val gravityDrop = t * t * h * 0.16f
                val px = origin.x + cos(c.angleRad) * dist
                val py = origin.y + sin(c.angleRad) * dist + gravityDrop
                if (c.isStar) {
                    drawCircle(
                        color = c.color.copy(alpha = 0.88f * fade),
                        radius = (c.width * 0.55f),
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.75f * fade),
                        radius = (c.width * 0.24f),
                        center = Offset(px, py)
                    )
                } else {
                    rotate(degrees = c.spinSpeed * t, pivot = Offset(px, py)) {
                        drawRect(
                            color = c.color.copy(alpha = 0.84f * fade),
                            topLeft = Offset(px - c.width / 2f, py - c.height / 2f),
                            size = Size(c.width, c.height)
                        )
                    }
                }
            }
        }
    }
}
