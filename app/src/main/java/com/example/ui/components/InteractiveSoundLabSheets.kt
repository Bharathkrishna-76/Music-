package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.service.AmbientChannel
import com.example.service.AmbientMixerState
import com.example.service.AmbientSoundscapeEngine
import com.example.service.BeatPadSound
import com.example.service.InteractiveAudioMath
import com.example.service.PlaybackSnapshot
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

private data class AudioVibePreset(
    val label: String,
    val speed: Float,
    val pitch: Float,
    val color: Color
)

private val REMIX_PRESETS = listOf(
    AudioVibePreset("Original", 1.0f, 1.0f, EmeraldSuccess),
    AudioVibePreset("Slowed + Chill", 0.82f, 0.85f, VioletPrimary),
    AudioVibePreset("Nightcore", 1.22f, 1.18f, RoseFavourite),
    AudioVibePreset("Deep Lo-Fi", 0.90f, 0.82f, CyanAccent),
    AudioVibePreset("Double Time", 1.50f, 1.00f, AmberWarning)
)

/**
 * Live Speed & Pitch Remix Lab + A-B Loop Repeater bottom sheet powered directly by Media3 ExoPlayer.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpeedPitchRemixBottomSheet(
    playback: PlaybackSnapshot,
    onApplySpeedPitch: (speed: Float, pitch: Float) -> Unit,
    onSetLoopA: () -> Unit,
    onSetLoopB: () -> Unit,
    onClearLoop: () -> Unit,
    onDismiss: () -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .testTag("speed_pitch_remix_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(VioletPrimary, CyanAccent)))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Remix Lab & A-B Loop",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = neu.textPrimary
                        )
                        Text(
                            text = "Live tempo, pitch vibes & section looping",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary
                        )
                    }
                }
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onApplySpeedPitch(1.0f, 1.0f)
                        onClearLoop()
                    },
                    modifier = Modifier.testTag("remix_reset_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset")
                }
            }

            // One-Tap Vibe Presets
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                REMIX_PRESETS.forEach { preset ->
                    val selected = abs(playback.playbackSpeed - preset.speed) < 0.02f &&
                        abs(playback.playbackPitch - preset.pitch) < 0.02f
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onApplySpeedPitch(preset.speed, preset.pitch)
                        },
                        shape = RoundedCornerShape(50),
                        color = if (selected) preset.color.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) preset.color else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.testTag("remix_preset_${preset.label.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) preset.color else neu.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            // Speed & Pitch Sliders Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                            Text("Playback Speed", style = MaterialTheme.typography.titleSmall, color = neu.textPrimary)
                        }
                        Text(
                            text = String.format(Locale.US, "%.2fx", playback.playbackSpeed),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent
                        )
                    }
                    Slider(
                        value = playback.playbackSpeed,
                        onValueChange = { onApplySpeedPitch(it, playback.playbackPitch) },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyanAccent,
                            activeTrackColor = CyanAccent
                        ),
                        modifier = Modifier.testTag("remix_speed_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VioletPrimary, modifier = Modifier.size(18.dp))
                            Text("Vocal / Key Pitch", style = MaterialTheme.typography.titleSmall, color = neu.textPrimary)
                        }
                        Text(
                            text = String.format(Locale.US, "%.2fx", playback.playbackPitch),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = VioletPrimary
                        )
                    }
                    Slider(
                        value = playback.playbackPitch,
                        onValueChange = { onApplySpeedPitch(playback.playbackSpeed, it) },
                        valueRange = 0.6f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = VioletPrimary,
                            activeTrackColor = VioletPrimary
                        ),
                        modifier = Modifier.testTag("remix_pitch_slider")
                    )
                }
            }

            // A-B Loop Repeater Card
            val loopActive = InteractiveAudioMath.isValidLoopRange(playback.loopStartMs, playback.loopEndMs)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (loopActive) CyanAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (loopActive) CyanAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Loop, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                            Column {
                                Text("A–B Hook Looper", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = neu.textPrimary)
                                Text(
                                    text = when {
                                        loopActive -> "Looping ${formatDurationMs(playback.loopStartMs!!)} → ${formatDurationMs(playback.loopEndMs!!)}"
                                        playback.loopStartMs != null -> "Point A set at ${formatDurationMs(playback.loopStartMs)} — tap Set B next"
                                        else -> "Repeat your favorite chorus, drop, or solo"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (loopActive) CyanAccent else neu.textSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetLoopA()
                            },
                            enabled = playback.currentSong != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("loop_set_a_button")
                        ) {
                            Text(
                                text = playback.loopStartMs?.let { "A: ${formatDurationMs(it)}" } ?: "Set Point A",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetLoopB()
                            },
                            enabled = playback.currentSong != null && playback.loopStartMs != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color.Black),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("loop_set_b_button")
                        ) {
                            Text(
                                text = playback.loopEndMs?.let { "B: ${formatDurationMs(it)}" } ?: "Set Point B",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (playback.loopStartMs != null || playback.loopEndMs != null) {
                            OutlinedButton(
                                onClick = onClearLoop,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("loop_clear_button")
                            ) {
                                Text("Clear", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4-channel procedural Ambient Soundscape Mixer that layers Rain, Vinyl Crackle, Ocean Waves,
 * and 432 Hz Focus Drone directly over any playing track (or standalone for focus/sleep).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbientMixerBottomSheet(
    mixerState: AmbientMixerState,
    onDismiss: () -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .testTag("ambient_mixer_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ambient Soundscape Mixer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary
                    )
                    Text(
                        text = "Blend live procedural textures over your music",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.textSecondary
                    )
                }
                if (mixerState.isAnyActive) {
                    TextButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            AmbientSoundscapeEngine.stopAllAmbient()
                        },
                        modifier = Modifier.testTag("ambient_mute_all_button")
                    ) {
                        Icon(Icons.Filled.VolumeOff, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoseFavourite)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Silence All", color = RoseFavourite)
                    }
                }
            }

            val channels = listOf(
                Triple(AmbientChannel.RAIN, Icons.Filled.WaterDrop, ElectricBlue),
                Triple(AmbientChannel.VINYL, Icons.Filled.Album, AmberWarning),
                Triple(AmbientChannel.OCEAN, Icons.Filled.Waves, CyanAccent),
                Triple(AmbientChannel.FOCUS_HUM, Icons.Filled.SelfImprovement, VioletPrimary)
            )

            channels.forEach { (channel, icon, accentColor) ->
                val volume = mixerState.volumeFor(channel)
                val active = volume > 0.01f
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) accentColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    AmbientSoundscapeEngine.toggleChannel(channel)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = if (active) 0.25f else 0.12f))
                                ) {
                                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text(channel.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = neu.textPrimary)
                                    Text(channel.subtitle, style = MaterialTheme.typography.bodySmall, color = neu.textSecondary)
                                }
                            }
                            Text(
                                text = if (active) "${(volume * 100).toInt()}%" else "OFF",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) accentColor else neu.textSecondary
                            )
                        }

                        Slider(
                            value = volume,
                            onValueChange = { AmbientSoundscapeEngine.setChannelVolume(channel, it) },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor
                            ),
                            modifier = Modifier.testTag("ambient_slider_${channel.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Tap-BPM Tempo Detector + 4-Pad Real-Time Synth Beat Playground with Canvas shockwaves.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TapBpmBeatPadBottomSheet(
    onDismiss: () -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val tapTimestamps = remember { mutableStateListOf<Long>() }
    var detectedBpm by remember { mutableStateOf<Int?>(null) }
    var tapCount by remember { mutableIntStateOf(0) }
    val rippleProgress = remember { Animatable(1f) }
    var rippleColor by remember { mutableStateOf(VioletPrimary) }

    val pulseScale by animateFloatAsState(
        targetValue = if (rippleProgress.value < 0.35f) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "bpm_pad_scale"
    )

    fun fireRipple(color: Color) {
        rippleColor = color
        scope.launch {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 480))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
                .testTag("tap_bpm_beat_pad_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tap BPM & Beat Pad",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary
                    )
                    Text(
                        text = "Find any song's tempo or jam with live synth pads",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.textSecondary
                    )
                }
                if (tapTimestamps.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            tapTimestamps.clear()
                            detectedBpm = null
                            tapCount = 0
                        }
                    ) {
                        Text("Reset")
                    }
                }
            }

            // Big Interactive Tap-Tempo Pulse Deck with Canvas Shockwave
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(
                                rippleColor.copy(alpha = 0.24f),
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                        )
                    )
                    .clickable {
                        val now = System.currentTimeMillis()
                        if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 2_500L) {
                            tapTimestamps.clear()
                        }
                        tapTimestamps.add(now)
                        tapCount += 1
                        detectedBpm = InteractiveAudioMath.calculateBpmFromTaps(tapTimestamps)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        fireRipple(CyanAccent)
                    }
                    .testTag("tap_bpm_pad_button")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = rippleProgress.value
                    if (p < 0.99f) {
                        val maxR = size.minDimension * 0.72f
                        drawCircle(
                            color = rippleColor.copy(alpha = (1f - p) * 0.55f),
                            radius = maxR * (0.25f + p * 0.85f),
                            center = Offset(size.width / 2f, size.height / 2f),
                            style = Stroke(width = 6f * (1f - p) + 1.5f)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.scale(pulseScale)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = detectedBpm?.let { "$it BPM" } ?: "TAP TO THE BEAT",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = neu.textPrimary
                    )
                    Text(
                        text = detectedBpm?.let { InteractiveAudioMath.tempoMoodLabel(it) }
                            ?: "Tap rhythmically 3+ times to lock song tempo",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent
                    )
                }
            }

            // 2x2 Real-Time Synthesized Drum & Chime Pads
            Text(
                text = "LIVE JAM PADS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = neu.textSecondary
            )

            val padSpecs = listOf(
                Triple(BeatPadSound.KICK_808, Icons.Filled.Grain, VioletPrimary),
                Triple(BeatPadSound.SNARE, Icons.Filled.MusicNote, RoseFavourite),
                Triple(BeatPadSound.HI_HAT, Icons.Filled.AutoFixHigh, CyanAccent),
                Triple(BeatPadSound.CHIME, Icons.Filled.SelfImprovement, AmberWarning)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                padSpecs.chunked(2).forEach { rowPads ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPads.forEach { (pad, icon, color) ->
                            BeatPadTile(
                                sound = pad,
                                icon = icon,
                                accentColor = color,
                                onHit = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    AmbientSoundscapeEngine.triggerBeatPad(pad)
                                    fireRipple(color)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BeatPadTile(
    sound: BeatPadSound,
    icon: ImageVector,
    accentColor: Color,
    onHit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeumorphicColors.current
    var hitCounter by remember { mutableIntStateOf(0) }
    val scale = remember { Animatable(1f) }

    LaunchedEffect(hitCounter) {
        if (hitCounter > 0) {
            scale.snapTo(0.92f)
            scale.animateTo(1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    Surface(
        onClick = {
            hitCounter += 1
            onHit()
        },
        shape = RoundedCornerShape(20.dp),
        color = accentColor.copy(alpha = 0.16f),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f)),
        modifier = modifier
            .height(92.dp)
            .scale(scale.value)
            .testTag("beat_pad_${sound.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = sound.label, tint = accentColor, modifier = Modifier.size(24.dp))
            Column {
                Text(
                    text = sound.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = neu.textPrimary
                )
                Text(
                    text = sound.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = neu.textSecondary
                )
            }
        }
    }
}
