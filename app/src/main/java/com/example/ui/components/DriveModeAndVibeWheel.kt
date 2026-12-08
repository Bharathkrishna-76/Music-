package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.service.PlaybackSnapshot
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Horizontal Home Screen "Interactive Studio" hub giving one-tap access to unique interactive
 * tools: Remix Lab & A-B Loop, Ambient Soundscape Mixer, Beat Pad & Tap-BPM,
 * Gesture Drive Mode, and Hardware Shake-to-Skip toggle.
 */
@Composable
fun InteractivePlaygroundStrip(
    horizontalPaddingDp: androidx.compose.ui.unit.Dp,
    activeAmbientCount: Int,
    shakeToSkipEnabled: Boolean,
    isRemixActive: Boolean,
    onOpenRemixLab: () -> Unit,
    onOpenAmbientMixer: () -> Unit,
    onOpenBeatPad: () -> Unit,
    onOpenDriveMode: () -> Unit,
    onToggleShakeToSkip: () -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPaddingDp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Interactive Studio",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = neu.textPrimary
                )
                Text(
                    text = "Live soundscapes, remix controls & gesture toys",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.textSecondary
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPaddingDp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.testTag("home_interactive_studio_strip")
        ) {
            item(key = "toy_remix_lab") {
                InteractiveFeatureCard(
                    title = "Remix & Loop",
                    subtitle = "Slowed, Nightcore & A–B",
                    badge = if (isRemixActive) "LIVE" else "LAB",
                    icon = Icons.Filled.AutoFixHigh,
                    gradient = listOf(CyanAccent, VioletPrimary),
                    isActive = isRemixActive,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenRemixLab()
                    },
                    testTag = "home_toy_remix_lab"
                )
            }
            item(key = "toy_ambient_mixer") {
                InteractiveFeatureCard(
                    title = "Ambient Mixer",
                    subtitle = "Rain, Vinyl & 432 Hz",
                    badge = if (activeAmbientCount > 0) "$activeAmbientCount ON" else "MIX",
                    icon = Icons.Filled.Waves,
                    gradient = listOf(ElectricBlue, CyanAccent),
                    isActive = activeAmbientCount > 0,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenAmbientMixer()
                    },
                    testTag = "home_toy_ambient_mixer"
                )
            }
            item(key = "toy_beat_pad") {
                InteractiveFeatureCard(
                    title = "Beat Pad & BPM",
                    subtitle = "Tap tempo + synth drums",
                    badge = "JAM",
                    icon = Icons.Filled.TouchApp,
                    gradient = listOf(AmberWarning, RoseFavourite),
                    isActive = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenBeatPad()
                    },
                    testTag = "home_toy_beat_pad"
                )
            }
            item(key = "toy_drive_mode") {
                InteractiveFeatureCard(
                    title = "Drive & Swipe",
                    subtitle = "Giant gesture player",
                    badge = "FOCUS",
                    icon = Icons.Filled.DirectionsCar,
                    gradient = listOf(EmeraldSuccess, CyanAccent),
                    isActive = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenDriveMode()
                    },
                    testTag = "home_toy_drive_mode"
                )
            }
            item(key = "toy_shake_skip") {
                InteractiveFeatureCard(
                    title = "Shake to Skip",
                    subtitle = if (shakeToSkipEnabled) "Shake phone for next" else "Tap to arm sensor",
                    badge = if (shakeToSkipEnabled) "ON" else "OFF",
                    icon = Icons.Filled.ScreenRotation,
                    gradient = listOf(
                        if (shakeToSkipEnabled) EmeraldSuccess else Color(0xFF475569),
                        if (shakeToSkipEnabled) VioletPrimary else Color(0xFF334155)
                    ),
                    isActive = shakeToSkipEnabled,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleShakeToSkip()
                    },
                    testTag = "home_toy_shake_skip"
                )
            }
        }
    }
}

@Composable
private fun InteractiveFeatureCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    gradient: List<Color>,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val neu = LocalNeumorphicColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = gradient.first().copy(alpha = if (isActive) 0.8f else 0.35f)
        ),
        modifier = Modifier
            .width(154.dp)
            .height(114.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            gradient.first().copy(alpha = if (neu.isDark) 0.28f else 0.16f),
                            gradient.last().copy(alpha = if (neu.isDark) 0.16f else 0.08f)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(gradient))
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isActive) EmeraldSuccess.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) EmeraldSuccess else neu.textPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = neu.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Full-screen high-contrast Gesture Drive & Focus Mode:
 * Swipe Left = Next, Swipe Right = Previous, Tap = Play/Pause, Double-Tap = Favourite!
 */
@Composable
fun DriveFocusModeOverlay(
    playback: PlaybackSnapshot,
    isFavourite: Boolean,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleFavourite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val haptic = LocalHapticFeedback.current
    val song = playback.currentSong

    var gestureBadge by remember { mutableStateOf<String?>(null) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(gestureBadge) {
        if (gestureBadge != null) {
            delay(1_100L)
            gestureBadge = null
        }
    }
    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(750L)
            showHeartBurst = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianBlack,
                        Color(0xFF101325),
                        ObsidianBlack
                    )
                )
            )
            .pointerInput(song?.id) {
                detectTapGestures(
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTogglePlayPause()
                        gestureBadge = if (playback.isPlaying) "Paused" else "Playing"
                    },
                    onDoubleTap = {
                        if (song != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleFavourite(song.id)
                            showHeartBurst = true
                            gestureBadge = if (isFavourite) "Removed Favourite" else "Loved Track"
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
                    onDragEnd = {
                        if (abs(dragAccumulator) > 90f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (dragAccumulator < 0f) {
                                onNext()
                                gestureBadge = "Next Track →"
                            } else {
                                onPrevious()
                                gestureBadge = "← Previous Track"
                            }
                        }
                        dragAccumulator = 0f
                    }
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("drive_focus_mode_overlay")
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = CyanAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "DRIVE & FOCUS MODE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CyanAccent
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .minimumInteractiveComponentSize()
                    .testTag("drive_mode_close_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Exit Drive Mode", tint = Color.White)
            }
        }

        // Center Song Info & Artwork
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (song != null) {
                ResonanceArtwork(
                    imageUrl = song.coverImageUrl,
                    contentDescription = song.title,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.size(180.dp)
                )
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artistName,
                    style = MaterialTheme.typography.titleMedium,
                    color = CyanAccent,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "No Track Playing",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Start any song from Home or Explore first.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }

            // Gesture hint pill
            Text(
                text = "Tap = Play/Pause  •  Swipe = Skip  •  Double-Tap = Love",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.62f),
                textAlign = TextAlign.Center
            )
        }

        // Floating Heart Burst & Gesture Feedback
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = RoseFavourite,
                modifier = Modifier.size(96.dp)
            )
        }

        AnimatedVisibility(
            visible = gestureBadge != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = VioletPrimary.copy(alpha = 0.9f)
            ) {
                Text(
                    text = gestureBadge.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }

        // Oversized Bottom Touch Controls (72dp+ targets for effortless control)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPrevious()
                },
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .size(72.dp)
                    .testTag("drive_mode_previous_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(38.dp))
                }
            }

            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTogglePlayPause()
                },
                shape = CircleShape,
                color = VioletPrimary,
                modifier = Modifier
                    .size(88.dp)
                    .testTag("drive_mode_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNext()
                },
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .size(72.dp)
                    .testTag("drive_mode_next_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(38.dp))
                }
            }

            if (song != null) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleFavourite(song.id)
                    },
                    shape = CircleShape,
                    color = if (isFavourite) RoseFavourite.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("drive_mode_favourite_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favourite",
                            tint = if (isFavourite) RoseFavourite else Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}
