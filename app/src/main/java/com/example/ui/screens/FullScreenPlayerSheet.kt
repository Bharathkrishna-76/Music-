package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.domain.lyrics.LyricsParser
import com.example.domain.model.Song
import com.example.service.AudioEffectsState
import com.example.service.PlaybackSnapshot
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.AnimatedFavouriteButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.domain.streak.StreakAchievementEngine
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.NeumorphicChip
import com.example.ui.components.NeumorphicIconButton
import com.example.ui.components.PlayerBackdropCanvas
import com.example.ui.components.PlayerVisualStyle
import com.example.ui.components.PlayerVisualStyleBottomSheet
import com.example.ui.components.ResonanceArtwork
import com.example.ui.components.formatDurationMs
import com.example.ui.components.neumorphicRaised
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ResonanceGradients
import com.example.ui.theme.RoseFavourite

@OptIn(ExperimentalLayoutApi::class)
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
    onOpenLyricsOverlay: () -> Unit = {},
    isOfflineDownloadUnlocked: Boolean = true,
    streakProgressDays: Int = StreakAchievementEngine.OFFLINE_UNLOCK_STREAK_DAYS,
    onOpenStreakSheet: () -> Unit = {},
    selectedVisualStyle: PlayerVisualStyle = PlayerVisualStyle.COLOR_BUBBLES,
    onSelectVisualStyle: (PlayerVisualStyle) -> Unit = {},
    activeAmbientCount: Int = 0,
    shakeToSkipEnabled: Boolean = false,
    onOpenRemixLab: () -> Unit = {},
    onOpenAmbientMixer: () -> Unit = {},
    onOpenBeatPad: () -> Unit = {},
    onOpenDriveMode: () -> Unit = {},
    onToggleShakeToSkip: () -> Unit = {},
    onClearLoop: () -> Unit = {}
) {
    BackHandler(onBack = onCollapse)
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current

    val song = playback.currentSong
    if (song == null) {
        LaunchedEffect(Unit) { onCollapse() }
        return
    }

    var showLyrics by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(showEqualizerOnOpen) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showVisualStyleSheet by remember { mutableStateOf(false) }
    var visualStyle by remember(selectedVisualStyle) { mutableStateOf(selectedVisualStyle) }
    var showOfflineLockDialog by remember { mutableStateOf(false) }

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
        targetValue = if (playback.isPlaying && !reduceMotion) 1.05f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "play_btn_scale"
    )

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }
    val durationMs = playback.durationMs.coerceAtLeast(song.durationMs).coerceAtLeast(1L)
    val displayedPosition = if (isScrubbing) scrubPositionMs.toLong() else playback.positionMs.coerceIn(0L, durationMs)

    val platterSize = responsive.vinylPlatterSize
    val glowSize = platterSize + 24.dp
    val artworkSize = (platterSize.value * 0.72f).dp
    val centerHoleSize = (platterSize.value * 0.085f).coerceAtLeast(14f).dp
    val needsScrollablePlayer = responsive.isShortHeight || responsive.isLandscape || responsive.isLargeFontScale
    val horizPad = if (responsive.isSmallWidth) 14.dp else 22.dp
    val primaryPlayBtnSize = if (responsive.isSmallWidth || responsive.isShortHeight) 62.dp else 70.dp
    val skipBtnSize = if (responsive.isSmallWidth || responsive.isShortHeight) 46.dp else 52.dp
    val auxBtnSize = if (responsive.isSmallWidth || responsive.isShortHeight) 40.dp else 44.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ResonanceGradients.adaptiveBackdrop())
            .testTag("full_screen_player")
    ) {
        PlayerBackdropCanvas(
            isPlaying = playback.isPlaying && !reduceMotion,
            visualStyle = visualStyle,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .then(
                    if (needsScrollablePlayer && !showLyrics) {
                        Modifier.verticalScroll(rememberScrollState())
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = horizPad, vertical = if (responsive.isShortHeight) 8.dp else 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NeumorphicIconButton(
                    onClick = onCollapse,
                    size = auxBtnSize,
                    modifier = Modifier.testTag("player_collapse_button")
                ) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Minimize player", tint = neu.textPrimary)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = neu.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val modeTag = when {
                        playback.isOfflinePlayback -> "Offline Storage"
                        playback.isTestingStreamMode -> "Direct Drive Stream"
                        else -> "Studio Stream"
                    }
                    Text(
                        text = modeTag,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                NeumorphicIconButton(
                    onClick = { showQueueSheet = true },
                    size = auxBtnSize,
                    modifier = Modifier.testTag("player_queue_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Open playback queue", tint = neu.textPrimary)
                }
            }

            // Playback error banner
            AnimatedVisibility(visible = !playback.playbackError.isNullOrBlank()) {
                NeumorphicCard(
                    cornerRadius = 16.dp,
                    accentBorder = RoseFavourite.copy(alpha = 0.55f),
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
                            color = neu.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetry) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = neu.accentCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retry", color = neu.accentCyan)
                        }
                    }
                }
            }

            // Center Artwork OR Synchronized Lyrics
            val centerModifier = if (needsScrollablePlayer && !showLyrics) {
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = if (responsive.isShortHeight) 6.dp else 12.dp)
            }
            Box(
                modifier = centerModifier,
                contentAlignment = Alignment.Center
            ) {
                this@Column.AnimatedVisibility(
                    visible = !showLyrics,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(glowSize)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            neu.accent.copy(alpha = if (playback.isPlaying) 0.30f else 0.12f),
                                            ElectricBlue.copy(alpha = 0.10f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        // Neumorphic Vinyl Platter
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(platterSize)
                                .neumorphicRaised(
                                    cornerRadius = platterSize / 2,
                                    shadowBlur = 14.dp,
                                    offset = 6.dp,
                                    surfaceColor = neu.surface
                                )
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
                                .border(2.dp, neu.borderHighlight, CircleShape)
                        ) {
                            ResonanceArtwork(
                                imageUrl = song.coverImageUrl,
                                contentDescription = "${song.title} vinyl artwork",
                                isPlayingActive = playback.isPlaying,
                                shape = CircleShape,
                                modifier = Modifier.size(artworkSize)
                            )
                            Box(
                                modifier = Modifier
                                    .size(centerHoleSize)
                                    .clip(CircleShape)
                                    .background(ObsidianBlack)
                                    .border(2.dp, neu.accent.copy(alpha = 0.85f), CircleShape)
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
            Column(verticalArrangement = Arrangement.spacedBy(if (responsive.isShortHeight) 8.dp else 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = song.title,
                                style = if (responsive.isSmallWidth) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                                color = neu.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (playback.isPlaying) {
                                AnimatedEqualizerBars(isPlaying = true, barColor = neu.accent, maxHeight = 16.dp)
                            }
                        }
                        Text(
                            text = buildString {
                                append(song.artistName)
                                song.albumTitle?.takeIf { it.isNotBlank() }?.let { append(" • $it") }
                                if (song.language.isNotBlank()) append(" • ${song.language}")
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = neu.accent,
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
                            onClick = {
                                if (isDownloaded || isOfflineDownloadUnlocked) {
                                    onDownloadClick(song)
                                } else {
                                    showOfflineLockDialog = true
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_download_button")
                        ) {
                            Icon(
                                imageVector = when {
                                    isDownloaded -> Icons.Filled.DownloadDone
                                    !isOfflineDownloadUnlocked -> Icons.Filled.Lock
                                    else -> Icons.Filled.Download
                                },
                                contentDescription = when {
                                    isDownloaded -> "Saved privately offline"
                                    !isOfflineDownloadUnlocked -> "Unlock offline download with 30-day streak"
                                    else -> "Download song offline"
                                },
                                tint = when {
                                    isDownloaded -> EmeraldSuccess
                                    !isOfflineDownloadUnlocked -> AmberWarning
                                    else -> neu.textSecondary
                                }
                            )
                        }
                        IconButton(
                            onClick = { onShareClick(song) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_share_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share song", tint = neu.textSecondary)
                        }
                    }
                }

                // Seek bar + live A-B Loop indicator
                Column {
                    val hasLoop = playback.loopStartMs != null && playback.loopEndMs != null
                    if (hasLoop) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = neu.accentCyan.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Filled.Loop, contentDescription = null, tint = neu.accentCyan, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "A–B Loop ${formatDurationMs(playback.loopStartMs!!)} → ${formatDurationMs(playback.loopEndMs!!)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = neu.accentCyan
                                    )
                                }
                            }
                            TextButton(onClick = onClearLoop) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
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
                            thumbColor = neu.accent,
                            activeTrackColor = neu.accent,
                            inactiveTrackColor = neu.elevated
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
                            color = neu.textSecondary
                        )
                        Text(
                            text = formatDurationMs(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = neu.textSecondary
                        )
                    }
                }

                // Primary Neumorphic Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NeumorphicIconButton(
                        onClick = onToggleShuffle,
                        size = auxBtnSize,
                        isActive = playback.shuffleEnabled,
                        modifier = Modifier.testTag("player_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playback.shuffleEnabled) neu.accentCyan else neu.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    NeumorphicIconButton(
                        onClick = onPrevious,
                        size = skipBtnSize,
                        modifier = Modifier.testTag("player_previous_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = neu.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    NeumorphicIconButton(
                        onClick = onTogglePlayPause,
                        size = primaryPlayBtnSize,
                        isAccent = true,
                        modifier = Modifier
                            .scale(playBtnScale)
                            .testTag("player_play_pause_button")
                    ) {
                        if (playback.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 3.dp
                            )
                        } else {
                            AnimatedContent(
                                targetState = playback.isPlaying,
                                transitionSpec = {
                                    (fadeIn(tween(170)) + scaleIn(initialScale = 0.65f)) togetherWith
                                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.65f))
                                },
                                label = "player_play_morph"
                            ) { playing ->
                                Icon(
                                    imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playing) "Pause" else "Play",
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }

                    NeumorphicIconButton(
                        onClick = onNext,
                        size = skipBtnSize,
                        modifier = Modifier.testTag("player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next track",
                            tint = neu.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    NeumorphicIconButton(
                        onClick = onCycleRepeat,
                        size = auxBtnSize,
                        isActive = playback.repeatMode != Player.REPEAT_MODE_OFF,
                        modifier = Modifier.testTag("player_repeat_button")
                    ) {
                        val repeatIcon = if (playback.repeatMode == Player.REPEAT_MODE_ONE) {
                            Icons.Filled.RepeatOne
                        } else {
                            Icons.Filled.Repeat
                        }
                        Icon(
                            imageVector = repeatIcon,
                            contentDescription = "Repeat mode",
                            tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) neu.accentCyan else neu.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Utility strip: Lyrics, Equalizer, Sleep Timer (FlowRow so 320dp and large fonts wrap cleanly)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UtilityChipButton(
                        icon = Icons.Filled.Lyrics,
                        label = if (showLyrics) "Full Lyrics" else "Lyrics",
                        active = showLyrics,
                        onClick = {
                            if (!showLyrics) showLyrics = true else onOpenLyricsOverlay()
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
                    UtilityChipButton(
                        icon = Icons.Filled.AutoAwesome,
                        label = visualStyle.label,
                        active = visualStyle != PlayerVisualStyle.STUDIO_CALM,
                        onClick = { showVisualStyleSheet = true },
                        testTag = "player_visual_style_button"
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
                    val remixActive = kotlin.math.abs(playback.playbackSpeed - 1.0f) > 0.02f ||
                        kotlin.math.abs(playback.playbackPitch - 1.0f) > 0.02f ||
                        (playback.loopStartMs != null && playback.loopEndMs != null)
                    UtilityChipButton(
                        icon = Icons.Filled.AutoFixHigh,
                        label = if (remixActive) {
                            String.format(java.util.Locale.US, "%.2fx Lab", playback.playbackSpeed)
                        } else {
                            "Remix & Loop"
                        },
                        active = remixActive,
                        onClick = onOpenRemixLab,
                        testTag = "player_remix_lab_button"
                    )
                    UtilityChipButton(
                        icon = Icons.Filled.Waves,
                        label = if (activeAmbientCount > 0) "Ambient ($activeAmbientCount)" else "Ambient",
                        active = activeAmbientCount > 0,
                        onClick = onOpenAmbientMixer,
                        testTag = "player_ambient_mixer_button"
                    )
                    UtilityChipButton(
                        icon = Icons.Filled.TouchApp,
                        label = "Beat Pad",
                        active = false,
                        onClick = onOpenBeatPad,
                        testTag = "player_beat_pad_button"
                    )
                    UtilityChipButton(
                        icon = Icons.Filled.DirectionsCar,
                        label = "Drive",
                        active = false,
                        onClick = onOpenDriveMode,
                        testTag = "player_drive_mode_button"
                    )
                    UtilityChipButton(
                        icon = Icons.Filled.ScreenRotation,
                        label = if (shakeToSkipEnabled) "Shake ON" else "Shake",
                        active = shakeToSkipEnabled,
                        onClick = onToggleShakeToSkip,
                        testTag = "player_shake_skip_button"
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

    if (showVisualStyleSheet) {
        PlayerVisualStyleBottomSheet(
            selectedStyle = visualStyle,
            onSelectStyle = { style ->
                visualStyle = style
                onSelectVisualStyle(style)
            },
            onDismiss = { showVisualStyleSheet = false }
        )
    }

    if (showOfflineLockDialog) {
        val targetDays = StreakAchievementEngine.OFFLINE_UNLOCK_STREAK_DAYS
        val progress = (streakProgressDays.toFloat() / targetDays.toFloat()).coerceIn(0f, 1f)
        AlertDialog(
            onDismissRequest = { showOfflineLockDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = null,
                    tint = AmberWarning,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text("30-Day Streak Offline Vault") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Complete a 30-day continuous listening streak to unlock in-app offline playback.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Offline tracks are stored privately inside Resonance only — never in public Downloads or phone storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        color = AmberWarning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "$streakProgressDays / $targetDays continuous days completed",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AmberWarning
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOfflineLockDialog = false
                        onOpenStreakSheet()
                    }
                ) {
                    Text("View My Streak")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOfflineLockDialog = false }) {
                    Text("Got It")
                }
            }
        )
    }
}

@Composable
private fun UtilityChipButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    NeumorphicChip(
        label = label,
        selected = active,
        onClick = onClick,
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun SynchronizedLyricsPanel(
    rawLyrics: String,
    positionMs: Long,
    onSeekToLine: (Long) -> Unit,
    onOpenOverlay: () -> Unit
) {
    val neu = LocalNeumorphicColors.current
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

    NeumorphicCard(
        cornerRadius = 22.dp,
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
                    color = neu.accentCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = onOpenOverlay,
                    label = { Text("Immersive View ↗", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = neu.accent.copy(alpha = 0.16f),
                        labelColor = neu.textPrimary
                    ),
                    border = BorderStroke(1.dp, neu.accent.copy(alpha = 0.5f))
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
                            isActive -> neu.accentCyan
                            line.timestampMs != null && index < activeIdx -> neu.textSecondary.copy(alpha = 0.6f)
                            else -> neu.textPrimary.copy(alpha = 0.85f)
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
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val maxQueueHeight = if (responsive.isShortHeight) 220.dp else 360.dp
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = neu.surface,
        contentColor = neu.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = responsive.horizontalPadding)
                .padding(bottom = 24.dp)
        ) {
            Text("Up Next Queue (${queue.size})", style = MaterialTheme.typography.titleLarge, color = neu.textPrimary)
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxQueueHeight)
            ) {
                itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { index, item ->
                    val isCurrent = index == currentIndex
                    NeumorphicCard(
                        onClick = { onSelectIndex(index) },
                        cornerRadius = 14.dp,
                        surfaceColor = if (isCurrent) neu.elevated else neu.surface,
                        accentBorder = if (isCurrent) neu.accent else null,
                        modifier = Modifier.fillMaxWidth()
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
                                    color = if (isCurrent) neu.accent else neu.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artistName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = neu.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (index > 0) {
                                IconButton(onClick = { onMove(index, index - 1) }) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = neu.textSecondary)
                                }
                            }
                            if (index < queue.lastIndex) {
                                IconButton(onClick = { onMove(index, index + 1) }) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = neu.textSecondary)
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
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    var bass by remember(state.bassBoostStrength) { mutableIntStateOf(state.bassBoostStrength) }
    var treble by remember(state.trebleLevel) { mutableIntStateOf(state.trebleLevel) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = neu.surface,
        contentColor = neu.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = responsive.horizontalPadding)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Studio Audio Equalizer", style = MaterialTheme.typography.titleLarge, color = neu.textPrimary)

            if (!state.isSupported) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberWarning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Hardware audio effects initialize once playback starts, or this device lacks hardware Equalizer support. Preferences are saved.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.presetNames.forEach { preset ->
                    NeumorphicChip(
                        label = preset,
                        selected = state.selectedPreset == preset,
                        onClick = { onApplyPreset(preset, bass, treble) }
                    )
                }
            }

            Column {
                Text("Bass Boost (${bass / 10}%)", style = MaterialTheme.typography.labelLarge, color = neu.textPrimary)
                Slider(
                    value = bass.toFloat(),
                    onValueChange = { bass = it.toInt() },
                    onValueChangeFinished = { onApplyPreset(state.selectedPreset, bass, treble) },
                    valueRange = 0f..1000f
                )
            }

            Column {
                Text("Treble Lift (${treble / 100} dB)", style = MaterialTheme.typography.labelLarge, color = neu.textPrimary)
                Slider(
                    value = treble.toFloat(),
                    onValueChange = { treble = it.toInt() },
                    onValueChangeFinished = { onApplyPreset(state.selectedPreset, bass, treble) },
                    valueRange = state.minBandLevelMb.toFloat()..state.maxBandLevelMb.toFloat()
                )
            }

            if (state.isSupported && state.bandLevels.isNotEmpty()) {
                Text("Graphic Bands", style = MaterialTheme.typography.labelLarge, color = neu.textSecondary)
                state.bandLevels.forEachIndexed { idx, level ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("B${idx + 1}", style = MaterialTheme.typography.labelSmall, color = neu.accentCyan, modifier = Modifier.width(26.dp))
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
    val neu = LocalNeumorphicColors.current
    var customMinutes by remember { mutableStateOf("20") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep Timer") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (remainingMs > 0L) {
                    Text(
                        text = "Active countdown: ${(remainingMs / 60_000L) + 1} min remaining",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.accentCyan
                    )
                } else {
                    Text("Pause playback automatically after:", style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary)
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
                        }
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
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
