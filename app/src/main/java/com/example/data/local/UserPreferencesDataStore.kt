package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

import androidx.datastore.preferences.core.floatPreferencesKey

private val Context.dataStore by preferencesDataStore(name = "resonance_settings")

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val skipAuthRequested: Boolean = false,
    val backendBaseUrl: String = "",
    val publicDriveTestingEnabled: Boolean = false,
    val eqPreset: String = "Flat",
    val bassBoostLevel: Int = 0,
    val trebleBoostLevel: Int = 0,
    val sleepTimerEndMs: Long = 0L,
    val themeMode: String = "DARK", // "SYSTEM", "DARK", "LIGHT"
    val crossfadeSeconds: Int = 0,  // 0 = Gapless, 2, 4, 6, 8
    val explicitFilterEnabled: Boolean = false,
    val dataSaverEnabled: Boolean = false,
    val defaultSleepTimerMinutes: Int = 30,
    val lyricsFontSize: String = "MEDIUM", // "SMALL", "MEDIUM", "LARGE"
    val playbackSpeed: Float = 1.0f,
    val dismissedUpdateVersionCode: Int = 0,
    val lastSeenInstalledVersionCode: Int = 0,
    val pendingUpdateVersionCode: Int = 0,
    val pendingUpdateBaselineInstallTimeMs: Long = 0L,
    val completedUpdateVersionCode: Int = 0,
    val termsAccepted: Boolean = false,
    val termsAcceptedAtMs: Long = 0L,
    val playerVisualStyle: String = "COLOR_BUBBLES",
    val shakeToSkipEnabled: Boolean = false
)

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SKIP_AUTH_REQUESTED = booleanPreferencesKey("skip_auth_requested")
        val BACKEND_BASE_URL = stringPreferencesKey("backend_base_url")
        val PUBLIC_DRIVE_TESTING = booleanPreferencesKey("public_drive_testing")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val TREBLE_BOOST = intPreferencesKey("treble_boost")
        val SLEEP_TIMER_END = longPreferencesKey("sleep_timer_end")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val EXPLICIT_FILTER = booleanPreferencesKey("explicit_filter")
        val DATA_SAVER = booleanPreferencesKey("data_saver")
        val DEFAULT_SLEEP_TIMER = intPreferencesKey("default_sleep_timer")
        val LYRICS_FONT_SIZE = stringPreferencesKey("lyrics_font_size")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val DISMISSED_UPDATE_VERSION_CODE = intPreferencesKey("dismissed_update_version_code")
        val LAST_SEEN_INSTALLED_VERSION_CODE = intPreferencesKey("last_seen_installed_version_code")
        val PENDING_UPDATE_VERSION_CODE = intPreferencesKey("pending_update_version_code")
        val PENDING_UPDATE_BASELINE_INSTALL_TIME = longPreferencesKey("pending_update_baseline_install_time")
        val COMPLETED_UPDATE_VERSION_CODE = intPreferencesKey("completed_update_version_code")
        val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted")
        val TERMS_ACCEPTED_AT_MS = longPreferencesKey("terms_accepted_at_ms")
        val PLAYER_VISUAL_STYLE = stringPreferencesKey("player_visual_style")
        val SHAKE_TO_SKIP_ENABLED = booleanPreferencesKey("shake_to_skip_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            skipAuthRequested = prefs[Keys.SKIP_AUTH_REQUESTED] ?: false,
            backendBaseUrl = prefs[Keys.BACKEND_BASE_URL] ?: "",
            publicDriveTestingEnabled = prefs[Keys.PUBLIC_DRIVE_TESTING] ?: false,
            eqPreset = prefs[Keys.EQ_PRESET] ?: "Flat",
            bassBoostLevel = prefs[Keys.BASS_BOOST] ?: 0,
            trebleBoostLevel = prefs[Keys.TREBLE_BOOST] ?: 0,
            sleepTimerEndMs = prefs[Keys.SLEEP_TIMER_END] ?: 0L,
            themeMode = prefs[Keys.THEME_MODE] ?: "DARK",
            crossfadeSeconds = prefs[Keys.CROSSFADE_SECONDS] ?: 0,
            explicitFilterEnabled = prefs[Keys.EXPLICIT_FILTER] ?: false,
            dataSaverEnabled = prefs[Keys.DATA_SAVER] ?: false,
            defaultSleepTimerMinutes = prefs[Keys.DEFAULT_SLEEP_TIMER] ?: 30,
            lyricsFontSize = prefs[Keys.LYRICS_FONT_SIZE] ?: "MEDIUM",
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            dismissedUpdateVersionCode = prefs[Keys.DISMISSED_UPDATE_VERSION_CODE] ?: 0,
            lastSeenInstalledVersionCode = prefs[Keys.LAST_SEEN_INSTALLED_VERSION_CODE] ?: 0,
            pendingUpdateVersionCode = prefs[Keys.PENDING_UPDATE_VERSION_CODE] ?: 0,
            pendingUpdateBaselineInstallTimeMs = prefs[Keys.PENDING_UPDATE_BASELINE_INSTALL_TIME] ?: 0L,
            completedUpdateVersionCode = prefs[Keys.COMPLETED_UPDATE_VERSION_CODE] ?: 0,
            termsAccepted = prefs[Keys.TERMS_ACCEPTED] ?: false,
            termsAcceptedAtMs = prefs[Keys.TERMS_ACCEPTED_AT_MS] ?: 0L,
            playerVisualStyle = prefs[Keys.PLAYER_VISUAL_STYLE] ?: "COLOR_BUBBLES",
            shakeToSkipEnabled = prefs[Keys.SHAKE_TO_SKIP_ENABLED] ?: false
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setSkipAuthRequested(skipped: Boolean) {
        context.dataStore.edit { it[Keys.SKIP_AUTH_REQUESTED] = skipped }
    }

    suspend fun setBackendBaseUrl(url: String) {
        context.dataStore.edit { it[Keys.BACKEND_BASE_URL] = url.trim().trimEnd('/') }
    }

    suspend fun setPublicDriveTestingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PUBLIC_DRIVE_TESTING] = enabled }
    }

    suspend fun saveEqSettings(preset: String, bass: Int, treble: Int) {
        context.dataStore.edit {
            it[Keys.EQ_PRESET] = preset
            it[Keys.BASS_BOOST] = bass.coerceIn(0, 1000)
            it[Keys.TREBLE_BOOST] = treble.coerceIn(-1500, 1500)
        }
    }

    suspend fun setSleepTimerEndMs(endMs: Long) {
        context.dataStore.edit { it[Keys.SLEEP_TIMER_END] = endMs }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.CROSSFADE_SECONDS] = seconds.coerceIn(0, 10) }
    }

    suspend fun setExplicitFilterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EXPLICIT_FILTER] = enabled }
    }

    suspend fun setDataSaverEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DATA_SAVER] = enabled }
    }

    suspend fun setDefaultSleepTimerMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_SLEEP_TIMER] = minutes }
    }

    suspend fun setLyricsFontSize(size: String) {
        context.dataStore.edit { it[Keys.LYRICS_FONT_SIZE] = size }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
    }

    suspend fun setDismissedUpdateVersionCode(versionCode: Int) {
        context.dataStore.edit { it[Keys.DISMISSED_UPDATE_VERSION_CODE] = versionCode.coerceAtLeast(0) }
    }

    suspend fun setLastSeenInstalledVersionCode(versionCode: Int) {
        context.dataStore.edit { it[Keys.LAST_SEEN_INSTALLED_VERSION_CODE] = versionCode.coerceAtLeast(0) }
    }

    suspend fun recordUpdateDownloadStarted(targetVersionCode: Int, baselineInstallTimeMs: Long) {
        context.dataStore.edit {
            it[Keys.PENDING_UPDATE_VERSION_CODE] = targetVersionCode.coerceAtLeast(0)
            it[Keys.PENDING_UPDATE_BASELINE_INSTALL_TIME] = baselineInstallTimeMs.coerceAtLeast(0L)
        }
    }

    suspend fun markUpdateInstallCompleted(completedVersionCode: Int) {
        context.dataStore.edit {
            val prev = it[Keys.COMPLETED_UPDATE_VERSION_CODE] ?: 0
            it[Keys.COMPLETED_UPDATE_VERSION_CODE] = maxOf(prev, completedVersionCode.coerceAtLeast(0))
            it[Keys.PENDING_UPDATE_VERSION_CODE] = 0
            it[Keys.PENDING_UPDATE_BASELINE_INSTALL_TIME] = 0L
        }
    }

    suspend fun clearStaleUpdateTracking(currentInstalledCode: Int) {
        context.dataStore.edit {
            it[Keys.DISMISSED_UPDATE_VERSION_CODE] = 0
            it[Keys.COMPLETED_UPDATE_VERSION_CODE] = currentInstalledCode.coerceAtLeast(0)
            it[Keys.PENDING_UPDATE_VERSION_CODE] = 0
            it[Keys.PENDING_UPDATE_BASELINE_INSTALL_TIME] = 0L
        }
    }

    suspend fun setTermsAccepted(accepted: Boolean) {
        context.dataStore.edit {
            it[Keys.TERMS_ACCEPTED] = accepted
            it[Keys.TERMS_ACCEPTED_AT_MS] = if (accepted) System.currentTimeMillis() else 0L
        }
    }

    suspend fun setPlayerVisualStyle(styleName: String) {
        context.dataStore.edit {
            it[Keys.PLAYER_VISUAL_STYLE] = styleName
        }
    }

    suspend fun setShakeToSkipEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.SHAKE_TO_SKIP_ENABLED] = enabled
        }
    }
}
