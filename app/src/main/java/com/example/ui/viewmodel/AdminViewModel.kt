package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.MusicCatalogRepository
import com.example.data.remote.unwrapFirestoreException
import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.AudioQuality
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.PlayEvent
import com.example.domain.model.PlaybackMode
import com.example.domain.model.Song
import com.example.domain.model.SongSource
import com.example.domain.model.UiState
import com.example.domain.model.UserListeningStats
import com.example.domain.model.UserProfile
import com.example.domain.streak.StreakAchievementEngine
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

data class DailyWatchPoint(
    val dayKey: String,
    val label: String,
    val watchMinutes: Int,
    val playCount: Int,
    val activeUsers: Int,
    val isToday: Boolean
)

data class TrendingSongMetric(
    val song: Song,
    val playsToday: Long,
    val playsWeek: Long,
    val totalPlays: Long,
    val watchMs: Long
)

data class GenreAnalyticsItem(
    val genre: String,
    val trackCount: Int,
    val totalPlays: Long,
    val shareFraction: Float
)

data class AdminAnalyticsData(
    val todayWatchMs: Long = 0L,
    val weekWatchMs: Long = 0L,
    val totalWatchMs: Long = 0L,
    val activeUsersToday: Int = 0,
    val activeUsersWeek: Int = 0,
    val totalRegisteredUsers: Int = 0,
    val totalPlaysAllTime: Long = 0L,
    val avgWatchMsPerActiveUser: Long = 0L,
    val highestStreak: Int = 0,
    val avgStreak: Float = 0f,
    val dailyWatchTrend: List<DailyWatchPoint> = emptyList(),
    val trendingToday: List<TrendingSongMetric> = emptyList(),
    val trendingWeek: List<TrendingSongMetric> = emptyList(),
    val trendingAllTime: List<TrendingSongMetric> = emptyList(),
    val recentActivity: List<PlayEvent> = emptyList(),
    val topListeners: List<UserListeningStats> = emptyList(),
    val genreBreakdown: List<GenreAnalyticsItem> = emptyList(),
    val publishedTracksCount: Int = 0,
    val draftTracksCount: Int = 0,
    val offlineEnabledTracksCount: Int = 0
)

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
    val stats: AdminDashboardStats = AdminDashboardStats(),
    val analytics: AdminAnalyticsData = AdminAnalyticsData()
)

data class BatchTrackDraft(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String = "",
    val driveInput: String = "",
    val durationSeconds: Long = 180L
)

class AdminViewModel(
    private val catalogRepository: MusicCatalogRepository
) : ViewModel() {

    private val _registeredUsersCount = MutableStateFlow(0)
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _batchUploadProgress = MutableStateFlow<String?>(null)
    val batchUploadProgress: StateFlow<String?> = _batchUploadProgress.asStateFlow()

    private val catalogGroupFlow = combine(
        catalogRepository.observeAllSongsAdmin(),
        catalogRepository.observeAllAlbumsAdmin(),
        catalogRepository.observeAllArtistsAdmin(),
        catalogRepository.observeAllFeaturedPlaylistsAdmin()
    ) { songs, albums, artists, playlists ->
        CatalogBundle(songs, albums, artists, playlists)
    }

    private val analyticsGroupFlow = combine(
        catalogRepository.observeRecentPlayEventsAdmin(500L).catch { emit(emptyList()) },
        catalogRepository.observeAllListeningStatsAdmin().catch { emit(emptyList()) },
        catalogRepository.observeAllUsersAdmin().catch { emit(emptyList()) },
        _registeredUsersCount
    ) { playEvents, listeningStats, users, fallbackUserCount ->
        AnalyticsBundle(playEvents, listeningStats, users, fallbackUserCount)
    }

    val adminState: StateFlow<UiState<AdminData>> = combine(
        catalogGroupFlow,
        analyticsGroupFlow
    ) { catalog, rawAnalytics ->
        val songs = catalog.songs
        val albums = catalog.albums
        val artists = catalog.artists
        val playlists = catalog.playlists
        val analytics = computeAnalytics(
            songs = songs,
            playEvents = rawAnalytics.playEvents,
            listeningStats = rawAnalytics.listeningStats,
            users = rawAnalytics.users,
            fallbackUserCount = rawAnalytics.fallbackUserCount
        )
        val totalPlays = maxOf(songs.sumOf { it.playCount }, analytics.totalPlaysAllTime)
        val topPlayed = analytics.trendingAllTime.take(5).map { it.song }.ifEmpty {
            songs.sortedByDescending { it.playCount }.take(5)
        }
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
                    registeredUsers = analytics.totalRegisteredUsers,
                    totalPlays = totalPlays,
                    mostPlayedSongs = topPlayed
                ),
                analytics = analytics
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

    private data class CatalogBundle(
        val songs: List<Song>,
        val albums: List<Album>,
        val artists: List<Artist>,
        val playlists: List<FeaturedPlaylist>
    )

    private data class AnalyticsBundle(
        val playEvents: List<PlayEvent>,
        val listeningStats: List<UserListeningStats>,
        val users: List<UserProfile>,
        val fallbackUserCount: Int
    )

    private fun computeAnalytics(
        songs: List<Song>,
        playEvents: List<PlayEvent>,
        listeningStats: List<UserListeningStats>,
        users: List<UserProfile>,
        fallbackUserCount: Int
    ): AdminAnalyticsData {
        val nowMs = System.currentTimeMillis()
        val todayKey = StreakAchievementEngine.dateKeyForMillis(nowMs)
        val yesterdayKey = StreakAchievementEngine.yesterdayKeyForMillis(nowMs)
        val weekSlots = StreakAchievementEngine.last7DaySlots(emptyList(), nowMs)
        val weekDayKeys = weekSlots.map { it.dayKey }.toSet()

        val userNamesById = users.associate { u ->
            (u.uid.ifBlank { u.id }) to u.displayName.ifBlank { u.email.substringBefore("@") }
        }

        // Normalize dayKey on each playEvent using explicit dayKey or playedAt timestamp
        fun resolveDayKey(ev: PlayEvent): String {
            if (ev.dayKey.isNotBlank()) return ev.dayKey
            val ms = ev.playedAt?.toDate()?.time ?: return ""
            return StreakAchievementEngine.dateKeyForMillis(ms)
        }

        val eventsByDay = playEvents.groupBy { resolveDayKey(it) }

        val dailyTrend = weekSlots.map { slot ->
            val dayEvents = eventsByDay[slot.dayKey].orEmpty()
            val eventWatchMs = dayEvents.sumOf { it.durationMs.coerceAtLeast(0L) }
            val statsTodayMs = if (slot.isToday) {
                listeningStats.sumOf { StreakAchievementEngine.effectiveTodayListenMs(it, todayKey) }
            } else {
                0L
            }
            val combinedWatchMs = maxOf(eventWatchMs, statsTodayMs)
            val activeFromEvents = dayEvents.map { it.userId }.filter { it.isNotBlank() }.toSet()
            val activeFromStats = listeningStats
                .filter { it.activeDays.contains(slot.dayKey) || (slot.isToday && it.todayDate == todayKey) }
                .map { it.userId.ifBlank { it.id } }
                .toSet()
            val playStarts = dayEvents.count { it.durationMs == 0L }.let { starts ->
                if (starts > 0) starts else dayEvents.size
            }
            DailyWatchPoint(
                dayKey = slot.dayKey,
                label = slot.shortLabel,
                watchMinutes = (combinedWatchMs / 60_000L).toInt(),
                playCount = playStarts,
                activeUsers = (activeFromEvents + activeFromStats).size,
                isToday = slot.isToday
            )
        }

        val todayWatchMs = maxOf(
            eventsByDay[todayKey].orEmpty().sumOf { it.durationMs.coerceAtLeast(0L) },
            listeningStats.sumOf { StreakAchievementEngine.effectiveTodayListenMs(it, todayKey) }
        )
        val weekWatchMs = maxOf(
            playEvents.filter { resolveDayKey(it) in weekDayKeys }.sumOf { it.durationMs.coerceAtLeast(0L) },
            todayWatchMs
        )
        val totalWatchMs = maxOf(
            listeningStats.sumOf { it.totalListenMs.coerceAtLeast(0L) },
            weekWatchMs
        )

        val activeTodayIds = buildSet {
            eventsByDay[todayKey].orEmpty().forEach { if (it.userId.isNotBlank()) add(it.userId) }
            listeningStats.forEach { st ->
                if (st.todayDate == todayKey || st.lastActiveDate == todayKey || st.activeDays.contains(todayKey)) {
                    add(st.userId.ifBlank { st.id })
                }
            }
        }

        val activeWeekIds = buildSet {
            playEvents.filter { resolveDayKey(it) in weekDayKeys }.forEach {
                if (it.userId.isNotBlank()) add(it.userId)
            }
            listeningStats.forEach { st ->
                if (st.activeDays.any { it in weekDayKeys } || st.lastActiveDate in weekDayKeys) {
                    add(st.userId.ifBlank { st.id })
                }
            }
        }

        val registeredCount = maxOf(users.size, fallbackUserCount, listeningStats.size)

        val effectiveStreaks = listeningStats.map {
            StreakAchievementEngine.effectiveCurrentStreak(it, todayKey, yesterdayKey)
        }
        val highestStreak = maxOf(
            listeningStats.maxOfOrNull { it.longestStreak } ?: 0,
            effectiveStreaks.maxOrNull() ?: 0
        )
        val activeStreaks = effectiveStreaks.filter { it > 0 }
        val avgStreak = if (activeStreaks.isEmpty()) 0f else activeStreaks.sum().toFloat() / activeStreaks.size

        // Aggregate per-song live metrics combining stored song counters + live playEvents
        val songTodayEvents = mutableMapOf<String, Long>()
        val songWeekEvents = mutableMapOf<String, Long>()
        val songAllEvents = mutableMapOf<String, Long>()
        val songWatchMs = mutableMapOf<String, Long>()

        playEvents.forEach { ev ->
            if (ev.songId.isBlank()) return@forEach
            val dk = resolveDayKey(ev)
            val isPlayStart = ev.durationMs == 0L
            if (isPlayStart) {
                songAllEvents[ev.songId] = (songAllEvents[ev.songId] ?: 0L) + 1L
                if (dk == todayKey) {
                    songTodayEvents[ev.songId] = (songTodayEvents[ev.songId] ?: 0L) + 1L
                }
                if (dk in weekDayKeys) {
                    songWeekEvents[ev.songId] = (songWeekEvents[ev.songId] ?: 0L) + 1L
                }
            }
            if (ev.durationMs > 0L) {
                songWatchMs[ev.songId] = (songWatchMs[ev.songId] ?: 0L) + ev.durationMs
            }
        }

        val songMetrics = songs.map { song ->
            val pToday = maxOf(song.playsToday, songTodayEvents[song.id] ?: 0L)
            val pWeek = maxOf(song.playsWeek, songWeekEvents[song.id] ?: 0L, pToday)
            val pAll = maxOf(song.playCount, songAllEvents[song.id] ?: 0L, pWeek)
            TrendingSongMetric(
                song = song,
                playsToday = pToday,
                playsWeek = pWeek,
                totalPlays = pAll,
                watchMs = songWatchMs[song.id] ?: 0L
            )
        }

        val trendingToday = songMetrics
            .sortedWith(compareByDescending<TrendingSongMetric> { it.playsToday }.thenByDescending { it.watchMs }.thenByDescending { it.totalPlays })
            .take(8)
        val trendingWeek = songMetrics
            .sortedWith(compareByDescending<TrendingSongMetric> { it.playsWeek }.thenByDescending { it.watchMs }.thenByDescending { it.totalPlays })
            .take(8)
        val trendingAllTime = songMetrics
            .sortedWith(compareByDescending<TrendingSongMetric> { it.totalPlays }.thenByDescending { it.watchMs })
            .take(8)

        val totalPlaysAllTime = maxOf(
            songMetrics.sumOf { it.totalPlays },
            listeningStats.sumOf { it.totalSongsPlayed.toLong() }
        )

        val avgWatchMsPerActive = if (activeWeekIds.isNotEmpty()) {
            weekWatchMs / activeWeekIds.size
        } else if (listeningStats.isNotEmpty()) {
            totalWatchMs / listeningStats.size
        } else {
            0L
        }

        val songsById = songs.associateBy { it.id }
        val enrichedRecentActivity = playEvents
            .sortedByDescending { it.playedAt?.seconds ?: 0L }
            .take(15)
            .map { ev ->
                val matchedSong = songsById[ev.songId]
                ev.copy(
                    songTitle = ev.songTitle.ifBlank { matchedSong?.title ?: "Original Track" },
                    artistName = ev.artistName.ifBlank { matchedSong?.artistName ?: "Resonance" },
                    userDisplayName = ev.userDisplayName.ifBlank { userNamesById[ev.userId] ?: "Listener" }
                )
            }

        val topListeners = listeningStats
            .map { st ->
                val uid = st.userId.ifBlank { st.id }
                st.copy(
                    displayName = st.displayName.ifBlank { userNamesById[uid] ?: "Listener" }
                )
            }
            .sortedWith(
                compareByDescending<UserListeningStats> {
                    StreakAchievementEngine.effectiveCurrentStreak(it, todayKey, yesterdayKey)
                }.thenByDescending { it.totalListenMs }
            )
            .take(10)

        val genreGroups = songs.groupBy { it.genre.ifBlank { "Original" } }
        val maxGenreCount = genreGroups.values.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        val genreBreakdown = genreGroups.map { (genre, list) ->
            val genrePlays = list.sumOf { s -> maxOf(s.playCount, songAllEvents[s.id] ?: 0L) }
            GenreAnalyticsItem(
                genre = genre,
                trackCount = list.size,
                totalPlays = genrePlays,
                shareFraction = (list.size.toFloat() / maxGenreCount.toFloat()).coerceIn(0.08f, 1f)
            )
        }.sortedWith(compareByDescending<GenreAnalyticsItem> { it.totalPlays }.thenByDescending { it.trackCount })
            .take(6)

        return AdminAnalyticsData(
            todayWatchMs = todayWatchMs,
            weekWatchMs = weekWatchMs,
            totalWatchMs = totalWatchMs,
            activeUsersToday = activeTodayIds.size,
            activeUsersWeek = activeWeekIds.size,
            totalRegisteredUsers = registeredCount,
            totalPlaysAllTime = totalPlaysAllTime,
            avgWatchMsPerActiveUser = avgWatchMsPerActive,
            highestStreak = highestStreak,
            avgStreak = avgStreak,
            dailyWatchTrend = dailyTrend,
            trendingToday = trendingToday,
            trendingWeek = trendingWeek,
            trendingAllTime = trendingAllTime,
            recentActivity = enrichedRecentActivity,
            topListeners = topListeners,
            genreBreakdown = genreBreakdown,
            publishedTracksCount = songs.count { it.isPublished },
            draftTracksCount = songs.count { !it.isPublished },
            offlineEnabledTracksCount = songs.count { it.downloadAllowed }
        )
    }

    init {
        refreshUserCount()
    }

    fun refreshUserCount() {
        viewModelScope.launch {
            _registeredUsersCount.value = catalogRepository.getRegisteredUsersCountAdmin()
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
        coverImageUrl: String,
        durationSeconds: Long,
        lyrics: String,
        isPublished: Boolean,
        isFeatured: Boolean,
        downloadAllowed: Boolean,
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

        val resolvedCover = coverImageUrl.trim().ifBlank { album?.coverImageUrl?.trim().orEmpty() }

        val songToSave = (existingSong ?: Song()).copy(
            title = title.trim(),
            artistId = artist.id,
            artistName = artist.name,
            albumId = album?.id,
            albumTitle = album?.title,
            genre = genre.ifBlank { artist.genre }.ifBlank { "Original" },
            coverImageUrl = resolvedCover,
            durationMs = (durationSeconds * 1000L).coerceAtLeast(0L),
            lyrics = lyrics,
            isPublished = isPublished,
            isFeatured = isFeatured,
            downloadAllowed = downloadAllowed,
            playbackMode = PlaybackMode.PUBLIC_TEST.raw,
            publicTestFileId = parsedMain.fileId,
            availableQualities = listOf(AudioQuality.HIGH.raw)
        )

        val sourceToSave = SongSource(
            songId = existingSong?.id.orEmpty(),
            driveFileId = parsedMain.fileId,
            highQualityFileId = parsedMain.fileId
        )

        _isSaving.value = true
        viewModelScope.launch {
            runCatching { catalogRepository.saveSongWithSource(songToSave, sourceToSave) }
                .onSuccess { savedSongId ->
                    if (isPublished && existingSong?.isPublished != true) {
                        ReleaseNotificationHelper.notifyNewRelease(
                            context = context,
                            title = "New Composition Published",
                            body = "${songToSave.title} by ${songToSave.artistName}",
                            songId = savedSongId
                        )
                    }
                    _statusMessage.value = if (isPublished) {
                        "\"${songToSave.title}\" published live."
                    } else {
                        "\"${songToSave.title}\" saved as draft."
                    }
                    onSaved()
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to save song."
                }
            _isSaving.value = false
        }
    }

    fun saveSongGroup(
        context: Context,
        drafts: List<BatchTrackDraft>,
        artist: Artist,
        existingAlbum: Album?,
        newAlbumTitle: String?,
        targetPlaylist: FeaturedPlaylist?,
        genre: String,
        sharedCoverUrl: String,
        isPublished: Boolean,
        downloadAllowed: Boolean,
        onCompleted: () -> Unit
    ) {
        val validEntries = drafts.mapNotNull { draft ->
            val parsed = DriveLinkParser.extractAndValidate(draft.driveInput)
            if (draft.title.isNotBlank() && parsed is DriveLinkParser.ParseResult.Valid) {
                draft to parsed.fileId
            } else {
                null
            }
        }
        if (validEntries.isEmpty()) {
            _statusMessage.value = "Add at least one valid track title and Google Drive link."
            return
        }

        _isSaving.value = true
        _batchUploadProgress.value = "Preparing ${validEntries.size} tracks..."

        viewModelScope.launch {
            runCatching {
                val resolvedGenre = genre.ifBlank { artist.genre }.ifBlank { "Original" }
                val cleanCover = sharedCoverUrl.trim()

                // Optionally auto-create a brand new album for this song group
                val resolvedAlbum: Album? = if (!newAlbumTitle.isNullOrBlank()) {
                    _batchUploadProgress.value = "Creating album \"${newAlbumTitle.trim()}\"..."
                    val newAlbum = Album(
                        title = newAlbumTitle.trim(),
                        artistId = artist.id,
                        artistName = artist.name,
                        coverImageUrl = cleanCover,
                        releaseDate = "2026",
                        genre = resolvedGenre,
                        isPublished = true
                    )
                    val albumId = catalogRepository.saveAlbum(newAlbum)
                    newAlbum.copy(id = albumId)
                } else {
                    existingAlbum
                }

                val coverForTracks = cleanCover.ifBlank { resolvedAlbum?.coverImageUrl?.trim().orEmpty() }
                val uploadedSongIds = mutableListOf<String>()

                validEntries.forEachIndexed { index, (draft, driveFileId) ->
                    _batchUploadProgress.value = "Uploading ${index + 1} of ${validEntries.size}: ${draft.title.trim()}..."
                    val song = Song(
                        title = draft.title.trim(),
                        artistId = artist.id,
                        artistName = artist.name,
                        albumId = resolvedAlbum?.id,
                        albumTitle = resolvedAlbum?.title,
                        genre = resolvedGenre,
                        coverImageUrl = coverForTracks,
                        durationMs = (draft.durationSeconds * 1000L).coerceAtLeast(0L),
                        isPublished = isPublished,
                        downloadAllowed = downloadAllowed,
                        playbackMode = PlaybackMode.PUBLIC_TEST.raw,
                        publicTestFileId = driveFileId,
                        availableQualities = listOf(AudioQuality.HIGH.raw)
                    )
                    val source = SongSource(
                        driveFileId = driveFileId,
                        highQualityFileId = driveFileId
                    )
                    val savedId = catalogRepository.saveSongWithSource(song, source)
                    uploadedSongIds.add(savedId)
                }

                // Optionally append all uploaded tracks to the selected Featured Playlist
                if (targetPlaylist != null && uploadedSongIds.isNotEmpty()) {
                    _batchUploadProgress.value = "Updating playlist \"${targetPlaylist.name}\"..."
                    val mergedIds = (targetPlaylist.songIds + uploadedSongIds).distinct()
                    catalogRepository.saveFeaturedPlaylist(targetPlaylist.copy(songIds = mergedIds))
                }

                val groupLabel = resolvedAlbum?.title
                    ?: targetPlaylist?.name
                    ?: artist.name

                if (isPublished) {
                    ReleaseNotificationHelper.notifyGroupUpload(
                        context = context,
                        groupLabel = groupLabel,
                        trackCount = uploadedSongIds.size
                    )
                }

                _statusMessage.value = "Uploaded ${uploadedSongIds.size} tracks to $groupLabel."
                onCompleted()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Group upload failed."
            }
            _batchUploadProgress.value = null
            _isSaving.value = false
        }
    }

    fun toggleSongPublished(song: Song) {
        viewModelScope.launch {
            runCatching { catalogRepository.setSongPublished(song, !song.isPublished) }
                .onSuccess {
                    _statusMessage.value = if (!song.isPublished) "Published \"${song.title}\"" else "Moved \"${song.title}\" to drafts"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun deleteSong(songId: String) {
        viewModelScope.launch {
            runCatching { catalogRepository.deleteSong(songId) }
                .onSuccess { _statusMessage.value = "Track removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun saveArtist(
        name: String,
        biography: String,
        photoUrl: String,
        genre: String,
        existingArtist: Artist? = null,
        onSaved: (Artist) -> Unit = {}
    ) {
        if (name.isBlank()) {
            _statusMessage.value = "Artist name is required."
            return
        }
        val artistToSave = (existingArtist ?: Artist()).copy(
            name = name.trim(),
            biography = biography.trim(),
            photoUrl = photoUrl.trim(),
            genre = genre.ifBlank { "Original" },
            isPublished = true
        )
        _isSaving.value = true
        viewModelScope.launch {
            runCatching { catalogRepository.saveArtist(artistToSave) }
                .onSuccess { savedId ->
                    _statusMessage.value = "Artist \"${artistToSave.name}\" saved."
                    onSaved(artistToSave.copy(id = savedId))
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to save artist."
                }
            _isSaving.value = false
        }
    }

    fun saveAlbum(
        context: Context,
        title: String,
        artist: Artist,
        coverImageUrl: String,
        releaseDate: String,
        genre: String,
        existingAlbum: Album? = null,
        onSaved: () -> Unit = {}
    ) {
        if (title.isBlank()) {
            _statusMessage.value = "Album title is required."
            return
        }
        val albumToSave = (existingAlbum ?: Album()).copy(
            title = title.trim(),
            artistId = artist.id,
            artistName = artist.name,
            coverImageUrl = coverImageUrl.trim(),
            releaseDate = releaseDate.ifBlank { "2026" },
            genre = genre.ifBlank { artist.genre }.ifBlank { "Original" },
            isPublished = true
        )
        _isSaving.value = true
        viewModelScope.launch {
            runCatching { catalogRepository.saveAlbum(albumToSave) }
                .onSuccess {
                    if (existingAlbum == null) {
                        ReleaseNotificationHelper.notifyNewRelease(
                            context = context,
                            title = "New Album Released",
                            body = "${albumToSave.title} — ${artist.name}"
                        )
                    }
                    _statusMessage.value = "Album \"${albumToSave.title}\" saved."
                    onSaved()
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to save album."
                }
            _isSaving.value = false
        }
    }

    fun saveFeaturedPlaylist(
        context: Context,
        name: String,
        description: String,
        coverImageUrl: String,
        songIds: List<String>,
        existingPlaylist: FeaturedPlaylist? = null,
        onSaved: () -> Unit = {}
    ) {
        if (name.isBlank()) {
            _statusMessage.value = "Playlist name is required."
            return
        }
        val playlistToSave = (existingPlaylist ?: FeaturedPlaylist()).copy(
            name = name.trim(),
            description = description.trim(),
            coverImageUrl = coverImageUrl.trim(),
            songIds = songIds,
            isPublished = true
        )
        _isSaving.value = true
        viewModelScope.launch {
            runCatching { catalogRepository.saveFeaturedPlaylist(playlistToSave) }
                .onSuccess {
                    if (existingPlaylist == null) {
                        ReleaseNotificationHelper.notifyNewRelease(
                            context = context,
                            title = "Featured Playlist Updated",
                            body = playlistToSave.name
                        )
                    }
                    _statusMessage.value = "Playlist \"${playlistToSave.name}\" saved."
                    onSaved()
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to save featured playlist."
                }
            _isSaving.value = false
        }
    }

    fun deleteAlbum(albumId: String) {
        viewModelScope.launch {
            runCatching { catalogRepository.deleteAlbum(albumId) }
                .onSuccess { _statusMessage.value = "Album removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun deleteArtist(artistId: String) {
        viewModelScope.launch {
            runCatching { catalogRepository.deleteArtist(artistId) }
                .onSuccess { _statusMessage.value = "Artist removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun deleteFeaturedPlaylist(playlistId: String) {
        viewModelScope.launch {
            runCatching { catalogRepository.deleteFeaturedPlaylist(playlistId) }
                .onSuccess { _statusMessage.value = "Playlist removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private companion object {
        const val TAG = "AdminVM"
    }
}
