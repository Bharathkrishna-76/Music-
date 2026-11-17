package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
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
import com.example.domain.model.LyricLine
import com.example.domain.model.Song
import com.example.service.PlaybackSnapshot
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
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
    fontSizeMode: String = "MEDIUM", // "SMALL", "MEDIUM", "LARGE"
    onCycleFontSize: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val rawLyrics = song.lyrics.ifBlank { LyricsParser.DEMO_LRC_LYRICS }
    val isDemo = song.lyrics.isBlank()
    val lines = remember(rawLyrics) { LyricsParser.parse(rawLyrics) }
    val activeIdx = remember(lines, playback.positionMs) {
        LyricsParser.activeLineIndex(lines, playback.positionMs)
    }

    val listState = rememberLazyListState()
    var isUserScrolling by remember { mutableStateOf(false) }
    var lastUserInteractionMs by remember { mutableLongStateOf(0L) }

    // Auto-scroll to current lyric line unless user manually scrolled recently
    LaunchedEffect(activeIdx, isUserScrolling) {
        if (!isUserScrolling && activeIdx >= 0 && activeIdx < lines.size) {
            val target = (activeIdx - 2).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    // Auto-resume sync 5 seconds after manual drag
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF0130F24),
                        ObsidianBlack.copy(alpha = 0.98f),
                        ObsidianBlack
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("synchronized_lyrics_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: Close button, song header & actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("lyrics_overlay_close_button")
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Collapse lyrics overlay",
                        tint = TextPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (playback.isPlaying) {
                            AnimatedEqualizerBars(isPlaying = true, maxHeight = 14.dp, barWidth = 2.dp)
                        }
                    }
                    Text(
                        text = song.artistName,
                        style = MaterialTheme.typography.bodySmall,
                        color = VioletPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCycleFontSize,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lyrics_font_size_toggle")
                    ) {
                        Icon(
                            Icons.Filled.FormatSize,
                            contentDescription = "Adjust lyrics text size",
                            tint = CyanAccent
                        )
                    }
                }
            }

            // Sync Status Banner (when user scrolled or demo notice)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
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
                        label = { Text("Resume Sync with Music", color = CyanAccent) },
                        leadingIcon = {
                            Icon(Icons.Filled.Sync, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = VioletPrimary.copy(alpha = 0.22f),
                            labelColor = CyanAccent
                        ),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("resume_lyrics_sync_chip")
                    )
                } else if (isDemo) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0x334B5563),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Text(
                            text = "♪ Synchronized Karaoke Demo Preview ♪",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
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
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Lyrics, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(48.dp))
                            Text(
                                text = "No synchronized lyrics found for this original piece.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 40.dp, bottom = 100.dp, start = 24.dp, end = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(22.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(lines) { index, line ->
                            val isActive = index == activeIdx
                            val isPast = line.timestampMs != null && activeIdx >= 0 && index < activeIdx

                            val textColor = when {
                                isActive -> CyanAccent
                                isPast -> TextSecondary.copy(alpha = 0.45f)
                                else -> TextPrimary.copy(alpha = 0.85f)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isActive) VioletPrimary.copy(alpha = 0.16f) else Color.Transparent
                                    )
                                    .clickable(enabled = line.timestampMs != null) {
                                        line.timestampMs?.let { ts ->
                                            onSeekTo(ts)
                                            isUserScrolling = false
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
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
                                            color = VioletPrimary,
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
                                            tint = CyanAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Floating Scrub & Playback Controls inside Lyrics Overlay
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = Color(0xF012111E),
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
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
                            thumbColor = CyanAccent,
                            activeTrackColor = CyanAccent,
                            inactiveTrackColor = ElectricBlue.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("lyrics_overlay_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(formatDuration(playback.durationMs), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPrevious,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lyrics_prev_button")
                        ) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = TextPrimary, modifier = Modifier.size(28.dp))
                        }

                        Surface(
                            onClick = onTogglePlayPause,
                            shape = CircleShape,
                            color = VioletPrimary,
                            contentColor = ObsidianBlack,
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("lyrics_play_pause_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onNext,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lyrics_next_button")
                        ) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = TextPrimary, modifier = Modifier.size(28.dp))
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
    return String.format("%02d:%02d", mins, secs)
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format("%02d:%02d", mins, secs)
}
