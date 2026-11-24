package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.service.PlaybackSnapshot
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.ResonanceGradients

@Composable
fun MiniPlayerBar(
    playback: PlaybackSnapshot,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenLyrics: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val song = playback.currentSong
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current

    val responsive = LocalResponsiveWindowInfo.current
    val outerHorizontalPadding = if (responsive.isSmallWidth) 8.dp else 12.dp
    val innerHorizontalPadding = if (responsive.isSmallWidth) 9.dp else 12.dp
    val itemSpacing = if (responsive.isSmallWidth) 6.dp else 8.dp
    val artworkSize = if (responsive.isSmallWidth) 40.dp else 44.dp
    val playBtnSize = if (responsive.isSmallWidth) 36.dp else 40.dp
    val secondaryBtnSize = if (responsive.isSmallWidth) 34.dp else 38.dp

    AnimatedVisibility(
        visible = song != null,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
    ) {
        if (song != null) {
            val infiniteTransition = rememberInfiniteTransition(label = "mini_vinyl")
            val rotation by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(14000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "mini_spin"
            )
            val progress = if (playback.durationMs > 0L) {
                (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (responsive.useNavigationRail) {
                                Modifier.padding(horizontal = 16.dp).width(680.dp)
                            } else {
                                Modifier.padding(horizontal = outerHorizontalPadding)
                            }
                        )
                        .padding(vertical = 6.dp)
                        .neumorphicRaised(
                            cornerRadius = 20.dp,
                            shadowBlur = 12.dp,
                            offset = 4.dp,
                            surfaceColor = neu.surface
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .background(ResonanceGradients.adaptiveMiniPlayer())
                        .clickable(onClick = onExpand)
                        .testTag("mini_player_bar")
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = innerHorizontalPadding, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(itemSpacing)
                        ) {
                            ResonanceArtwork(
                                imageUrl = song.coverImageUrl,
                                contentDescription = "${song.title} artwork",
                                isPlayingActive = playback.isPlaying,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(artworkSize)
                                    .rotate(if (playback.isPlaying && !reduceMotion) rotation else 0f)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = neu.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = song.artistName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = neu.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (playback.isPlaying) {
                                        AnimatedEqualizerBars(
                                            isPlaying = true,
                                            barColor = neu.accent,
                                            maxHeight = 11.dp,
                                            barWidth = 2.dp
                                        )
                                    }
                                }
                            }
                            if (playback.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp)
                                        .size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = neu.accent
                                )
                            } else {
                                NeumorphicIconButton(
                                    onClick = onTogglePlayPause,
                                    size = playBtnSize,
                                    isAccent = true,
                                    modifier = Modifier.testTag("mini_player_play_pause")
                                ) {
                                    AnimatedContent(
                                        targetState = playback.isPlaying,
                                        transitionSpec = {
                                            (fadeIn(tween(160)) + scaleIn(initialScale = 0.7f)) togetherWith
                                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.7f))
                                        },
                                        label = "mini_play_icon"
                                    ) { playing ->
                                        Icon(
                                            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (playing) "Pause" else "Play",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            NeumorphicIconButton(
                                onClick = onNext,
                                size = secondaryBtnSize,
                                modifier = Modifier.testTag("mini_player_next")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = "Next track",
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            if (onOpenLyrics != null) {
                                NeumorphicIconButton(
                                    onClick = onOpenLyrics,
                                    size = secondaryBtnSize,
                                    modifier = Modifier.testTag("mini_player_lyrics_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lyrics,
                                        contentDescription = "Synchronized lyrics",
                                        tint = neu.accentCyan,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)),
                            color = neu.accent,
                            trackColor = neu.accent.copy(alpha = 0.18f)
                        )
                    }
                }
            }
        }
    }
}
