package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.CachedCatalogDao
import com.example.data.local.CachedSongEntity
import com.example.data.local.DownloadedSongEntity
import com.example.data.local.FavouriteDao
import com.example.data.local.LocalFavouriteEntity
import com.example.data.local.LocalPlaylistDao
import com.example.data.local.LocalPlaylistEntity
import com.example.data.remote.MusicCatalogRepository
import com.example.data.remote.UserLibraryRepository
import com.example.data.remote.unwrapFirestoreException
import com.example.domain.drive.DriveLinkParser
import com.example.domain.update.GitHubReleaseResolver
import com.example.domain.model.Album
import com.example.domain.model.AppReleaseConfig
import com.example.domain.model.Artist
import com.example.domain.model.AudioQuality
import com.example.domain.model.CatalogCoverEnricher
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.PlayHistoryEntry
import com.example.domain.model.Song
import com.example.domain.model.SongSortOption
import com.example.domain.model.UiState
import com.example.domain.model.UserListeningStats
import com.example.domain.model.UserPlaylist
import com.example.domain.model.VideoPlaylist
import com.example.domain.model.VideoSong
import com.example.domain.streak.StreakAchievementEngine
import com.example.domain.streak.StreakCelebration
import com.example.service.OfflineDownloadManager
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CatalogDashboardData(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val featuredPlaylists: List<FeaturedPlaylist> = emptyList(),
    val trendingToday: List<Song> = emptyList(),
    val trendingWeek: List<Song> = emptyList(),
    val trendingMonth: List<Song> = emptyList(),
    val recentlyAdded: List<Song> = emptyList(),
    val newReleases: List<Album> = emptyList(),
    val popularAlbums: List<Album> = emptyList(),
    val genres: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val videoSongs: List<VideoSong> = emptyList(),
    val videoPlaylists: List<VideoPlaylist> = emptyList()
)

class CatalogViewModel(
    private val currentUserId: String,
    private val catalogRepository: MusicCatalogRepository,
    private val libraryRepository: UserLibraryRepository,
    private val cachedCatalogDao: CachedCatalogDao,
    private val favouriteDao: FavouriteDao,
    private val localPlaylistDao: LocalPlaylistDao,
    private val downloadManager: OfflineDownloadManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SongSortOption.RECENT)
    val sortOption: StateFlow<SongSortOption> = _sortOption.asStateFlow()

    private val _selectedGenre = MutableStateFlow<String?>(null)
    val selectedGenre: StateFlow<String?> = _selectedGenre.asStateFlow()

    private val _selectedLanguage = MutableStateFlow<String?>(null)
    val selectedLanguage: StateFlow<String?> = _selectedLanguage.asStateFlow()

    private val _extraPagedSongs = MutableStateFlow<List<Song>>(emptyList())
    private var lastPageCursor: DocumentSnapshot? = null
    private val _hasMorePages = MutableStateFlow(true)
    val hasMorePages: StateFlow<Boolean> = _hasMorePages.asStateFlow()
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _localListeningStats = MutableStateFlow(UserListeningStats(userId = currentUserId))
    private val _achievementCelebration = MutableStateFlow<StreakCelebration?>(null)
    val achievementCelebration: StateFlow<StreakCelebration?> = _achievementCelebration.asStateFlow()

    private val songsFlow = catalogRepository.observePublishedSongs(100L)
        .onEach { songs ->
            val now = System.currentTimeMillis()
            val entities = songs.map { s ->
                CachedSongEntity(
                    songId = s.id,
                    title = s.title,
                    artistId = s.artistId,
                    artistName = s.artistName,
                    albumId = s.albumId,
                    albumTitle = s.albumTitle,
                    genre = s.genre,
                    language = s.language,
                    coverImageUrl = s.coverImageUrl,
                    durationMs = s.durationMs,
                    lyrics = s.lyrics,
                    isFeatured = s.isFeatured,
                    downloadAllowed = s.downloadAllowed,
                    playbackMode = s.playbackMode,
                    publicTestFileId = s.publicTestFileId,
                    playCount = s.playCount,
                    cachedAtMs = now
                )
            }
            viewModelScope.launch { runCatching { cachedCatalogDao.upsertAll(entities) } }
        }

    private val videoBundleFlow = combine(
        catalogRepository.observePublishedVideoSongs().catch { emit(emptyList()) },
        catalogRepository.observePublishedVideoPlaylists().catch { emit(emptyList()) }
    ) { videos, videoPlaylists ->
        videos to videoPlaylists
    }

    private fun isPublicCoverUrl(url: String?): Boolean = CatalogCoverEnricher.isPublicCoverUrl(url)

    private val coreCatalogFlow = combine(
        songsFlow,
        catalogRepository.observePublishedAlbums(),
        catalogRepository.observePublishedArtists(),
        catalogRepository.observeFeaturedPlaylists(),
        _extraPagedSongs
    ) { songs, albums, artists, featuredPlaylists, extra ->
        val rawSongs = (songs + extra).distinctBy { it.id }
        val enriched = CatalogCoverEnricher.enrich(
            songs = rawSongs,
            albums = albums,
            artists = artists,
            featuredPlaylists = featuredPlaylists
        )
        val allSongs = enriched.songs
        val enrichedAlbums = enriched.albums
        val enrichedArtists = enriched.artists
        val enrichedFeaturedPlaylists = enriched.featuredPlaylists

        val sortedRecent = allSongs.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        val trendingToday = allSongs.sortedByDescending { it.playsToday }.take(10)
        val trendingWeek = allSongs.sortedByDescending { it.playsWeek }.take(10)
        val trendingMonth = allSongs.sortedByDescending { it.playsMonth }.take(10)
        val albumPlayMap = allSongs.groupBy { it.albumId ?: "" }
            .mapValues { (_, list) -> list.sumOf { it.playCount } }
        val popularAlbums = enrichedAlbums.sortedByDescending { albumPlayMap[it.id] ?: 0L }
        val newReleases = enrichedAlbums.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        val genres = allSongs.map { it.genre }.filter { it.isNotBlank() }.distinct().sorted()
        val languages = allSongs.map { it.language.trim() }.filter { it.isNotBlank() }.distinct().sorted()

        CatalogDashboardData(
            songs = allSongs,
            albums = enrichedAlbums,
            artists = enrichedArtists,
            featuredPlaylists = enrichedFeaturedPlaylists,
            trendingToday = trendingToday,
            trendingWeek = trendingWeek,
            trendingMonth = trendingMonth,
            recentlyAdded = sortedRecent,
            newReleases = newReleases,
            popularAlbums = popularAlbums,
            genres = genres,
            languages = languages
        )
    }

    val dashboardState: StateFlow<UiState<CatalogDashboardData>> = combine(
        coreCatalogFlow,
        videoBundleFlow
    ) { base, (videos, videoPlaylists) ->
        UiState.Success(
            base.copy(
                videoSongs = videos,
                videoPlaylists = videoPlaylists
            )
        ) as UiState<CatalogDashboardData>
    }.catch { error ->
        val fsError = error.unwrapFirestoreException()
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        Log.w(TAG, "Error observing music catalog", root)
        emit(UiState.Error(root.message ?: "Unable to load music catalog"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    private val _forcedAppReleaseConfig = MutableStateFlow<AppReleaseConfig?>(null)
    private val _lastReleaseCheckResult = MutableStateFlow<com.example.domain.update.GitHubReleaseCheckResult?>(null)
    val lastReleaseCheckResult: StateFlow<com.example.domain.update.GitHubReleaseCheckResult?> =
        _lastReleaseCheckResult.asStateFlow()

    val appReleaseConfig: StateFlow<AppReleaseConfig?> = combine(
        catalogRepository.observeAppReleaseConfig()
            .onStart { emit(null) }
            .retryWhen { _, attempt ->
                if (attempt < 3) {
                    delay(2_500L)
                    true
                } else {
                    false
                }
            }
            .catch { emit(null) },
        _forcedAppReleaseConfig
    ) { liveConfig, forcedConfig ->
        when {
            forcedConfig != null && forcedConfig.id == "github_release" -> forcedConfig
            forcedConfig != null && liveConfig == null -> forcedConfig
            forcedConfig == null -> liveConfig
            liveConfig == null -> null
            !liveConfig.isActive -> liveConfig
            forcedConfig.latestVersionCode > liveConfig.latestVersionCode -> forcedConfig
            else -> liveConfig
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    init {
        refreshAppReleaseConfig()
    }

    /**
     * Fetches the latest app release directly from GitHub Releases (when linked by workflow)
     * with Firestore server fallback, returning full diagnostic status for UI feedback.
     */
    fun refreshAppReleaseConfig(
        onComplete: ((com.example.domain.update.GitHubReleaseCheckResult) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val serverConfig = catalogRepository.fetchLatestAppReleaseConfig()
                ?: appReleaseConfig.value
            val checkResult = GitHubReleaseResolver.checkLatestRelease(
                baseConfig = serverConfig,
                installedVersionCode = BuildConfig.VERSION_CODE,
                installedVersionName = BuildConfig.VERSION_NAME,
                defaultReleasesRepo = BuildConfig.GITHUB_RELEASES_REPO
            )
            _lastReleaseCheckResult.value = checkResult
            if (checkResult.config != null) {
                _forcedAppReleaseConfig.value = checkResult.config
            }
            onComplete?.invoke(
                if (checkResult.config != null) checkResult
                else checkResult.copy(config = appReleaseConfig.value)
            )
        }
    }

    val cachedOfflineSongs: StateFlow<List<Song>> = cachedCatalogDao.observeCachedSongs()
        .map { list ->
            val mapped = list.map { c ->
                Song(
                    id = c.songId,
                    title = c.title,
                    artistId = c.artistId,
                    artistName = c.artistName,
                    albumId = c.albumId,
                    albumTitle = c.albumTitle,
                    genre = c.genre,
                    language = c.language,
                    coverImageUrl = c.coverImageUrl,
                    durationMs = c.durationMs,
                    lyrics = c.lyrics,
                    isPublished = true,
                    isFeatured = c.isFeatured,
                    downloadAllowed = c.downloadAllowed,
                    playbackMode = c.playbackMode,
                    publicTestFileId = c.publicTestFileId,
                    playCount = c.playCount
                )
            }
            CatalogCoverEnricher.enrichSongsOnly(mapped)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val favouriteIds: StateFlow<Set<String>> = combine(
        favouriteDao.observeFavouriteIds().map { it.toSet() },
        libraryRepository.observeFavouriteSongIds(currentUserId).map { it.toSet() }.catch { emit(emptySet()) }
    ) { localFavs, remoteFavs ->
        (localFavs + remoteFavs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val userPlaylists: StateFlow<List<UserPlaylist>> = combine(
        localPlaylistDao.observePlaylists().map { list ->
            list.map { p ->
                UserPlaylist(
                    id = p.playlistId,
                    userId = currentUserId,
                    name = p.name,
                    coverImageUrl = p.coverImageUrl,
                    songIds = if (p.songIdsCsv.isBlank()) emptyList() else p.songIdsCsv.split(",")
                )
            }
        },
        libraryRepository.observeUserPlaylists(currentUserId).catch { emit(emptyList()) },
        coreCatalogFlow.catch { emit(CatalogDashboardData()) }
    ) { localPls, remotePls, catalog ->
        val songById = catalog.songs.associateBy { it.id }
        (localPls + remotePls).distinctBy { it.id }.map { pl ->
            if (isPublicCoverUrl(pl.coverImageUrl)) {
                pl
            } else {
                val firstSongCover = pl.songIds.firstNotNullOfOrNull { id ->
                    songById[id]?.coverImageUrl?.takeIf { isPublicCoverUrl(it) }
                } ?: pl.songIds.firstNotNullOfOrNull { id ->
                    songById[id]?.coverImageUrl?.takeIf { it.isNotBlank() }
                }
                if (!firstSongCover.isNullOrBlank()) pl.copy(coverImageUrl = firstSongCover) else pl
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val playHistory: StateFlow<List<PlayHistoryEntry>> = combine(
        libraryRepository.observePlayHistory(currentUserId).catch { emit(emptyList()) },
        coreCatalogFlow.catch { emit(CatalogDashboardData()) }
    ) { history, catalog ->
        val songById = catalog.songs.associateBy { it.id }
        history.map { entry ->
            val liveSong = songById[entry.songId]
            if (liveSong != null) {
                val resolvedCover = when {
                    isPublicCoverUrl(liveSong.coverImageUrl) -> liveSong.coverImageUrl
                    isPublicCoverUrl(entry.coverImageUrl) -> entry.coverImageUrl
                    liveSong.coverImageUrl.isNotBlank() -> liveSong.coverImageUrl
                    else -> entry.coverImageUrl
                }
                entry.copy(
                    songTitle = liveSong.title.ifBlank { entry.songTitle },
                    artistName = liveSong.artistName.ifBlank { entry.artistName },
                    coverImageUrl = resolvedCover
                )
            } else {
                entry
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val downloads: StateFlow<List<DownloadedSongEntity>> = downloadManager.observeDownloads()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val listeningStats: StateFlow<UserListeningStats> = combine(
        libraryRepository.observeListeningStats(currentUserId).catch { emit(null) },
        _localListeningStats
    ) { remote, local ->
        if (remote == null) {
            local
        } else {
            val useRemote = remote.totalListenMs > local.totalListenMs ||
                remote.totalSongsPlayed > local.totalSongsPlayed ||
                remote.unlockedBadges.size > local.unlockedBadges.size ||
                (local.totalListenMs == 0L && local.totalSongsPlayed == 0 && remote.currentStreak > 0)
            if (useRemote) {
                remote.copy(
                    unlockedBadges = (remote.unlockedBadges + local.unlockedBadges).distinct(),
                    activeDays = (remote.activeDays + local.activeDays).distinct().sorted().takeLast(30)
                )
            } else {
                local.copy(
                    unlockedBadges = (remote.unlockedBadges + local.unlockedBadges).distinct(),
                    activeDays = (remote.activeDays + local.activeDays).distinct().sorted().takeLast(30),
                    longestStreak = maxOf(remote.longestStreak, local.longestStreak)
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserListeningStats(userId = currentUserId))

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: SongSortOption) {
        _sortOption.value = option
    }

    fun setSelectedGenre(genre: String?) {
        _selectedGenre.value = genre
    }

    fun setSelectedLanguage(language: String?) {
        _selectedLanguage.value = language
    }

    fun loadNextSongsPage() {
        if (_isLoadingMore.value || !_hasMorePages.value) return
        _isLoadingMore.value = true
        viewModelScope.launch {
            runCatching {
                catalogRepository.fetchPublishedSongsPage(pageSize = 25L, lastSnapshot = lastPageCursor)
            }.onSuccess { (page, cursor) ->
                if (page.isEmpty()) {
                    _hasMorePages.value = false
                } else {
                    lastPageCursor = cursor
                    _extraPagedSongs.value = (_extraPagedSongs.value + page).distinctBy { it.id }
                }
            }
            _isLoadingMore.value = false
        }
    }

    fun toggleFavourite(songId: String) {
        val isFav = favouriteIds.value.contains(songId)
        val expectedFavCount = if (isFav) (favouriteIds.value.size - 1).coerceAtLeast(0) else favouriteIds.value.size + 1
        viewModelScope.launch {
            if (isFav) {
                runCatching { favouriteDao.delete(songId) }
            } else {
                runCatching { favouriteDao.upsert(LocalFavouriteEntity(songId = songId, addedAtMs = System.currentTimeMillis())) }
            }
            if (!currentUserId.startsWith("guest")) {
                runCatching { libraryRepository.toggleFavourite(songId, isFav) }
                    .onFailure { _actionMessage.value = "Could not sync favourites." }
            }
            if (!isFav) {
                syncMilestoneBadges(playlistsCount = userPlaylists.value.size, favouritesCount = expectedFavCount)
            }
        }
    }

    fun createPlaylist(name: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val expectedPlaylistCount = userPlaylists.value.size + 1
        viewModelScope.launch {
            val resolvedId = if (!currentUserId.startsWith("guest")) {
                runCatching { libraryRepository.createPlaylist(cleanName) }
                    .getOrElse { "playlist_${System.currentTimeMillis()}" }
            } else {
                "playlist_${System.currentTimeMillis()}"
            }
            runCatching {
                localPlaylistDao.upsert(
                    LocalPlaylistEntity(
                        playlistId = resolvedId,
                        name = cleanName,
                        coverImageUrl = "",
                        songIdsCsv = "",
                        createdAtMs = System.currentTimeMillis()
                    )
                )
            }.onSuccess {
                _actionMessage.value = "Playlist \"$cleanName\" created."
                syncMilestoneBadges(playlistsCount = expectedPlaylistCount, favouritesCount = favouriteIds.value.size)
            }
        }
    }

    fun createPlaylistAndAddSong(name: String, songId: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val initialCover = (dashboardState.value as? UiState.Success)
            ?.data?.songs?.firstOrNull { it.id == songId }?.coverImageUrl.orEmpty()
        viewModelScope.launch {
            val resolvedId = if (!currentUserId.startsWith("guest")) {
                runCatching {
                    val id = libraryRepository.createPlaylist(cleanName)
                    libraryRepository.addSongToPlaylist(
                        UserPlaylist(id = id, userId = currentUserId, name = cleanName, coverImageUrl = initialCover, songIds = emptyList()),
                        songId
                    )
                    id
                }.getOrElse { "playlist_${System.currentTimeMillis()}" }
            } else {
                "playlist_${System.currentTimeMillis()}"
            }
            runCatching {
                localPlaylistDao.upsert(
                    LocalPlaylistEntity(
                        playlistId = resolvedId,
                        name = cleanName,
                        coverImageUrl = initialCover,
                        songIdsCsv = songId,
                        createdAtMs = System.currentTimeMillis()
                    )
                )
            }.onSuccess {
                _actionMessage.value = "Added to \"$cleanName\"."
            }
        }
    }

    fun renamePlaylist(playlist: UserPlaylist, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return
        viewModelScope.launch {
            runCatching {
                localPlaylistDao.upsert(
                    LocalPlaylistEntity(
                        playlistId = playlist.id,
                        name = cleanName,
                        coverImageUrl = playlist.coverImageUrl,
                        songIdsCsv = playlist.songIds.joinToString(","),
                        createdAtMs = System.currentTimeMillis()
                    )
                )
            }
            if (!currentUserId.startsWith("guest")) {
                runCatching { libraryRepository.renamePlaylist(playlist.id, cleanName) }
            }
            _actionMessage.value = "Renamed playlist to \"$cleanName\"."
        }
    }

    fun addSongToPlaylist(playlist: UserPlaylist, songId: String) {
        addSongsToPlaylist(playlist, listOf(songId))
    }

    fun addSongsToPlaylist(playlist: UserPlaylist, songIds: List<String>) {
        if (songIds.isEmpty()) return
        viewModelScope.launch {
            val updatedIds = (playlist.songIds + songIds).distinct()
            runCatching {
                localPlaylistDao.upsert(
                    LocalPlaylistEntity(
                        playlistId = playlist.id,
                        name = playlist.name,
                        coverImageUrl = playlist.coverImageUrl,
                        songIdsCsv = updatedIds.joinToString(","),
                        createdAtMs = System.currentTimeMillis()
                    )
                )
            }.onSuccess {
                val addedCount = (updatedIds.size - playlist.songIds.size).coerceAtLeast(1)
                _actionMessage.value = if (addedCount == 1) {
                    "Added to ${playlist.name}."
                } else {
                    "Added $addedCount tracks to ${playlist.name}."
                }
            }
            if (!currentUserId.startsWith("guest")) {
                runCatching { libraryRepository.addSongsToPlaylist(playlist, songIds) }
            }
        }
    }

    fun removeSongFromPlaylist(playlist: UserPlaylist, songId: String) {
        viewModelScope.launch {
            val updatedIds = playlist.songIds.filterNot { it == songId }
            runCatching {
                localPlaylistDao.upsert(
                    LocalPlaylistEntity(
                        playlistId = playlist.id,
                        name = playlist.name,
                        coverImageUrl = playlist.coverImageUrl,
                        songIdsCsv = updatedIds.joinToString(","),
                        createdAtMs = System.currentTimeMillis()
                    )
                )
            }.onSuccess {
                _actionMessage.value = "Removed from ${playlist.name}."
            }
            if (!currentUserId.startsWith("guest")) {
                runCatching { libraryRepository.removeSongFromPlaylist(playlist, songId) }
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            runCatching { localPlaylistDao.delete(playlistId) }
            if (!currentUserId.startsWith("guest")) {
                runCatching { libraryRepository.deletePlaylist(playlistId) }
            }
            _actionMessage.value = "Playlist deleted."
        }
    }

    fun clearPlayHistory() {
        viewModelScope.launch {
            runCatching { libraryRepository.clearPlayHistory(currentUserId) }
                .onSuccess { _actionMessage.value = "Listening history cleared." }
        }
    }

    fun updateNotificationPreference(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { libraryRepository.updateUserPreferences(notificationsEnabled = enabled) }
                .onSuccess { _actionMessage.value = if (enabled) "Release alerts enabled." else "Release alerts paused." }
        }
    }

    fun updatePreferredAudioQuality(quality: AudioQuality) {
        viewModelScope.launch {
            runCatching { libraryRepository.updateUserPreferences(preferredAudioQuality = quality) }
                .onSuccess { _actionMessage.value = "Audio quality set to ${quality.label} (${quality.bitrateLabel})." }
        }
    }

    fun startOrResumeDownload(
        song: Song,
        quality: AudioQuality,
        backendBaseUrl: String,
        allowPublicTestingMode: Boolean
    ) {
        val currentStats = listeningStats.value
        if (!StreakAchievementEngine.isOfflineDownloadUnlocked(currentStats)) {
            val daysDone = StreakAchievementEngine.offlineUnlockProgressDays(currentStats)
            _actionMessage.value =
                "Offline playback unlocks after a 30-day continuous streak ($daysDone/30 days completed). Songs stay privately inside Resonance."
            return
        }
        downloadManager.startOrResumeDownload(
            song = song,
            preferredQuality = quality,
            backendBaseUrl = backendBaseUrl,
            allowPublicTestingMode = allowPublicTestingMode,
            onError = { err -> _actionMessage.value = err }
        )
    }

    fun pauseDownload(songId: String) = downloadManager.pauseDownload(songId)

    fun deleteDownload(songId: String) = downloadManager.cancelAndDeleteDownload(songId)

    fun clearAllDownloads() {
        downloadManager.deleteAllDownloads()
        _actionMessage.value = "All offline downloads cleared."
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun recordListeningActivity(
        addedListenMs: Long,
        isNewSongPlay: Boolean,
        displayName: String = ""
    ) {
        val current = listeningStats.value
        val result = StreakAchievementEngine.computeUpdate(
            existing = current,
            userId = currentUserId,
            displayName = displayName,
            addedListenMs = addedListenMs,
            isNewSongPlay = isNewSongPlay,
            playlistsCount = userPlaylists.value.size,
            favouritesCount = favouriteIds.value.size
        )
        _localListeningStats.value = result.updatedStats

        val firstNewBadge = result.newlyUnlockedBadges.firstOrNull()
        if (firstNewBadge != null) {
            _achievementCelebration.value = StreakCelebration(
                title = "Achievement Unlocked!",
                subtitle = "${firstNewBadge.title} — ${firstNewBadge.description}",
                streakDays = result.updatedStats.currentStreak,
                badge = firstNewBadge
            )
        } else if (result.streakIncreasedToday) {
            val streak = result.updatedStats.currentStreak
            _achievementCelebration.value = StreakCelebration(
                title = if (streak == 1) "Daily Streak Started!" else "$streak-Day Streak Alive!",
                subtitle = if (streak == 1) {
                    "Come back tomorrow to keep your listening flame glowing."
                } else {
                    "You've listened $streak days in a row. Keep the rhythm going!"
                },
                streakDays = streak,
                badge = null
            )
        }

        if (!currentUserId.startsWith("guest")) {
            viewModelScope.launch {
                runCatching { libraryRepository.saveListeningStats(result.updatedStats) }
            }
        }
    }

    private fun syncMilestoneBadges(playlistsCount: Int, favouritesCount: Int) {
        val current = listeningStats.value
        val previouslyUnlocked = current.unlockedBadges.toSet()
        val evaluated = StreakAchievementEngine.evaluateAchievements(
            stats = current,
            playlistsCount = playlistsCount,
            favouritesCount = favouritesCount
        )
        val newlyUnlocked = evaluated
            .filter { it.isUnlocked && !previouslyUnlocked.contains(it.definition.id) }
            .map { it.definition }
        if (newlyUnlocked.isEmpty()) return

        val updated = current.copy(
            userId = currentUserId,
            unlockedBadges = (previouslyUnlocked + newlyUnlocked.map { it.id }).distinct().take(50)
        )
        _localListeningStats.value = updated
        val badge = newlyUnlocked.first()
        _achievementCelebration.value = StreakCelebration(
            title = "Achievement Unlocked!",
            subtitle = "${badge.title} — ${badge.description}",
            streakDays = StreakAchievementEngine.effectiveCurrentStreak(updated),
            badge = badge
        )
        if (!currentUserId.startsWith("guest")) {
            viewModelScope.launch {
                runCatching { libraryRepository.saveListeningStats(updated) }
            }
        }
    }

    fun dismissAchievementCelebration() {
        _achievementCelebration.value = null
    }

    fun filterAndSortSongs(songs: List<Song>): List<Song> {
        val q = _searchQuery.value.trim().lowercase()
        val genreFilter = _selectedGenre.value
        val languageFilter = _selectedLanguage.value
        val filtered = songs.filter { song ->
            val matchesGenre = genreFilter == null || song.genre.equals(genreFilter, ignoreCase = true)
            val matchesLanguage = languageFilter == null || song.language.equals(languageFilter, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                song.title.lowercase().contains(q) ||
                song.artistName.lowercase().contains(q) ||
                (song.albumTitle?.lowercase()?.contains(q) == true) ||
                song.genre.lowercase().contains(q) ||
                song.language.lowercase().contains(q)
            matchesGenre && matchesLanguage && matchesQuery
        }
        return when (_sortOption.value) {
            SongSortOption.RECENT -> filtered.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            SongSortOption.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SongSortOption.ARTIST -> filtered.sortedBy { it.artistName.lowercase() }
            SongSortOption.POPULAR -> filtered.sortedByDescending { it.playCount }
        }
    }

    private companion object {
        const val TAG = "CatalogVM"
    }
}
