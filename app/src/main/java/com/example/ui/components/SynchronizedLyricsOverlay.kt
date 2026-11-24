package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.lyrics.LyricsParser
import com.example.domain.model.Song
import com.example.service.PlaybackSnapshot
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.ResonanceGradients
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SynchronizedLyricsOverlay(
    song: Song,
    playback: PlaybackSnapshot,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onDismiss: () -> Unit,
    fontSizeMode: String = "MEDIUM",
    onCycleFontSize: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val neu = LocalNeumorphicColors.current

    val rawLyrics = song.lyrics.ifBlank { LyricsParser.DEMO_LRC_LYRICS }
    val isDemo = song.lyrics.isBlank()
    val lines = remember(rawLyrics) { LyricsParser.parse(rawLyrics) }
    val activeIdx = remember(lines, playback.positionMs) {
        LyricsParser.activeLineIndex(lines, playback.positionMs)
    }

    val listState = rememberLazyListState()
    var isUserScrolling by remember { mutableStateOf(false) }
    var lastUserInteractionMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(activeIdx, isUserScrolling) {
        if (!isUserScrolling && activeIdx >= 0 && activeIdx < lines.size) {
            val target = (activeIdx - 2).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    LaunchedEffect(isUserScrolling, lastUserInteractionMs) {
        if (isUserScrolling) {
            delay(5000L)
            isUserScrolling = false
        }
    }

    val activeFontSize = when (fontSizeMode.uppercase()) {
        "SMALL" -> 22.sp
        "LARGE" -> 32.sp
        else -> 26.sp
    }
    val inactiveFontSize = when (fontSizeMode.uppercase()) {
        "SMALL" -> 16.sp
        "LARGE" -> 22.sp
        else -> 18.sp
    }

    val responsive = LocalResponsiveWindowInfo.current
    val isCompactHeight = responsive.isShortHeight || responsive.isLandscape

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ResonanceGradients.adaptiveBackdrop())
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("synchronized_lyrics_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = responsive.horizontalPadding, vertical = if (isCompactHeight) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NeumorphicIconButton(
                    onClick = onDismiss,
                    size = if (isCompactHeight) 38.dp else 44.dp,
                    modifier = Modifier.testTag("lyrics_overlay_close_button")
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Collapse lyrics overlay",
                        modifier = Modifier.size(if (isCompactHeight) 24.dp else 28.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = neu.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (playback.isPlaying) {
                            AnimatedEqualizerBars(isPlaying = true, barColor = neu.accent, maxHeight = 14.dp, barWidth = 2.dp)
                        }
                    }
                    Text(
                        text = song.artistName,
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                NeumorphicIconButton(
                    onClick = onCycleFontSize,
                    size = if (isCompactHeight) 38.dp else 44.dp,
                    modifier = Modifier.testTag("lyrics_font_size_toggle")
                ) {
                    Icon(
                        Icons.Filled.FormatSize,
                        contentDescription = "Adjust lyrics text size",
                        tint = neu.accentCyan
                    )
                }
            }

            // Sync Status Banner
            if (isUserScrolling || (!isCompactHeight && isDemo)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isUserScrolling) {
                        AssistChip(
                            onClick = {
                                isUserScrolling = false
                                if (activeIdx >= 0) {
                                    scope.launch {
                                        listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
                                    }
                                }
                            },
                            label = { Text("Resume Sync with Music", color = neu.accentCyan) },
                            leadingIcon = {
                                Icon(Icons.Filled.Sync, contentDescription = null, tint = neu.accentCyan, modifier = Modifier.size(16.dp))
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = neu.accent.copy(alpha = 0.16f),
                                labelColor = neu.accentCyan
                            ),
                            border = BorderStroke(1.dp, neu.accentCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("resume_lyrics_sync_chip")
                        )
                    } else if (isDemo) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = neu.surface,
                            border = BorderStroke(1.dp, neu.borderHighlight)
                        ) {
                            Text(
                                text = "♪ Synchronized Karaoke Demo Preview ♪",
                                style = MaterialTheme.typography.labelSmall,
                                color = neu.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Scrollable Lyrics Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                isUserScrolling = true
                                lastUserInteractionMs = System.currentTimeMillis()
                            },
                            onDrag = { _, _ ->
                                lastUserInteractionMs = System.currentTimeMillis()
                            }
                        )
                    }
            ) {
                if (lines.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Lyrics, contentDescription = null, tint = neu.textSecondary, modifier = Modifier.size(48.dp))
                            Text(
                                text = "No synchronized lyrics found for this original piece.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = neu.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            top = if (isCompactHeight) 16.dp else 40.dp,
                            bottom = if (isCompactHeight) 48.dp else 100.dp,
                            start = responsive.horizontalPadding,
                            end = responsive.horizontalPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 12.dp else 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(lines) { index, line ->
                            val isActive = index == activeIdx
                            val isPast = line.timestampMs != null && activeIdx >= 0 && index < activeIdx

                            val textColor = when {
                                isActive -> neu.accentCyan
                                isPast -> neu.textSecondary.copy(alpha = 0.45f)
                                else -> neu.textPrimary.copy(alpha = 0.85f)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isActive) {
                                            Modifier.neumorphicInset(cornerRadius = 18.dp, surfaceColor = neu.accent.copy(alpha = 0.14f))
                                        } else {
                                            Modifier.clip(RoundedCornerShape(16.dp))
                                        }
                                    )
                                    .clickable(enabled = line.timestampMs != null) {
                                        line.timestampMs?.let { ts ->
                                            onSeekTo(ts)
                                            isUserScrolling = false
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("lyrics_line_$index"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = line.text.ifBlank { "♪" },
                                        fontSize = if (isActive) activeFontSize else inactiveFontSize,
                                        lineHeight = if (isActive) (activeFontSize.value * 1.3f).sp else (inactiveFontSize.value * 1.35f).sp,
                                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = textColor
                                    )
                                    if (line.timestampMs != null && isActive) {
                                        Text(
                                            text = formatTimestamp(line.timestampMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = neu.accent,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }

                                if (isActive) {
                                    IconButton(
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "\"${line.text}\"\n— ${song.title} by ${song.artistName} (Resonance)"
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Lyric"))
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Share,
                                            contentDescription = "Share lyric excerpt",
                                            tint = neu.accentCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Floating Neumorphic Scrub & Playback Controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 4.dp else 8.dp)
                    .neumorphicRaised(
                        cornerRadius = if (isCompactHeight) 20.dp else 26.dp,
                        shadowBlur = 12.dp,
                        offset = 4.dp,
                        surfaceColor = neu.surface
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (responsive.isSmallWidth) 14.dp else 20.dp, vertical = if (isCompactHeight) 8.dp else 12.dp)
                ) {
                    val progress = if (playback.durationMs > 0L) {
                        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Slider(
                        value = progress,
                        onValueChange = { frac ->
                            if (playback.durationMs > 0L) {
                                onSeekTo((frac * playback.durationMs).toLong())
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = neu.accentCyan,
                            activeTrackColor = neu.accentCyan,
                            inactiveTrackColor = neu.accent.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .testTag("lyrics_overlay_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
                        Text(formatDuration(playback.durationMs), style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeumorphicIconButton(
                            onClick = onPrevious,
                            size = if (isCompactHeight) 40.dp else 48.dp,
                            modifier = Modifier.testTag("lyrics_prev_button")
                        ) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(if (isCompactHeight) 22.dp else 26.dp))
                        }

                        NeumorphicIconButton(
                            onClick = onTogglePlayPause,
                            size = if (isCompactHeight) 48.dp else 58.dp,
                            isAccent = true,
                            modifier = Modifier.testTag("lyrics_play_pause_button")
                        ) {
                            AnimatedContent(
                                targetState = playback.isPlaying,
                                transitionSpec = {
                                    (fadeIn(tween(160)) + scaleIn(initialScale = 0.7f)) togetherWith
                                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.7f))
                                },
                                label = "lyrics_play_morph"
                            ) { playing ->
                                Icon(
                                    imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playing) "Pause" else "Play",
                                    modifier = Modifier.size(if (isCompactHeight) 24.dp else 30.dp)
                                )
                            }
                        }

                        NeumorphicIconButton(
                            onClick = onNext,
                            size = if (isCompactHeight) 40.dp else 48.dp,
                            modifier = Modifier.testTag("lyrics_next_button")
                        ) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Next", modifier = Modifier.size(if (isCompactHeight) 22.dp else 26.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimestamp(ms: Long): String {
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
