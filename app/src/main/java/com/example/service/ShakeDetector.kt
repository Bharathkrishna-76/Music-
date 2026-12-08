package com.example.service

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlin.math.sqrt

/**
 * Pure helper for calculating tap tempo BPM from a list of tap timestamps (in milliseconds).
 */
object InteractiveAudioMath {

    fun calculateBpmFromTaps(tapTimestampsMs: List<Long>): Int? {
        if (tapTimestampsMs.size < 2) return null
        val recent = tapTimestampsMs.takeLast(8)
        val intervals = recent.zipWithNext { a, b -> b - a }
            .filter { it in 180L..2500L }
        if (intervals.isEmpty()) return null
        val avgIntervalMs = intervals.average()
        if (avgIntervalMs <= 0.0) return null
        return (60_000.0 / avgIntervalMs).toInt().coerceIn(40, 240)
    }

    fun tempoMoodLabel(bpm: Int): String = when {
        bpm < 78 -> "Ambient & Chill"
        bpm < 105 -> "Lo-Fi / R&B Groove"
        bpm < 126 -> "Pop / Indie Bounce"
        bpm < 146 -> "Club / Dance Energy"
        else -> "Hyper Drive / Drum & Bass"
    }

    fun clampSpeed(raw: Float): Float = raw.coerceIn(0.5f, 2.0f)

    fun clampPitch(raw: Float): Float = raw.coerceIn(0.6f, 1.5f)

    fun isValidLoopRange(startMs: Long?, endMs: Long?): Boolean {
        if (startMs == null || endMs == null) return false
        return startMs >= 0L && endMs - startMs >= 1_500L
    }
}

/**
 * Registers Android's real hardware accelerometer when [enabled] is true and invokes [onShake]
 * with a clean cooldown whenever the user shakes the phone to skip tracks.
 */
@Composable
fun ShakeToSkipEffect(
    enabled: Boolean,
    onShake: () -> Unit
) {
    val context = LocalContext.current
    val latestOnShake by rememberUpdatedState(onShake)

    DisposableEffect(context, enabled) {
        if (!enabled) {
            return@DisposableEffect onDispose { }
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accelerometer == null) {
            return@DisposableEffect onDispose { }
        }

        var lastShakeAtMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = event.values[0] / SensorManager.GRAVITY_EARTH
                val gy = event.values[1] / SensorManager.GRAVITY_EARTH
                val gz = event.values[2] / SensorManager.GRAVITY_EARTH
                val gForce = sqrt((gx * gx + gy * gy + gz * gz).toDouble())
                val now = System.currentTimeMillis()
                if (gForce >= 2.35 && now - lastShakeAtMs >= 1_400L) {
                    lastShakeAtMs = now
                    latestOnShake()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
}
