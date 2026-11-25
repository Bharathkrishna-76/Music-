package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.Song
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.RoseFavourite
import java.io.File
import java.util.Locale

@Composable
fun ResonanceArtwork(
    imageUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    isPlayingActive: Boolean = false
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (isPlayingActive && !reduceMotion) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "artwork_scale"
    )
    val borderBrush = if (isPlayingActive) {
        Brush.linearGradient(listOf(neu.accent, ElectricBlue, neu.accentCyan))
    } else {
        Brush.linearGradient(listOf(neu.borderHighlight, neu.darkShadow.copy(alpha = 0.25f)))
    }

    val context = LocalContext.current
    val normalizedPrimaryUrl = remember(imageUrl) {
        val candidate = DriveLinkParser.normalizeImageUrl(imageUrl)
        if (candidate != null && candidate.startsWith("file://", ignoreCase = true)) {
            val localPath = Uri.parse(candidate).path
            if (localPath != null && File(localPath).exists()) candidate else null
        } else {
            candidate
        }
    }
    var activeModelUrl by remember(normalizedPrimaryUrl) { mutableStateOf(normalizedPrimaryUrl) }
    var fallbackAttempts by remember(normalizedPrimaryUrl) { mutableStateOf(0) }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .border(if (isPlayingActive) 1.6.dp else 0.85.dp, borderBrush, shape)
            .background(neu.surface)
    ) {
        if (activeModelUrl.isNullOrBlank()) {
            Image(
                painter = painterResource(id = R.drawable.img_cover_default),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val imageRequest = remember(activeModelUrl, context) {
                ImageRequest.Builder(context)
                    .data(activeModelUrl)
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                placeholder = painterResource(id = R.drawable.img_cover_default),
                error = painterResource(id = R.drawable.img_cover_default),
                onError = {
                    if (fallbackAttempts < 4) {
                        val fallback = DriveLinkParser.fallbackImageUrlFor(activeModelUrl)
                        if (!fallback.isNullOrBlank() && fallback != activeModelUrl) {
                            fallbackAttempts += 1
                            activeModelUrl = fallback
                        }
                    }
                },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    barWidth: Dp = 3.dp,
    maxHeight: Dp = 18.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(370, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq3"
    )
    val bar4 by transition.animateFloat(
        initialValue = 0.75f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(480, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq4"
    )

    val ratios = if (isPlaying && !reduceMotion) listOf(bar1, bar2, bar3, bar4) else listOf(0.35f, 0.55f, 0.4f, 0.3f)

    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        ratios.forEachIndexed { idx, r ->
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(maxHeight * r.coerceIn(0.2f, 1f))
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (idx % 2 == 0) barColor else ElectricBlue
                    )
            )
        }
    }
}

@Composable
fun AnimatedFavouriteButton(
    isFavourite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "favourite_button"
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (isFavourite && !reduceMotion) 1.2f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "heart_scale"
    )
    val tint by animateColorAsState(
        targetValue = if (isFavourite) RoseFavourite else neu.textSecondary,
        animationSpec = spring(),
        label = "heart_tint"
    )

    IconButton(
        onClick = onToggle,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Icon(
            imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (isFavourite) "Remove from favourites" else "Add to favourites",
            tint = tint,
            modifier = Modifier.scale(scale)
        )
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val baseColor = neu.surface
    val highlightColor = if (neu.isDark) neu.elevated else neu.lightShadow
    val brush = if (reduceMotion) {
        Brush.linearGradient(listOf(baseColor, highlightColor))
    } else {
        Brush.linearGradient(
            colors = listOf(baseColor, highlightColor, baseColor),
            start = Offset(translate - 300f, 0f),
            end = Offset(translate, 200f)
        )
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun ShimmerCatalogPlaceholder(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(180.dp), shape = RoundedCornerShape(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(3) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.8f).height(14.dp))
                }
            }
        }
        repeat(4) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShimmerBox(modifier = Modifier.size(54.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.65f).height(16.dp))
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.4f).height(12.dp))
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val neu = LocalNeumorphicColors.current
    NeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        cornerRadius = 24.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_state),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(18.dp))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = neu.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = neu.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                NeumorphicButton(
                    onClick = onAction,
                    isAccent = true,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("empty_state_action")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun MediaArtworkCard(
    title: String,
    subtitle: String,
    imageUrl: String?,
    onClick: () -> Unit,
    onPlayClick: (() -> Unit)? = null,
    isPlaying: Boolean = false,
    badgeText: String? = null,
    modifier: Modifier = Modifier,
    testTag: String = "media_artwork_card"
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    NeumorphicCard(
        modifier = modifier
            .width(responsive.mediaCardWidth)
            .testTag(testTag),
        cornerRadius = 20.dp,
        accentBorder = if (isPlaying) neu.accent.copy(alpha = 0.72f) else null,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                ResonanceArtwork(
                    imageUrl = imageUrl,
                    contentDescription = "$title artwork",
                    isPlayingActive = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (onPlayClick != null) {
                    NeumorphicIconButton(
                        onClick = onPlayClick,
                        size = 40.dp,
                        isAccent = true,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        if (isPlaying) {
                            AnimatedEqualizerBars(
                                isPlaying = true,
                                barColor = MaterialTheme.colorScheme.onPrimary,
                                maxHeight = 14.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play $title",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isPlaying) neu.accent else neu.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = neu.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SongRowItem(
    song: Song,
    isCurrentSong: Boolean,
    isPlaying: Boolean,
    isFavourite: Boolean,
    isDownloaded: Boolean,
    onPlayClick: () -> Unit,
    onFavouriteClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingRank: Int? = null
) {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val responsive = LocalResponsiveWindowInfo.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "row_spring"
    )

    val cardColor by animateColorAsState(
        targetValue = if (isCurrentSong) neu.elevated else neu.surface,
        animationSpec = spring(),
        label = "row_bg"
    )
    val rowHorizPadding = if (responsive.isSmallWidth) 9.dp else 12.dp
    val artworkSize = if (responsive.isSmallWidth) 46.dp else 52.dp
    val artworkGap = if (responsive.isSmallWidth) 9.dp else 12.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .neumorphicRaised(
                cornerRadius = 18.dp,
                shadowBlur = if (isCurrentSong) 10.dp else 7.dp,
                offset = 3.dp,
                surfaceColor = cardColor,
                isPressed = pressed
            )
            .then(
                if (isCurrentSong) {
                    Modifier.border(1.2.dp, neu.accent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = neu.accent.copy(alpha = 0.22f)),
                onClick = onPlayClick
            )
            .testTag("song_row_${song.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = rowHorizPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (trailingRank != null) {
                Text(
                    text = String.format(Locale.US, "%02d", trailingRank),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (trailingRank <= 3) neu.accent else neu.textMuted,
                    modifier = Modifier.width(if (responsive.isSmallWidth) 22.dp else 26.dp)
                )
            }
            ResonanceArtwork(
                imageUrl = song.coverImageUrl,
                contentDescription = "${song.title} cover",
                isPlayingActive = isCurrentSong && isPlaying,
                modifier = Modifier.size(artworkSize),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.width(artworkGap))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCurrentSong) neu.accent else neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isDownloaded) {
                        Icon(
                            imageVector = Icons.Filled.DownloadDone,
                            contentDescription = "Available offline",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = "${song.artistName} • ${formatDurationMs(song.durationMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isCurrentSong) {
                AnimatedEqualizerBars(
                    isPlaying = isPlaying,
                    barColor = neu.accent,
                    maxHeight = 16.dp,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            AnimatedFavouriteButton(
                isFavourite = isFavourite,
                onToggle = onFavouriteClick,
                testTag = "fav_btn_${song.id}"
            )
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("more_btn_${song.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Track options for ${song.title}",
                    tint = neu.textSecondary
                )
            }
        }
    }
}

fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
