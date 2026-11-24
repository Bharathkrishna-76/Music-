package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowWidthSize {
    COMPACT_SMALL, // < 360dp (e.g. 320dp small phones)
    COMPACT,       // 360dp..599dp (standard & large phones: 360dp, 393dp, 432dp)
    MEDIUM,        // 600dp..839dp (small tablets, foldables, large landscape phones)
    EXPANDED       // >= 840dp (tablets & desktop/ChromeOS)
}

enum class WindowHeightSize {
    COMPACT,       // < 480dp (landscape phones, split-screen multi-window)
    MEDIUM,        // 480dp..899dp (standard portrait phones)
    EXPANDED       // >= 900dp (tall phones & tablets)
}

@Immutable
data class ResponsiveWindowInfo(
    val widthDp: Int,
    val heightDp: Int,
    val fontScale: Float,
    val widthSize: WindowWidthSize,
    val heightSize: WindowHeightSize,
    val isLandscape: Boolean,
    val isSmallWidth: Boolean,
    val isShortHeight: Boolean,
    val isLargeFontScale: Boolean,
    val useNavigationRail: Boolean,
    val horizontalPaddingDp: Int,
    val mediaCardWidthDp: Int,
    val vinylPlatterSizeDp: Int,
    val trophyGridColumns: Int,
    val genreGridMinCellDp: Int,
    val maxContentWidthDp: Int
) {
    val horizontalPadding: Dp get() = horizontalPaddingDp.dp
    val mediaCardWidth: Dp get() = mediaCardWidthDp.dp
    val vinylPlatterSize: Dp get() = vinylPlatterSizeDp.dp
    val genreGridMinCell: Dp get() = genreGridMinCellDp.dp
    val maxContentWidth: Dp get() = maxContentWidthDp.dp
    val isExpandedWidth: Boolean get() = widthSize == WindowWidthSize.EXPANDED
    val isMediumOrExpandedWidth: Boolean get() =
        widthSize == WindowWidthSize.MEDIUM || widthSize == WindowWidthSize.EXPANDED
}

/**
 * Pure calculator for responsive layout metrics across device widths (320dp, 360dp, 393dp, 432dp, tablets),
 * heights (portrait, landscape, compact split-screen), and system font scales (1.0f..1.5f+).
 */
fun calculateResponsiveWindowInfo(
    widthDp: Int,
    heightDp: Int,
    fontScale: Float = 1.0f
): ResponsiveWindowInfo {
    val safeWidth = widthDp.coerceAtLeast(240)
    val safeHeight = heightDp.coerceAtLeast(240)
    val safeFontScale = fontScale.coerceIn(0.8f, 2.0f)

    val widthSize = when {
        safeWidth < 360 -> WindowWidthSize.COMPACT_SMALL
        safeWidth < 600 -> WindowWidthSize.COMPACT
        safeWidth < 840 -> WindowWidthSize.MEDIUM
        else -> WindowWidthSize.EXPANDED
    }

    val heightSize = when {
        safeHeight < 480 -> WindowHeightSize.COMPACT
        safeHeight < 900 -> WindowHeightSize.MEDIUM
        else -> WindowHeightSize.EXPANDED
    }

    val isLandscape = safeWidth > safeHeight
    val isSmallWidth = safeWidth < 360
    val isShortHeight = safeHeight < 560
    val isLargeFontScale = safeFontScale >= 1.25f

    // Use navigation rail on tablets (width >= 600dp) or landscape devices with sufficient width
    val useNavigationRail = safeWidth >= 600

    val horizontalPaddingDp = when {
        safeWidth < 340 -> 12
        safeWidth < 360 -> 14
        safeWidth < 600 -> 20
        safeWidth < 840 -> 24
        else -> 32
    }

    val mediaCardWidthDp = when {
        safeWidth < 360 -> 140
        safeWidth < 600 -> 160
        else -> 176
    }

    // Dynamic vinyl platter sizing so FullScreenPlayerSheet never clips in landscape or small phones
    val maxPlatterByWidth = (safeWidth * 0.65f).toInt()
    val maxPlatterByHeight = if (safeHeight < 500) {
        (safeHeight * 0.34f).toInt()
    } else if (safeHeight < 680) {
        (safeHeight * 0.36f).toInt()
    } else {
        260
    }
    val vinylPlatterSizeDp = minOf(260, maxPlatterByWidth, maxPlatterByHeight).coerceAtLeast(124)

    val trophyGridColumns = when {
        safeWidth < 340 || (safeWidth < 400 && isLargeFontScale) -> 1
        safeWidth >= 680 -> 3
        else -> 2
    }

    val genreGridMinCellDp = when {
        safeWidth < 360 -> 132
        safeWidth < 600 -> 150
        else -> 180
    }

    val maxContentWidthDp = when {
        safeWidth >= 1024 -> 960
        safeWidth >= 840 -> 860
        safeWidth >= 600 -> 760
        else -> safeWidth
    }

    return ResponsiveWindowInfo(
        widthDp = safeWidth,
        heightDp = safeHeight,
        fontScale = safeFontScale,
        widthSize = widthSize,
        heightSize = heightSize,
        isLandscape = isLandscape,
        isSmallWidth = isSmallWidth,
        isShortHeight = isShortHeight,
        isLargeFontScale = isLargeFontScale,
        useNavigationRail = useNavigationRail,
        horizontalPaddingDp = horizontalPaddingDp,
        mediaCardWidthDp = mediaCardWidthDp,
        vinylPlatterSizeDp = vinylPlatterSizeDp,
        trophyGridColumns = trophyGridColumns,
        genreGridMinCellDp = genreGridMinCellDp,
        maxContentWidthDp = maxContentWidthDp
    )
}

val LocalResponsiveWindowInfo = staticCompositionLocalOf {
    calculateResponsiveWindowInfo(widthDp = 393, heightDp = 851, fontScale = 1.0f)
}

@Composable
fun rememberCurrentResponsiveWindowInfo(
    maxWidthDp: Int? = null,
    maxHeightDp: Int? = null
): ResponsiveWindowInfo {
    val configuration = LocalConfiguration.current
    val w = maxWidthDp ?: configuration.screenWidthDp
    val h = maxHeightDp ?: configuration.screenHeightDp
    val fontScale = configuration.fontScale
    return calculateResponsiveWindowInfo(widthDp = w, heightDp = h, fontScale = fontScale)
}
