package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.domain.lyrics.LyricsParser
import com.example.domain.model.Song
import com.example.service.AudioEffectsState
import com.example.service.PlaybackSnapshot
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.AnimatedFavouriteButton
import com.example.ui.components.ResonanceArtwork
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CharcoalDeep
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ResonanceGradients
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary

@Composable
fun FullScreenPlayerSheet(
    playback: PlaybackSnapshot,
    audioEffectsState: AudioEffectsState,
    isFavourite: Boolean,
    isDownloaded: Boolean,
    showEqualizerOnOpen: Boolean,
    onEqualizerDialogShown: () -> Unit,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavourite: (String) -> Unit,
    onDownloadClick: (Song) -> Unit,
    onShareClick: (Song) -> Unit,
    onArtistClick: (String) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onApplyEqualizerPreset: (String, Int, Int) -> Unit,
    onSetCustomEqBand: (Int, Int) -> Unit,
    onRetry: () -> Unit,
    onOpenLyricsOverlay: () -> Unit = {}
) {
    BackHandler(onBack = onCollapse)

    val song = playback.currentSong
    if (song == null) {
        LaunchedEffect(Unit) { onCollapse() }
        return
    }

    var showLyrics by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(showEqualizerOnOpen) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }

    LaunchedEffect(showEqualizerOnOpen) {
        if (showEqualizerOnOpen) {
            showEqualizerSheet = true
            onEqualizerDialogShown()
        }
    }

    val reduceMotion = LocalReduceMotion.current
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl_spin")
    val vinylAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_angle"
    )
    val playBtnScale by animateFloatAsState(
        targetValue = if (playback.isPlaying && !reduceMotion) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "play_btn_scale"
    )

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }
    val durationMs = playback.durationMs.coerceAtLeast(song.durationMs).coerceAtLeast(1L)
    val displayedPosition = if (isScrubbing) scrubPositionMs.toLong() else playback.positionMs.coerceIn(0L, durationMs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ResonanceGradients.DeepBackdrop)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("full_screen_player")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_collapse_button")
                ) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Minimize player", tint = TextPrimary)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletPrimary
                    )
                    val modeTag = when {
                        playback.isOfflinePlayback -> "Offline Storage"
                        playback.isTestingStreamMode -> "Public Test Mode"
                        else -> "Studio Stream"
                    }
                    Text(
                        text = modeTag,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                IconButton(
                    onClick = { showQueueSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_queue_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Open playback queue", tint = TextPrimary)
                }
            }

            // Playback error banner
            AnimatedVisibility(visible = !playback.playbackError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoseFavourite.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, RoseFavourite.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = playback.playbackError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetry) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retry", color = CyanAccent)
                        }
                    }
                }
            }

            // Center Artwork OR Synchronized Lyrics
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                this@Column.AnimatedVisibility(
                    visible = !showLyrics,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        // Subtle violet/blue halo
                        Box(
                            modifier = Modifier
                                .size(286.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            VioletPrimary.copy(alpha = if (playback.isPlaying) 0.35f else 0.14f),
                                            ElectricBlue.copy(alpha = 0.12f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        // Rotating vinyl outer disc
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(258.dp)
                                .rotate(if (playback.isPlaying && !reduceMotion) vinylAngle else 0f)
                                .clip(CircleShape)
                                .background(
                                    Brush.sweepGradient(
                                        listOf(
                                            Color(0xFF14141F),
                                            Color(0xFF25233A),
                                            Color(0xFF111119),
                                            Color(0xFF232038),
                                            Color(0xFF14141F)
                                        )
                                    )
                                )
                                .border(2.dp, GlassBorder, CircleShape)
                        ) {
                            ResonanceArtwork(
                                imageUrl = song.coverImageUrl,
                                contentDescription = "${song.title} vinyl artwork",
                                isPlayingActive = playback.isPlaying,
                                shape = CircleShape,
                                modifier = Modifier.size(188.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianBlack)
                                    .border(2.dp, VioletPrimary.copy(alpha = 0.8f), CircleShape)
                            )
                        }
                    }
                }

                this@Column.AnimatedVisibility(
                    visible = showLyrics,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    SynchronizedLyricsPanel(
                        rawLyrics = song.lyrics,
                        positionMs = displayedPosition,
                        onSeekToLine = onSeekTo,
                        onOpenOverlay = onOpenLyricsOverlay
                    )
                }
            }

            // Song Info + Quick Actions
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (playback.isPlaying) {
                                AnimatedEqualizerBars(isPlaying = true, maxHeight = 16.dp)
                            }
                        }
                        Text(
                            text = song.artistName + (song.albumTitle?.let { " • $it" } ?: ""),
                            style = MaterialTheme.typography.bodyLarge,
                            color = VioletPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clickable(enabled = song.artistId.isNotBlank()) {
                                    onArtistClick(song.artistId)
                                }
                                .padding(vertical = 2.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedFavouriteButton(
                            isFavourite = isFavourite,
                            onToggle = { onToggleFavourite(song.id) },
                            testTag = "player_favourite_button"
                        )
                        IconButton(
                            onClick = { onDownloadClick(song) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_download_button")
                        ) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                contentDescription = if (isDownloaded) "Downloaded offline" else "Download song",
                                tint = if (isDownloaded) EmeraldSuccess else TextSecondary
                            )
                        }
                        IconButton(
                            onClick = { onShareClick(song) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_share_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share song", tint = TextSecondary)
                        }
                    }
                }

                // Seek bar
                Column {
                    Slider(
                        value = displayedPosition.toFloat(),
                        onValueChange = { value ->
                            isScrubbing = true
                            scrubPositionMs = value
                        },
                        onValueChangeFinished = {
                            onSeekTo(scrubPositionMs.toLong())
                            isScrubbing = false
                        },
                        valueRange = 0f..durationMs.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = VioletPrimary,
                            activeTrackColor = VioletPrimary,
                            inactiveTrackColor = CharcoalElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_seek_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMs(displayedPosition),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = formatDurationMs(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Primary transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playback.shuffleEnabled) CyanAccent else TextSecondary
                        )
                    }

                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("player_previous_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = TextPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = Color.Transparent,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .size(68.dp)
                            .scale(playBtnScale)
                            .testTag("player_play_pause_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ResonanceGradients.AccentSweep)
                        ) {
                            if (playback.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = ObsidianBlack,
                                    strokeWidth = 3.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                    tint = ObsidianBlack,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next track",
                            tint = TextPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_repeat_button")
                    ) {
                        val repeatIcon = if (playback.repeatMode == Player.REPEAT_MODE_ONE) {
                            Icons.Filled.RepeatOne
                        } else {
                            Icons.Filled.Repeat
                        }
                        Icon(
                            imageVector = repeatIcon,
                            contentDescription = "Repeat mode",
                            tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) CyanAccent else TextSecondary
                        )
                    }
                }

                // Utility strip: Lyrics, Equalizer, Sleep Timer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UtilityChipButton(
                        icon = Icons.Filled.Lyrics,
                        label = if (showLyrics) "Artwork" else "Lyrics",
                        active = showLyrics,
                        onClick = {
                            if (!showLyrics) {
                                showLyrics = true
                            } else {
                                onOpenLyricsOverlay()
                            }
                        },
                        testTag = "player_lyrics_toggle"
                    )
                    UtilityChipButton(
                        icon = Icons.Filled.GraphicEq,
                        label = "Equalizer",
                        active = audioEffectsState.selectedPreset != "Flat" || audioEffectsState.bassBoostStrength > 0,
                        onClick = { showEqualizerSheet = true },
                        testTag = "player_equalizer_button"
                    )
                    val timerActive = playback.sleepTimerRemainingMs > 0L
                    val timerText = if (timerActive) {
                        val mins = (playback.sleepTimerRemainingMs / 60_000L).toInt() + 1
                        "${mins}m Timer"
                    } else {
                        "Sleep Timer"
                    }
                    UtilityChipButton(
                        icon = Icons.Filled.Bedtime,
                        label = timerText,
                        active = timerActive,
                        onClick = { showSleepTimerDialog = true },
                        testTag = "player_sleep_timer_button"
                    )
                }
            }
        }
    }

    if (showQueueSheet) {
        QueueManagementBottomSheet(
            queue = playback.queue,
            currentIndex = playback.currentIndex,
            onDismiss = { showQueueSheet = false },
            onSelectIndex = { idx ->
                onPlayQueueIndex(idx)
                showQueueSheet = false
            },
            onMove = onMoveQueueItem,
            onRemove = onRemoveFromQueue
        )
    }

    if (showEqualizerSheet) {
        EqualizerBottomSheet(
            state = audioEffectsState,
            onDismiss = { showEqualizerSheet = false },
            onApplyPreset = onApplyEqualizerPreset,
            onSetCustomBand = onSetCustomEqBand
        )
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            remainingMs = playback.sleepTimerRemainingMs,
            onDismiss = { showSleepTimerDialog = false },
            onStartTimer = { mins ->
                onStartSleepTimer(mins)
                showSleepTimerDialog = false
            },
            onCancelTimer = {
                onCancelSleepTimer()
                showSleepTimerDialog = false
            }
        )
    }
}

@Composable
private fun UtilityChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (active) VioletPrimary.copy(alpha = 0.22f) else CharcoalSurface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, if (active) VioletPrimary else GlassBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (active) VioletPrimary else TextSecondary, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) VioletPrimary else TextSecondary
            )
        }
    }
}

@Composable
private fun SynchronizedLyricsPanel(
    rawLyrics: String,
    positionMs: Long,
    onSeekToLine: (Long) -> Unit,
    onOpenOverlay: () -> Unit
) {
    val lyricsToParse = rawLyrics.ifBlank { LyricsParser.DEMO_LRC_LYRICS }
    val isDemo = rawLyrics.isBlank()
    val lines = remember(lyricsToParse) { LyricsParser.parse(lyricsToParse) }
    val activeIdx = remember(lines, positionMs) { LyricsParser.activeLineIndex(lines, positionMs) }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0 && activeIdx < lines.size) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CharcoalSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isDemo) "Preview Lyrics" else "Synchronized Lyrics",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent
                )
                AssistChip(
                    onClick = onOpenOverlay,
                    label = { Text("Immersive View ↗", style = MaterialTheme.typography.labelSmall) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = VioletPrimary.copy(alpha = 0.2f),
                        labelColor = TextPrimary
                    ),
                    border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.5f))
                )
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(lines) { index, line ->
                    val isActive = index == activeIdx
                    Text(
                        text = line.text.ifBlank { "♪" },
                        style = if (isActive) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                        color = when {
                            isActive -> CyanAccent
                            line.timestampMs != null && index < activeIdx -> TextSecondary.copy(alpha = 0.6f)
                            else -> TextPrimary.copy(alpha = 0.85f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = line.timestampMs != null) {
                                line.timestampMs?.let(onSeekToLine)
                            }
                            .padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueManagementBottomSheet(
    queue: List<Song>,
    currentIndex: Int,
    onDismiss: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CharcoalDeep,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Up Next Queue (${queue.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(340.dp)
            ) {
                itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { index, item ->
                    val isCurrent = index == currentIndex
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) CharcoalElevated else CharcoalSurface,
                        border = BorderStroke(1.dp, if (isCurrent) VioletPrimary else GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectIndex(index) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ResonanceArtwork(
                                imageUrl = item.coverImageUrl,
                                contentDescription = item.title,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) VioletPrimary else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artistName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (index > 0) {
                                IconButton(onClick = { onMove(index, index - 1) }) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = TextSecondary)
                                }
                            }
                            if (index < queue.lastIndex) {
                                IconButton(onClick = { onMove(index, index + 1) }) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = TextSecondary)
                                }
                            }
                            if (!isCurrent && queue.size > 1) {
                                IconButton(onClick = { onRemove(index) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove from queue", tint = RoseFavourite)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqualizerBottomSheet(
    state: AudioEffectsState,
    onDismiss: () -> Unit,
    onApplyPreset: (String, Int, Int) -> Unit,
    onSetCustomBand: (Int, Int) -> Unit
) {
    var bass by remember(state.bassBoostStrength) { mutableIntStateOf(state.bassBoostStrength) }
    var treble by remember(state.trebleLevel) { mutableIntStateOf(state.trebleLevel) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CharcoalDeep,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Studio Audio Equalizer", style = MaterialTheme.typography.titleLarge, color = TextPrimary)

            if (!state.isSupported) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberWarning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Hardware audio effects initialize once playback starts, or this device/emulator lacks hardware Equalizer support. Preferences are saved.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.presetNames.forEach { preset ->
                    FilterChip(
                        selected = state.selectedPreset == preset,
                        onClick = { onApplyPreset(preset, bass, treble) },
                        label = { Text(preset) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletPrimary.copy(alpha = 0.25f),
                            selectedLabelColor = VioletPrimary
                        )
                    )
                }
            }

            Column {
                Text("Bass Boost (${bass / 10}%)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Slider(
                    value = bass.toFloat(),
                    onValueChange = { bass = it.toInt() },
                    onValueChangeFinished = { onApplyPreset(state.selectedPreset, bass, treble) },
                    valueRange = 0f..1000f
                )
            }

            Column {
                Text("Treble Lift (${treble / 100} dB)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Slider(
                    value = treble.toFloat(),
                    onValueChange = { treble = it.toInt() },
                    onValueChangeFinished = { onApplyPreset(state.selectedPreset, bass, treble) },
                    valueRange = state.minBandLevelMb.toFloat()..state.maxBandLevelMb.toFloat()
                )
            }

            if (state.isSupported && state.bandLevels.isNotEmpty()) {
                Text("Graphic Bands", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                state.bandLevels.forEachIndexed { idx, level ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("B${idx + 1}", style = MaterialTheme.typography.labelSmall, color = CyanAccent, modifier = Modifier.width(26.dp))
                        Slider(
                            value = level.toFloat(),
                            onValueChange = { onSetCustomBand(idx, it.toInt()) },
                            valueRange = state.minBandLevelMb.toFloat()..state.maxBandLevelMb.toFloat(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SleepTimerDialog(
    remainingMs: Long,
    onDismiss: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onCancelTimer: () -> Unit
) {
    var customMinutes by remember { mutableStateOf("20") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep Timer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (remainingMs > 0L) {
                    Text(
                        text = "Active countdown: ${(remainingMs / 60_000L) + 1} min remaining",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyanAccent
                    )
                } else {
                    Text("Pause playback automatically after:", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        OutlinedButton(onClick = { onStartTimer(mins) }) {
                            Text("${mins}m")
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customMinutes,
                        onValueChange = { customMinutes = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Custom minutes") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val mins = customMinutes.toIntOrNull() ?: 0
                            if (mins > 0) onStartTimer(mins)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = ObsidianBlack)
                    ) {
                        Text("Set")
                    }
                }
            }
        },
        confirmButton = {
            if (remainingMs > 0L) {
                TextButton(onClick = onCancelTimer) {
                    Text("Turn Off Timer", color = RoseFavourite)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
