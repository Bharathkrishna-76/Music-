package com.example.domain.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val raw: String) {
    USER("USER"),
    ADMIN("ADMIN");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: USER
    }
}

enum class AudioQuality(val raw: String, val label: String, val bitrateLabel: String) {
    LOW("LOW", "Data Saver", "96 kbps"),
    MEDIUM("MEDIUM", "Balanced", "192 kbps"),
    HIGH("HIGH", "Studio Master", "320 kbps");

    companion object {
        fun fromRaw(raw: String?): AudioQuality =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: HIGH
    }
}

enum class PlaybackMode(val raw: String, val label: String) {
    BACKEND("BACKEND", "Secure Production Backend"),
    PUBLIC_TEST("PUBLIC_TEST", "Public Drive-Link Testing Mode");

    companion object {
        fun fromRaw(raw: String?): PlaybackMode =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: BACKEND
    }
}

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = UserRole.USER.raw,
    val notificationsEnabled: Boolean = true,
    val preferredAudioQuality: String = AudioQuality.HIGH.raw,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Artist(
    @DocumentId val id: String = "",
    val name: String = "",
    val biography: String = "",
    val photoUrl: String = "",
    val genre: String = "",
    @get:PropertyName("isPublished")
    @field:PropertyName("isPublished")
    val isPublished: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Album(
    @DocumentId val id: String = "",
    val title: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val coverImageUrl: String = "",
    val releaseDate: String = "",
    val genre: String = "",
    @get:PropertyName("isPublished")
    @field:PropertyName("isPublished")
    val isPublished: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Song(
    @DocumentId val id: String = "",
    val title: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val albumId: String? = null,
    val albumTitle: String? = null,
    val genre: String = "",
    val language: String = "",
    val coverImageUrl: String = "",
    val durationMs: Long = 0L,
    val lyrics: String = "",
    @get:PropertyName("isPublished")
    @field:PropertyName("isPublished")
    val isPublished: Boolean = false,
    @get:PropertyName("isFeatured")
    @field:PropertyName("isFeatured")
    val isFeatured: Boolean = false,
    val downloadAllowed: Boolean = true,
    val playbackMode: String = PlaybackMode.BACKEND.raw,
    val publicTestFileId: String? = null,
    val availableQualities: List<String> = listOf(AudioQuality.HIGH.raw),
    val playCount: Long = 0L,
    val playsToday: Long = 0L,
    val playsWeek: Long = 0L,
    val playsMonth: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class SongSource(
    @DocumentId val id: String = "",
    val songId: String = "",
    val driveFileId: String = "",
    val lowQualityFileId: String? = null,
    val mediumQualityFileId: String? = null,
    val highQualityFileId: String? = null,
    val backendEndpointPath: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FeaturedPlaylist(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val coverImageUrl: String = "",
    val songIds: List<String> = emptyList(),
    @get:PropertyName("isPublished")
    @field:PropertyName("isPublished")
    val isPublished: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class VideoSong(
    @DocumentId val id: String = "",
    val title: String = "",
    val artistName: String = "",
    val youtubeUrl: String = "",
    val youtubeVideoId: String = "",
    val thumbnailUrl: String = "",
    val genre: String = "",
    val language: String = "",
    val playlistId: String? = null,
    val playlistName: String? = null,
    @get:PropertyName("isPublished")
    @field:PropertyName("isPublished")
    val isPublished: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class VideoPlaylist(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val thumbnailUrl: String = "",
    val videoIds: List<String> = emptyList(),
    @get:PropertyName("isPublished")
    @field:PropertyName("isPublished")
    val isPublished: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class UserPlaylist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val coverImageUrl: String = "",
    val songIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PlayHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val songId: String = "",
    val songTitle: String = "",
    val artistName: String = "",
    val coverImageUrl: String = "",
    @ServerTimestamp val lastPlayedAt: Timestamp? = null,
    val lastPositionMs: Long = 0L
)

@IgnoreExtraProperties
data class FavouritesDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val songIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PlayEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val songId: String = "",
    @ServerTimestamp val playedAt: Timestamp? = null,
    val durationMs: Long = 0L,
    val dayKey: String = "",
    val songTitle: String = "",
    val artistName: String = "",
    val userDisplayName: String = ""
)

@IgnoreExtraProperties
data class UserListeningStats(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastActiveDate: String = "",
    val totalListenMs: Long = 0L,
    val todayListenMs: Long = 0L,
    val todayDate: String = "",
    val totalSongsPlayed: Int = 0,
    val activeDays: List<String> = emptyList(),
    val unlockedBadges: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AppReleaseConfig(
    @DocumentId val id: String = "release",
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0.0",
    val downloadUrl: String = "",
    val screenshotUrl: String = "",
    val releaseNotes: String = "",
    @get:PropertyName("isMandatory")
    @field:PropertyName("isMandatory")
    val isMandatory: Boolean = false,
    @get:PropertyName("isActive")
    @field:PropertyName("isActive")
    val isActive: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class LyricLine(
    val timestampMs: Long?,
    val text: String
)

enum class SongSortOption(val label: String) {
    RECENT("Recently Added"),
    TITLE("Title A-Z"),
    ARTIST("Artist"),
    POPULAR("Most Played")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
