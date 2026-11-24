package com.example.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.LocalReduceMotion

/**
 * Draws authentic soft-UI dual neumorphic shadows (top-left light specular shadow and
 * bottom-right depth shadow) that adapt seamlessly between Obsidian Dark and Dawn Light modes.
 */
fun Modifier.neumorphicRaised(
    cornerRadius: Dp = 20.dp,
    shadowBlur: Dp = 10.dp,
    offset: Dp = 4.dp,
    surfaceColor: Color? = null,
    isPressed: Boolean = false
): Modifier = composed {
    val neu = LocalNeumorphicColors.current
    val fill = surfaceColor ?: neu.surface
    val animatedOffset by animateDpAsState(
        targetValue = if (isPressed) 1.dp else offset,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "neu_offset"
    )
    val animatedBlur by animateDpAsState(
        targetValue = if (isPressed) 3.dp else shadowBlur,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "neu_blur"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val lightPaint = remember { Paint() }
    val darkPaint = remember { Paint() }

    this
        .drawBehind {
            if (size.width <= 0f || size.height <= 0f) return@drawBehind
            val blurPx = animatedBlur.toPx().coerceIn(1f, 32f)
            val offsetPx = animatedOffset.toPx()
            val radiusPx = cornerRadius.toPx()

            drawIntoCanvas { canvas ->
                lightPaint.asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = neu.lightShadow.copy(alpha = if (neu.isDark) 0.55f else 0.92f).toArgb()
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                darkPaint.asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = neu.darkShadow.copy(alpha = if (neu.isDark) 0.78f else 0.62f).toArgb()
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }

                // Top-left light glow
                canvas.drawRoundRect(
                    left = -offsetPx,
                    top = -offsetPx,
                    right = size.width - offsetPx * 0.6f,
                    bottom = size.height - offsetPx * 0.6f,
                    radiusX = radiusPx,
                    radiusY = radiusPx,
                    paint = if (isPressed) darkPaint else lightPaint
                )

                // Bottom-right depth shadow
                canvas.drawRoundRect(
                    left = offsetPx * 0.6f,
                    top = offsetPx * 0.6f,
                    right = size.width + offsetPx,
                    bottom = size.height + offsetPx,
                    radiusX = radiusPx,
                    radiusY = radiusPx,
                    paint = if (isPressed) lightPaint else darkPaint
                )
            }
        }
        .clip(shape)
        .background(fill)
        .border(
            width = 0.85.dp,
            brush = Brush.linearGradient(
                colors = if (isPressed) {
                    listOf(
                        neu.darkShadow.copy(alpha = 0.45f),
                        neu.lightShadow.copy(alpha = 0.5f)
                    )
                } else {
                    listOf(
                        neu.borderHighlight,
                        neu.darkShadow.copy(alpha = 0.25f)
                    )
                }
            ),
            shape = shape
        )
}

/**
 * Recessed / concave neumorphic well for inputs, segmented trays, and active indicators.
 */
fun Modifier.neumorphicInset(
    cornerRadius: Dp = 16.dp,
    surfaceColor: Color? = null
): Modifier = composed {
    val neu = LocalNeumorphicColors.current
    val fill = surfaceColor ?: if (neu.isDark) Color(0xFF10121C) else Color(0xFFDCE2EE)
    val shape = RoundedCornerShape(cornerRadius)
    this
        .clip(shape)
        .background(fill)
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    neu.darkShadow.copy(alpha = if (neu.isDark) 0.65f else 0.55f),
                    neu.lightShadow.copy(alpha = if (neu.isDark) 0.35f else 0.9f)
                )
            ),
            shape = shape
        )
}

/**
 * Tactile Neumorphic Card with animated press-down spring & soft dual-shadow depth.
 */
@Composable
fun NeumorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    surfaceColor: Color? = null,
    accentBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null && !reduceMotion) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "neu_card_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true, color = neu.accent.copy(alpha = 0.25f)),
            onClick = onClick
        )
    } else {
        Modifier
    }

    val borderMod = if (accentBorder != null) {
        Modifier.border(1.2.dp, accentBorder, shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .scale(scale)
            .neumorphicRaised(
                cornerRadius = cornerRadius,
                shadowBlur = 9.dp,
                offset = 3.5.dp,
                surfaceColor = surfaceColor ?: neu.surface,
                isPressed = isPressed && onClick != null
            )
            .then(borderMod)
            .then(clickableMod),
        content = content
    )
}

/**
 * Tactile Neumorphic Primary / Secondary Action Button with smooth spring press-to-inset transition.
 */
@Composable
fun NeumorphicButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isAccent: Boolean = true,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "neu_btn_scale"
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> neu.surface.copy(alpha = 0.5f)
            isAccent -> MaterialTheme.colorScheme.primary
            else -> neu.surface
        },
        animationSpec = spring(),
        label = "neu_btn_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> neu.textMuted
            isAccent -> MaterialTheme.colorScheme.onPrimary
            else -> neu.textPrimary
        },
        animationSpec = spring(),
        label = "neu_btn_fg"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 48.dp)
            .neumorphicRaised(
                cornerRadius = cornerRadius,
                shadowBlur = if (isAccent) 12.dp else 8.dp,
                offset = 3.5.dp,
                surfaceColor = containerColor,
                isPressed = isPressed && enabled
            )
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

/**
 * Circular Neumorphic Icon Button with bouncy press animation and inset transition.
 */
@Composable
fun NeumorphicIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    isAccent: Boolean = false,
    isActive: Boolean = false,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) 0.9f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "neu_icon_scale"
    )

    val fillColor by animateColorAsState(
        targetValue = when {
            isAccent -> MaterialTheme.colorScheme.primary
            isActive -> MaterialTheme.colorScheme.primary.copy(alpha = if (neu.isDark) 0.24f else 0.16f)
            else -> neu.surface
        },
        animationSpec = spring(),
        label = "neu_icon_bg"
    )

    val contentTint by animateColorAsState(
        targetValue = when {
            isAccent -> MaterialTheme.colorScheme.onPrimary
            isActive -> MaterialTheme.colorScheme.primary
            else -> neu.textPrimary
        },
        animationSpec = spring(),
        label = "neu_icon_fg"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = size, minHeight = size)
            .neumorphicRaised(
                cornerRadius = size / 2,
                shadowBlur = 8.dp,
                offset = 3.dp,
                surfaceColor = fillColor,
                isPressed = isPressed || isActive
            )
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = neu.accent.copy(alpha = 0.28f)),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentTint) {
            content()
        }
    }
}

/**
 * Neumorphic Pill Chip with animated selected/unselected extrusion vs inset state.
 */
@Composable
fun NeumorphicChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val responsive = LocalResponsiveWindowInfo.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "neu_chip_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (neu.isDark) 0.24f else 0.16f)
        } else {
            neu.surface
        },
        animationSpec = spring(),
        label = "neu_chip_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else neu.textSecondary,
        animationSpec = spring(),
        label = "neu_chip_fg"
    )
    val chipHorizontalPadding = if (responsive.isSmallWidth || responsive.isLargeFontScale) 10.dp else 14.dp

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.8.dp,
            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else neu.borderHighlight
        ),
        shadowElevation = if (selected || isPressed) 0.dp else 3.dp,
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
    ) {
        CompositionLocalProvider(LocalContentColor provides fgColor) {
            Row(
                modifier = Modifier.padding(horizontal = chipHorizontalPadding, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                if (leadingIcon != null) leadingIcon()
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = fgColor,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

