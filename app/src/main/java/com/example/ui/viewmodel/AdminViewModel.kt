package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.MusicCatalogRepository
import com.example.data.remote.unwrapFirestoreException
import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.AudioQuality
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.PlaybackMode
import com.example.domain.model.Song
import com.example.domain.model.SongSource
import com.example.domain.model.UiState
import com.example.service.ReleaseNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

data class AdminDashboardStats(
    val totalSongs: Int = 0,
    val publishedSongs: Int = 0,
    val totalAlbums: Int = 0,
    val totalArtists: Int = 0,
    val registeredUsers: Int = 0,
    val totalPlays: Long = 0L,
    val mostPlayedSongs: List<Song> = emptyList()
)

data class AdminData(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val featuredPlaylists: List<FeaturedPlaylist> = emptyList(),
    val stats: AdminDashboardStats = AdminDashboardStats()
)

class AdminViewModel(
    private val catalogRepository: MusicCatalogRepository,
    private val preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val _registeredUsersCount = MutableStateFlow(0)
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    val adminState: StateFlow<UiState<AdminData>> = combine(
        catalogRepository.observeAllSongsAdmin(),
        catalogRepository.observeAllAlbumsAdmin(),
        catalogRepository.observeAllArtistsAdmin(),
        catalogRepository.observeAllFeaturedPlaylistsAdmin(),
        _registeredUsersCount
    ) { songs, albums, artists, playlists, userCount ->
        val totalPlays = songs.sumOf { it.playCount }
        val topPlayed = songs.sortedByDescending { it.playCount }.take(5)
        UiState.Success(
            AdminData(
                songs = songs,
                albums = albums,
                artists = artists,
                featuredPlaylists = playlists,
                stats = AdminDashboardStats(
                    totalSongs = songs.size,
                    publishedSongs = songs.count { it.isPublished },
                    totalAlbums = albums.size,
                    totalArtists = artists.size,
                    registeredUsers = userCount,
                    totalPlays = totalPlays,
                    mostPlayedSongs = topPlayed
                )
            )
        ) as UiState<AdminData>
    }.catch { error ->
        val fsError = error.unwrapFirestoreException()
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        Log.w(TAG, "Admin state error", root)
        emit(UiState.Error(root.message ?: "Admin access denied or unavailable"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    init {
        refreshUserCount()
    }

    fun refreshUserCount() {
        viewModelScope.launch {
            _registeredUsersCount.value = catalogRepository.getRegisteredUsersCountAdmin()
        }
    }

    fun updateStreamingSettings(backendBaseUrl: String, publicTestingEnabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.setBackendBaseUrl(backendBaseUrl)
            preferencesDataStore.setPublicDriveTestingEnabled(publicTestingEnabled)
            _statusMessage.value = "Streaming configuration saved."
        }
    }

    fun copyPickedCoverImageToAppStorage(context: Context, uri: Uri): String? {
        return runCatching {
            val mime = context.contentResolver.getType(uri)?.lowercase() ?: "image/jpeg"
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                else -> "jpg"
            }
            val coversDir = File(context.filesDir, "admin_covers").apply { mkdirs() }
            val outFile = File(coversDir, "cover_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(outFile).toString()
        }.getOrNull()
    }

    suspend fun loadExistingDriveId(songId: String): String {
        return catalogRepository.getSongSourceAdmin(songId)?.driveFileId.orEmpty()
    }

    fun saveSong(
        context: Context,
        existingSong: Song?,
        title: String,
        artist: Artist,
        album: Album?,
        genre: String,
        driveInput: String,
        lowDriveInput: String,
        mediumDriveInput: String,
        coverImageUrl: String,
        durationSeconds: Long,
        lyrics: String,
        isPublished: Boolean,
        isFeatured: Boolean,
        downloadAllowed: Boolean,
        playbackMode: PlaybackMode,
        onSaved: () -> Unit
    ) {
        if (title.isBlank()) {
            _statusMessage.value = "Song title is required."
            return
        }
        val parsedMain = DriveLinkParser.extractAndValidate(driveInput)
        if (parsedMain !is DriveLinkParser.ParseResult.Valid) {
            _statusMessage.value = (parsedMain as DriveLinkParser.ParseResult.Invalid).reason
            return
        }
        if (isPublished && coverImageUrl.isBlank()) {
            _statusMessage.value = "Every published song must have a cover image."
            return
        }

        val lowId = lowDriveInput.takeIf { it.isNotBlank() }?.let {
            (DriveLinkParser.extractAndValidate(it) as? DriveLinkParser.ParseResult.Valid)?.fileId
        }
        val medId = mediumDriveInput.takeIf { it.isNotBlank() }?.let {
            (DriveLinkParser.extractAndValidate(it) as? DriveLinkParser.ParseResult.Valid)?.fileId
        }

        val qualities = buildList {
            if (lowId != null) add(AudioQuality.LOW.raw)
            if (medId != null) add(AudioQuality.MEDIUM.raw)
            add(AudioQuality.HIGH.raw)
        }

        val songToSave = (existingSong ?: Song()).copy(
            title = title.trim(),
            artistId = artist.id,
            artistName = artist.name,
            albumId = album?.id,
            albumTitle = album?.title,
            genre = genre.ifBlank { artist.genre }.ifBlank { "Original" },
            coverImageUrl = coverImageUrl.trim(),
            durationMs = (durationSeconds * 1000L).coerceAtLeast(0L),
            lyrics = lyrics,
            isPublished = isPublished,
            isFeatured = isFeatured,
            downloadAllowed = downloadAllowed,
            playbackMode = playbackMode.raw,
            publicTestFileId = if (playbackMode == PlaybackMode.PUBLIC_TEST) parsedMain.fileId else null,
            availableQualities = qualities
        )

        val sourceToSave = SongSource(
            songId = existingSong?.id.orEmpty(),
            driveFileId = parsedMain.fileId,
            lowQualityFileId = lowId,
            mediumQualityFileId = medId,
            highQualityFileId = parsedMain.fileId
        )

        _isSaving.value = true
        viewModelScope.launch {
            runCatching { catalogRepository.saveSongWithSource(songToSave, sourceToSave) }
                .onSuccess {
                    if (isPublished && existingSong?.isPublished != true) {
                        ReleaseNotificationHelper.notifyNewRelease(
                            context = context,
                            title = "New Composition Published",
                            body = "${songToSave.title} by ${songToSave.artistName}"
                        )
                    }
                    _statusMessage.value = if (isPublished) "Song published to Resonance." else "Saved as draft."
                    onSaved()
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to save song."
                }
            _isSaving.value = false
        }
    }

    fun toggleSongPublished(song: Song) {
        viewModelScope.launch {
            runCatching { catalogRepository.setSongPublished(song, !song.isPublished) }
                .onSuccess {
                    _statusMessage.value = if (!song.isPublished) "Published \"${song.title}\"" else "Unpublished \"${song.title}\""
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun deleteSong(songId: String) {
        viewModelScope.launch {
            runCatching { catalogRepository.deleteSong(songId) }
                .onSuccess { _statusMessage.value = "Song removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun saveArtist(name: String, biography: String, photoUrl: String, genre: String) {
        if (name.isBlank()) {
            _statusMessage.value = "Artist name is required."
            return
        }
        viewModelScope.launch {
            runCatching {
                catalogRepository.saveArtist(
                    Artist(
                        name = name.trim(),
                        biography = biography.trim(),
                        photoUrl = photoUrl.trim(),
                        genre = genre.ifBlank { "Original" },
                        isPublished = true
                    )
                )
            }.onSuccess {
                _statusMessage.value = "Artist \"$name\" saved."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save artist."
            }
        }
    }

    fun saveAlbum(context: Context, title: String, artist: Artist, coverImageUrl: String, releaseDate: String, genre: String) {
        if (title.isBlank()) {
            _statusMessage.value = "Album title is required."
            return
        }
        viewModelScope.launch {
            runCatching {
                catalogRepository.saveAlbum(
                    Album(
                        title = title.trim(),
                        artistId = artist.id,
                        artistName = artist.name,
                        coverImageUrl = coverImageUrl.trim(),
                        releaseDate = releaseDate.ifBlank { "2026" },
                        genre = genre.ifBlank { artist.genre }.ifBlank { "Original" },
                        isPublished = true
                    )
                )
            }.onSuccess {
                ReleaseNotificationHelper.notifyNewRelease(
                    context = context,
                    title = "New Album Released",
                    body = "$title — ${artist.name}"
                )
                _statusMessage.value = "Album \"$title\" published."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save album."
            }
        }
    }

    fun saveFeaturedPlaylist(context: Context, name: String, description: String, coverImageUrl: String, songIds: List<String>) {
        if (name.isBlank()) {
            _statusMessage.value = "Playlist name is required."
            return
        }
        viewModelScope.launch {
            runCatching {
                catalogRepository.saveFeaturedPlaylist(
                    FeaturedPlaylist(
                        name = name.trim(),
                        description = description.trim(),
                        coverImageUrl = coverImageUrl.trim(),
                        songIds = songIds,
                        isPublished = true
                    )
                )
            }.onSuccess {
                ReleaseNotificationHelper.notifyNewRelease(
                    context = context,
                    title = "Featured Playlist Updated",
                    body = name
                )
                _statusMessage.value = "Featured playlist \"$name\" published."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save featured playlist."
            }
        }
    }

    fun deleteAlbum(albumId: String) {
        viewModelScope.launch { runCatching { catalogRepository.deleteAlbum(albumId) } }
    }

    fun deleteArtist(artistId: String) {
        viewModelScope.launch { runCatching { catalogRepository.deleteArtist(artistId) } }
    }

    fun deleteFeaturedPlaylist(playlistId: String) {
        viewModelScope.launch { runCatching { catalogRepository.deleteFeaturedPlaylist(playlistId) } }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private companion object {
        const val TAG = "AdminVM"
    }
}
