package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AudioMetadataUtil
import com.example.data.remote.CompressedImageResult
import com.example.data.remote.DriveApkUploadResult
import com.example.data.remote.DriveAudioUploadResult
import com.example.data.remote.DriveAuthResult
import com.example.data.remote.DriveCoverUploadResult
import com.example.data.remote.GoogleDriveAuthManager
import com.example.data.remote.GoogleDriveUploadService
import com.example.data.remote.MusicCatalogRepository
import com.example.data.remote.unwrapFirestoreException
import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.Album
import com.example.domain.model.AppReleaseConfig
import com.example.domain.model.Artist
import com.example.domain.model.AudioQuality
import com.example.domain.model.CatalogCoverEnricher
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.PlayEvent
import com.example.domain.model.PlaybackMode
import com.example.domain.model.Song
import com.example.domain.model.SongSource
import com.example.domain.model.UiState
import com.example.domain.model.UserListeningStats
import com.example.domain.model.UserProfile
import com.example.domain.model.VideoPlaylist
import com.example.domain.model.VideoSong
import com.example.domain.streak.StreakAchievementEngine
import com.example.domain.update.AppUpdateChecker
import com.example.domain.youtube.YouTubeLinkParser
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
import kotlin.math.roundToInt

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

data class AdminUserRecord(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String? = null,
    val role: String = "USER",
    val isActiveToday: Boolean = false,
    val isActiveWeek: Boolean = false,
    val lastActiveMs: Long = 0L,
    val joinedAtMs: Long = 0L,
    val totalListenMs: Long = 0L,
    val todayListenMs: Long = 0L,
    val totalSongsPlayed: Int = 0,
    val currentStreak: Int = 0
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
    val allUsers: List<AdminUserRecord> = emptyList(),
    val activeUsersList: List<AdminUserRecord> = emptyList(),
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
    val videoSongs: List<VideoSong> = emptyList(),
    val videoPlaylists: List<VideoPlaylist> = emptyList(),
    val stats: AdminDashboardStats = AdminDashboardStats(),
    val analytics: AdminAnalyticsData = AdminAnalyticsData()
)

sealed interface DriveUploadUiState {
    data object Idle : DriveUploadUiState
    data class InProgress(val label: String, val progress: Float? = null) : DriveUploadUiState
    data class Success(val message: String) : DriveUploadUiState
    data class Error(val message: String) : DriveUploadUiState
}

data class BatchTrackDraft(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String = "",
    val driveInput: String = "",
    val durationSeconds: Long = 180L,
    val localAudioUri: Uri? = null,
    val localFileName: String? = null
)

class AdminViewModel(
    private val catalogRepository: MusicCatalogRepository,
    private val driveUploadService: GoogleDriveUploadService = GoogleDriveUploadService()
) : ViewModel() {

    private val _registeredUsersCount = MutableStateFlow(0)
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _batchUploadProgress = MutableStateFlow<String?>(null)
    val batchUploadProgress: StateFlow<String?> = _batchUploadProgress.asStateFlow()

    private val _batchUploadFraction = MutableStateFlow<Float?>(null)
    val batchUploadFraction: StateFlow<Float?> = _batchUploadFraction.asStateFlow()

    private val _coverUploadState = MutableStateFlow<DriveUploadUiState>(DriveUploadUiState.Idle)
    val coverUploadState: StateFlow<DriveUploadUiState> = _coverUploadState.asStateFlow()

    private val _audioUploadState = MutableStateFlow<DriveUploadUiState>(DriveUploadUiState.Idle)
    val audioUploadState: StateFlow<DriveUploadUiState> = _audioUploadState.asStateFlow()

    private val _apkUploadState = MutableStateFlow<DriveUploadUiState>(DriveUploadUiState.Idle)
    val apkUploadState: StateFlow<DriveUploadUiState> = _apkUploadState.asStateFlow()

    private val _pendingDriveConsent = MutableStateFlow<IntentSender?>(null)
    val pendingDriveConsent: StateFlow<IntentSender?> = _pendingDriveConsent.asStateFlow()

    private var pendingDriveAction: (suspend (String) -> Unit)? = null
    private var pendingDriveCancelCallback: ((String) -> Unit)? = null

    val appReleaseConfig: StateFlow<AppReleaseConfig?> = catalogRepository.observeAppReleaseConfig()
        .catch { emit(null) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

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

    private val videoGroupFlow = combine(
        catalogRepository.observeAllVideoSongsAdmin().catch { emit(emptyList()) },
        catalogRepository.observeAllVideoPlaylistsAdmin().catch { emit(emptyList()) }
    ) { videos, videoPlaylists ->
        videos to videoPlaylists
    }

    val adminState: StateFlow<UiState<AdminData>> = combine(
        catalogGroupFlow,
        analyticsGroupFlow,
        videoGroupFlow
    ) { catalog, rawAnalytics, videoBundle ->
        val enriched = CatalogCoverEnricher.enrich(
            songs = catalog.songs,
            albums = catalog.albums,
            artists = catalog.artists,
            featuredPlaylists = catalog.playlists
        )
        val songs = enriched.songs
        val albums = enriched.albums
        val artists = enriched.artists
        val playlists = enriched.featuredPlaylists
        val (videoSongs, videoPlaylists) = videoBundle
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
                videoSongs = videoSongs,
                videoPlaylists = videoPlaylists,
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
                    val key = st.userId.ifBlank { st.id }
                    if (key.isNotBlank()) add(key)
                }
            }
            users.forEach { u ->
                val updatedMs = u.updatedAt?.toDate()?.time ?: u.createdAt?.toDate()?.time ?: 0L
                if (updatedMs > 0L && StreakAchievementEngine.dateKeyForMillis(updatedMs) == todayKey) {
                    val key = u.uid.ifBlank { u.id }
                    if (key.isNotBlank()) add(key)
                }
            }
        }

        val activeWeekIds = buildSet {
            addAll(activeTodayIds)
            playEvents.filter { resolveDayKey(it) in weekDayKeys }.forEach {
                if (it.userId.isNotBlank()) add(it.userId)
            }
            listeningStats.forEach { st ->
                if (st.activeDays.any { it in weekDayKeys } || st.lastActiveDate in weekDayKeys) {
                    val key = st.userId.ifBlank { st.id }
                    if (key.isNotBlank()) add(key)
                }
            }
            users.forEach { u ->
                val updatedMs = u.updatedAt?.toDate()?.time ?: u.createdAt?.toDate()?.time ?: 0L
                if (updatedMs > 0L && StreakAchievementEngine.dateKeyForMillis(updatedMs) in weekDayKeys) {
                    val key = u.uid.ifBlank { u.id }
                    if (key.isNotBlank()) add(key)
                }
            }
        }

        val statsByUid = listeningStats.associateBy { it.userId.ifBlank { it.id } }
        val latestEventMsByUid = playEvents
            .filter { it.userId.isNotBlank() }
            .groupBy { it.userId }
            .mapValues { (_, evs) -> evs.maxOfOrNull { it.playedAt?.toDate()?.time ?: 0L } ?: 0L }

        val profilesByUid = users.associateBy { it.uid.ifBlank { it.id } }
        val allKnownUids = (profilesByUid.keys + statsByUid.keys + latestEventMsByUid.keys)
            .filter { it.isNotBlank() && !it.startsWith("guest") }

        val allUsersDirectory = allKnownUids.map { uid ->
            val profile = profilesByUid[uid]
            val st = statsByUid[uid]
            val latestEventMs = latestEventMsByUid[uid] ?: 0L
            val profileUpdatedMs = profile?.updatedAt?.toDate()?.time ?: 0L
            val profileCreatedMs = profile?.createdAt?.toDate()?.time ?: 0L
            val statsUpdatedMs = st?.updatedAt?.toDate()?.time ?: 0L
            val lastActiveMs = maxOf(latestEventMs, profileUpdatedMs, statsUpdatedMs, profileCreatedMs)
            val isToday = uid in activeTodayIds
            val isWeek = isToday || uid in activeWeekIds
            val resolvedName = profile?.displayName?.takeIf { it.isNotBlank() }
                ?: st?.displayName?.takeIf { it.isNotBlank() }
                ?: profile?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "Resonance Listener"
            AdminUserRecord(
                uid = uid,
                displayName = resolvedName,
                email = profile?.email.orEmpty(),
                photoUrl = profile?.photoUrl?.takeIf { it.isNotBlank() },
                role = profile?.role?.ifBlank { "USER" } ?: "USER",
                isActiveToday = isToday,
                isActiveWeek = isWeek,
                lastActiveMs = lastActiveMs,
                joinedAtMs = profileCreatedMs,
                totalListenMs = st?.totalListenMs ?: 0L,
                todayListenMs = if (st != null) StreakAchievementEngine.effectiveTodayListenMs(st, todayKey) else 0L,
                totalSongsPlayed = st?.totalSongsPlayed ?: 0,
                currentStreak = if (st != null) StreakAchievementEngine.effectiveCurrentStreak(st, todayKey, yesterdayKey) else 0
            )
        }.sortedWith(
            compareByDescending<AdminUserRecord> { it.isActiveToday }
                .thenByDescending { it.isActiveWeek }
                .thenByDescending { it.lastActiveMs }
                .thenBy { it.displayName.lowercase() }
        )

        val activeUsersList = allUsersDirectory.filter { it.isActiveToday || it.isActiveWeek }
        val registeredCount = maxOf(allUsersDirectory.size, users.size, fallbackUserCount)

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
            allUsers = allUsersDirectory,
            activeUsersList = activeUsersList,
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

    fun resetUploadStates() {
        _coverUploadState.value = DriveUploadUiState.Idle
        _audioUploadState.value = DriveUploadUiState.Idle
    }

    /**
     * Executes [action] with a valid Google Drive OAuth2 access token. If user consent is required,
     * emits [pendingDriveConsent] and automatically resumes [action] once consent completes.
     */
    private fun runWithDriveToken(
        context: Context,
        onError: (String) -> Unit,
        action: suspend (accessToken: String) -> Unit
    ) {
        viewModelScope.launch {
            val cached = driveUploadService.getValidCachedToken()
            if (!cached.isNullOrBlank()) {
                action(cached)
                return@launch
            }
            when (val auth = GoogleDriveAuthManager.requestAccessToken(context)) {
                is DriveAuthResult.Authorized -> {
                    driveUploadService.cacheAccessToken(auth.accessToken)
                    action(auth.accessToken)
                }
                is DriveAuthResult.NeedsUserConsent -> {
                    pendingDriveAction = action
                    pendingDriveCancelCallback = onError
                    _pendingDriveConsent.value = auth.intentSender
                }
                is DriveAuthResult.Failed -> {
                    onError(auth.message)
                }
            }
        }
    }

    fun onDriveConsentResult(context: Context, resultOk: Boolean, data: Intent?) {
        _pendingDriveConsent.value = null
        val action = pendingDriveAction
        val cancelCb = pendingDriveCancelCallback
        pendingDriveAction = null
        pendingDriveCancelCallback = null

        if (!resultOk || data == null) {
            cancelCb?.invoke("Google Drive authorization was cancelled.")
            return
        }

        when (val result = GoogleDriveAuthManager.extractTokenFromConsentResult(context, data)) {
            is DriveAuthResult.Authorized -> {
                driveUploadService.cacheAccessToken(result.accessToken)
                if (action != null) {
                    viewModelScope.launch { action(result.accessToken) }
                }
            }
            is DriveAuthResult.Failed -> {
                cancelCb?.invoke(result.message)
            }
            is DriveAuthResult.NeedsUserConsent -> {
                cancelCb?.invoke("Additional Google Drive confirmation is required. Please try again.")
            }
        }
    }

    fun clearPendingDriveConsent() {
        _pendingDriveConsent.value = null
    }

    /**
     * Uploads already-cropped & compressed JPEG bytes directly to Google Drive so temporary
     * Android Photo Picker URI permissions never expire across OAuth consent screens.
     */
    fun uploadPreCompressedCoverToDrive(
        context: Context,
        compressed: CompressedImageResult,
        labelPrefix: String = "cover",
        onUploaded: (DriveCoverUploadResult) -> Unit
    ) {
        _coverUploadState.value = DriveUploadUiState.InProgress("Uploading cropped artwork to Google Drive...")
        runWithDriveToken(
            context = context,
            onError = { msg ->
                _coverUploadState.value = DriveUploadUiState.Error(msg)
                _statusMessage.value = msg
            }
        ) { token ->
            runCatching {
                driveUploadService.uploadCompressedCoverBytes(
                    accessToken = token,
                    compressed = compressed,
                    labelPrefix = labelPrefix
                )
            }.onSuccess { result ->
                _coverUploadState.value = DriveUploadUiState.Success(result.savingsLabel)
                onUploaded(result)
            }.onFailure { err ->
                val message = err.localizedMessage ?: "Failed to upload cropped cover image to Drive."
                _coverUploadState.value = DriveUploadUiState.Error(message)
                _statusMessage.value = message
            }
        }
    }

    /**
     * Automatically compresses the selected image (<= 1024px, EXIF-corrected JPEG) and uploads it
     * directly to the admin's Google Drive ("Resonance Studio/Covers") with public reader access.
     * Returns a public HTTPS URL that displays reliably on every listener phone.
     */
    fun uploadCoverImageToDrive(
        context: Context,
        imageUri: Uri,
        labelPrefix: String = "cover",
        onUploaded: (DriveCoverUploadResult) -> Unit
    ) {
        _coverUploadState.value = DriveUploadUiState.InProgress("Compressing & uploading image to Google Drive...")
        runWithDriveToken(
            context = context,
            onError = { msg ->
                _coverUploadState.value = DriveUploadUiState.Error(msg)
                _statusMessage.value = msg
            }
        ) { token ->
            runCatching {
                driveUploadService.uploadCompressedCoverImage(
                    context = context.applicationContext,
                    accessToken = token,
                    imageUri = imageUri,
                    labelPrefix = labelPrefix
                )
            }.onSuccess { result ->
                _coverUploadState.value = DriveUploadUiState.Success(result.savingsLabel)
                onUploaded(result)
            }.onFailure { err ->
                val message = err.localizedMessage ?: "Failed to compress and upload cover image to Drive."
                _coverUploadState.value = DriveUploadUiState.Error(message)
                _statusMessage.value = message
            }
        }
    }

    /**
     * Directly uploads a picked device audio file to the admin's Google Drive ("Resonance Studio/Audio")
     * using resumable chunked upload with live progress and automatic public reader sharing.
     */
    fun uploadAudioFileToDrive(
        context: Context,
        audioUri: Uri,
        onUploaded: (DriveAudioUploadResult) -> Unit
    ) {
        _audioUploadState.value = DriveUploadUiState.InProgress("Preparing audio upload to Google Drive...", 0.02f)
        runWithDriveToken(
            context = context,
            onError = { msg ->
                _audioUploadState.value = DriveUploadUiState.Error(msg)
                _statusMessage.value = msg
            }
        ) { token ->
            runCatching {
                driveUploadService.uploadAudioFile(
                    context = context.applicationContext,
                    accessToken = token,
                    audioUri = audioUri,
                    onProgress = { fraction ->
                        val pct = (fraction * 100f).roundToInt().coerceIn(0, 100)
                        _audioUploadState.value = DriveUploadUiState.InProgress(
                            label = "Uploading audio to Google Drive... $pct%",
                            progress = fraction
                        )
                    }
                )
            }.onSuccess { result ->
                _audioUploadState.value = DriveUploadUiState.Success(
                    "Uploaded \"${result.fileName}\" to Drive • Ready to stream on all phones"
                )
                onUploaded(result)
            }.onFailure { err ->
                val message = err.localizedMessage ?: "Failed to upload audio file to Google Drive."
                _audioUploadState.value = DriveUploadUiState.Error(message)
                _statusMessage.value = message
            }
        }
    }

    /**
     * Inspects multiple device audio files picked via SAF so they can be queued in BatchSongUploadSheet
     * with auto-detected titles and real durations before uploading to Drive.
     */
    fun inspectLocalAudioFiles(
        context: Context,
        uris: List<Uri>,
        onInspected: (List<BatchTrackDraft>) -> Unit
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val drafts = mutableListOf<BatchTrackDraft>()
            var skippedCount = 0
            for (uri in uris) {
                runCatching {
                    AudioMetadataUtil.inspectAudioUri(context.applicationContext, uri)
                }.onSuccess { meta ->
                    drafts.add(
                        BatchTrackDraft(
                            title = meta.suggestedTitle,
                            driveInput = "",
                            durationSeconds = meta.durationSeconds,
                            localAudioUri = uri,
                            localFileName = meta.displayName
                        )
                    )
                }.onFailure {
                    skippedCount++
                }
            }
            if (skippedCount > 0) {
                _statusMessage.value = "$skippedCount file(s) skipped (unsupported audio format or over 250 MB)."
            }
            if (drafts.isNotEmpty()) {
                onInspected(drafts)
            }
        }
    }

    private fun sanitizePublicCoverUrl(rawUrl: String): Pair<String?, String?> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return "" to null
        if (DriveLinkParser.isLocalDeviceUri(trimmed)) {
            return null to "Local phone image paths won't show on other mobiles. Tap 'Choose Cover Art' to auto-compress & upload to Google Drive."
        }
        val normalized = DriveLinkParser.normalizeImageUrl(trimmed)
        if (normalized.isNullOrBlank()) {
            return null to "Cover image must be a valid HTTPS URL or uploaded to Google Drive."
        }
        return normalized to null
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
        language: String = "",
        driveInput: String,
        coverImageUrl: String,
        durationSeconds: Long,
        lyrics: String,
        isPublished: Boolean,
        isFeatured: Boolean,
        downloadAllowed: Boolean,
        selectedPlaylistIds: Collection<String> = emptyList(),
        allFeaturedPlaylists: List<FeaturedPlaylist> = emptyList(),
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

        val (sanitizedSongCover, coverErr) = sanitizePublicCoverUrl(coverImageUrl)
        if (coverErr != null) {
            _statusMessage.value = coverErr
            return
        }
        val albumFallbackCover = album?.coverImageUrl
            ?.takeUnless { DriveLinkParser.isLocalDeviceUri(it) }
            ?.let { DriveLinkParser.normalizeImageUrl(it) }
            .orEmpty()
        val artistFallbackCover = artist.photoUrl
            .takeUnless { DriveLinkParser.isLocalDeviceUri(it) }
            ?.let { DriveLinkParser.normalizeImageUrl(it) }
            .orEmpty()
        val resolvedCover = sanitizedSongCover.orEmpty()
            .ifBlank { albumFallbackCover }
            .ifBlank { artistFallbackCover }

        val songToSave = (existingSong ?: Song()).copy(
            title = title.trim(),
            artistId = artist.id,
            artistName = artist.name,
            albumId = album?.id,
            albumTitle = album?.title,
            genre = genre.ifBlank { artist.genre }.ifBlank { "Original" },
            language = language.trim().take(40),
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
            runCatching {
                val savedSongId = catalogRepository.saveSongWithSource(songToSave, sourceToSave)
                // Sync Featured Playlist assignments if playlists were provided
                if (allFeaturedPlaylists.isNotEmpty()) {
                    val targetSet = selectedPlaylistIds.toSet()
                    allFeaturedPlaylists.forEach { fp ->
                        val currentlyContains = fp.songIds.contains(savedSongId)
                        val shouldContain = targetSet.contains(fp.id)
                        if (shouldContain && !currentlyContains) {
                            val plCover = fp.coverImageUrl.ifBlank { resolvedCover }
                            catalogRepository.saveFeaturedPlaylist(
                                fp.copy(
                                    coverImageUrl = plCover,
                                    songIds = (fp.songIds + savedSongId).distinct()
                                )
                            )
                        } else if (!shouldContain && currentlyContains && existingSong != null) {
                            catalogRepository.saveFeaturedPlaylist(
                                fp.copy(songIds = fp.songIds.filterNot { it == savedSongId })
                            )
                        }
                    }
                }
                savedSongId
            }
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
        newAlbumReleaseDate: String = "2026",
        targetPlaylist: FeaturedPlaylist?,
        newPlaylistName: String? = null,
        genre: String,
        language: String = "",
        sharedCoverUrl: String,
        isPublished: Boolean,
        downloadAllowed: Boolean,
        onCompleted: () -> Unit
    ) {
        val candidateDrafts = drafts.filter { draft ->
            draft.title.isNotBlank() && (
                draft.localAudioUri != null ||
                    DriveLinkParser.extractAndValidate(draft.driveInput) is DriveLinkParser.ParseResult.Valid
                )
        }
        if (candidateDrafts.isEmpty()) {
            _statusMessage.value = "Pick at least one audio file or enter a valid title and Google Drive link."
            return
        }

        val (sanitizedSharedCover, coverErr) = sanitizePublicCoverUrl(sharedCoverUrl)
        if (coverErr != null) {
            _statusMessage.value = coverErr
            return
        }
        val cleanCover = sanitizedSharedCover.orEmpty()

        val needsDriveUpload = candidateDrafts.any {
            it.localAudioUri != null &&
                DriveLinkParser.extractAndValidate(it.driveInput) !is DriveLinkParser.ParseResult.Valid
        }

        val executePublish: suspend (accessToken: String?) -> Unit = { accessToken ->
            _isSaving.value = true
            _batchUploadProgress.value = "Preparing ${candidateDrafts.size} track(s)..."
            _batchUploadFraction.value = 0f

            runCatching {
                val resolvedGenre = genre.ifBlank { artist.genre }.ifBlank { "Original" }
                val resolvedLanguage = language.trim().take(40)

                // Step 1: Upload any local device audio files directly to Google Drive first
                val resolvedEntries = mutableListOf<Pair<BatchTrackDraft, String>>()
                val totalCount = candidateDrafts.size
                candidateDrafts.forEachIndexed { idx, draft ->
                    val existingParsed = DriveLinkParser.extractAndValidate(draft.driveInput)
                    if (existingParsed is DriveLinkParser.ParseResult.Valid) {
                        resolvedEntries.add(draft to existingParsed.fileId)
                    } else if (draft.localAudioUri != null) {
                        val token = accessToken
                            ?: throw IllegalStateException("Google Drive authorization is required to upload audio files.")
                        val uploaded = driveUploadService.uploadAudioFile(
                            context = context.applicationContext,
                            accessToken = token,
                            audioUri = draft.localAudioUri,
                            onProgress = { fileFrac ->
                                val pct = (fileFrac * 100f).roundToInt().coerceIn(0, 100)
                                _batchUploadProgress.value =
                                    "Uploading ${idx + 1}/$totalCount to Drive: ${draft.title.trim()} ($pct%)"
                                _batchUploadFraction.value = ((idx + fileFrac) / totalCount.toFloat()).coerceIn(0f, 0.92f)
                            }
                        )
                        val updatedDraft = draft.copy(
                            driveInput = uploaded.fileId,
                            durationSeconds = if (draft.durationSeconds > 0L) draft.durationSeconds else uploaded.durationSeconds
                        )
                        resolvedEntries.add(updatedDraft to uploaded.fileId)
                    }
                }

                // Step 2: Optionally auto-create a brand new album for this song group
                val resolvedAlbum: Album? = if (!newAlbumTitle.isNullOrBlank()) {
                    _batchUploadProgress.value = "Creating album \"${newAlbumTitle.trim()}\"..."
                    val newAlbum = Album(
                        title = newAlbumTitle.trim(),
                        artistId = artist.id,
                        artistName = artist.name,
                        coverImageUrl = cleanCover,
                        releaseDate = newAlbumReleaseDate.trim().ifBlank { "2026" },
                        genre = resolvedGenre,
                        isPublished = true
                    )
                    val albumId = catalogRepository.saveAlbum(newAlbum)
                    newAlbum.copy(id = albumId)
                } else {
                    existingAlbum
                }

                val albumFallbackCover = resolvedAlbum?.coverImageUrl
                    ?.takeUnless { DriveLinkParser.isLocalDeviceUri(it) }
                    ?.let { DriveLinkParser.normalizeImageUrl(it) }
                    .orEmpty()
                val artistFallbackCover = artist.photoUrl
                    .takeUnless { DriveLinkParser.isLocalDeviceUri(it) }
                    ?.let { DriveLinkParser.normalizeImageUrl(it) }
                    .orEmpty()
                val coverForTracks = cleanCover
                    .ifBlank { albumFallbackCover }
                    .ifBlank { artistFallbackCover }
                val uploadedSongIds = mutableListOf<String>()

                resolvedEntries.forEachIndexed { index, (draft, driveFileId) ->
                    _batchUploadProgress.value = "Publishing ${index + 1} of ${resolvedEntries.size}: ${draft.title.trim()}..."
                    _batchUploadFraction.value = 0.92f + (0.08f * ((index + 1).toFloat() / resolvedEntries.size.toFloat()))
                    val song = Song(
                        title = draft.title.trim(),
                        artistId = artist.id,
                        artistName = artist.name,
                        albumId = resolvedAlbum?.id,
                        albumTitle = resolvedAlbum?.title,
                        genre = resolvedGenre,
                        language = resolvedLanguage,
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

                // Step 3: Optionally create a new Featured Playlist or append to an existing Featured Playlist
                var resolvedPlaylistName: String? = null
                if (!newPlaylistName.isNullOrBlank() && uploadedSongIds.isNotEmpty()) {
                    _batchUploadProgress.value = "Creating playlist \"${newPlaylistName.trim()}\"..."
                    val newFp = FeaturedPlaylist(
                        name = newPlaylistName.trim(),
                        description = if (resolvedLanguage.isNotBlank()) "$resolvedLanguage • $resolvedGenre mix" else "$resolvedGenre collection",
                        coverImageUrl = coverForTracks,
                        songIds = uploadedSongIds,
                        isPublished = true
                    )
                    catalogRepository.saveFeaturedPlaylist(newFp)
                    resolvedPlaylistName = newFp.name
                } else if (targetPlaylist != null && uploadedSongIds.isNotEmpty()) {
                    _batchUploadProgress.value = "Updating playlist \"${targetPlaylist.name}\"..."
                    val mergedIds = (targetPlaylist.songIds + uploadedSongIds).distinct()
                    val updatedCover = targetPlaylist.coverImageUrl.ifBlank { coverForTracks }
                    catalogRepository.saveFeaturedPlaylist(
                        targetPlaylist.copy(
                            coverImageUrl = updatedCover,
                            songIds = mergedIds
                        )
                    )
                    resolvedPlaylistName = targetPlaylist.name
                }

                val groupLabel = resolvedAlbum?.title
                    ?: resolvedPlaylistName
                    ?: artist.name

                if (isPublished) {
                    ReleaseNotificationHelper.notifyGroupUpload(
                        context = context,
                        groupLabel = groupLabel,
                        trackCount = uploadedSongIds.size
                    )
                }

                _statusMessage.value = "Uploaded ${uploadedSongIds.size} track(s) to $groupLabel."
                onCompleted()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Group upload failed."
            }
            _batchUploadProgress.value = null
            _batchUploadFraction.value = null
            _isSaving.value = false
        }

        if (needsDriveUpload) {
            runWithDriveToken(
                context = context,
                onError = { msg -> _statusMessage.value = msg }
            ) { token ->
                executePublish(token)
            }
        } else {
            viewModelScope.launch { executePublish(null) }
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
        val (sanitizedPhoto, photoErr) = sanitizePublicCoverUrl(photoUrl)
        if (photoErr != null) {
            _statusMessage.value = photoErr
            return
        }
        val artistToSave = (existingArtist ?: Artist()).copy(
            name = name.trim(),
            biography = biography.trim(),
            photoUrl = sanitizedPhoto.orEmpty(),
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
        onSaved: (Album) -> Unit = {}
    ) {
        if (title.isBlank()) {
            _statusMessage.value = "Album title is required."
            return
        }
        val (sanitizedCover, coverErr) = sanitizePublicCoverUrl(coverImageUrl)
        if (coverErr != null) {
            _statusMessage.value = coverErr
            return
        }
        val albumToSave = (existingAlbum ?: Album()).copy(
            title = title.trim(),
            artistId = artist.id,
            artistName = artist.name,
            coverImageUrl = sanitizedCover.orEmpty(),
            releaseDate = releaseDate.ifBlank { "2026" },
            genre = genre.ifBlank { artist.genre }.ifBlank { "Original" },
            isPublished = true
        )
        _isSaving.value = true
        viewModelScope.launch {
            runCatching { catalogRepository.saveAlbum(albumToSave) }
                .onSuccess { savedId ->
                    if (existingAlbum == null) {
                        ReleaseNotificationHelper.notifyNewRelease(
                            context = context,
                            title = "New Album Released",
                            body = "${albumToSave.title} — ${artist.name}"
                        )
                    }
                    _statusMessage.value = "Album \"${albumToSave.title}\" saved."
                    onSaved(albumToSave.copy(id = savedId))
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
        onSaved: (FeaturedPlaylist) -> Unit = {}
    ) {
        if (name.isBlank()) {
            _statusMessage.value = "Playlist name is required."
            return
        }
        val (sanitizedCover, coverErr) = sanitizePublicCoverUrl(coverImageUrl)
        if (coverErr != null) {
            _statusMessage.value = coverErr
            return
        }
        val playlistToSave = (existingPlaylist ?: FeaturedPlaylist()).copy(
            name = name.trim(),
            description = description.trim(),
            coverImageUrl = sanitizedCover.orEmpty(),
            songIds = songIds,
            isPublished = true
        )
        _isSaving.value = true
        viewModelScope.launch {
            runCatching { catalogRepository.saveFeaturedPlaylist(playlistToSave) }
                .onSuccess { savedId ->
                    if (existingPlaylist == null) {
                        ReleaseNotificationHelper.notifyNewRelease(
                            context = context,
                            title = "Featured Playlist Updated",
                            body = playlistToSave.name
                        )
                    }
                    _statusMessage.value = "Playlist \"${playlistToSave.name}\" saved."
                    onSaved(playlistToSave.copy(id = savedId))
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

    fun saveVideoSong(
        context: Context,
        existingVideo: VideoSong?,
        youtubeInput: String,
        title: String,
        artistName: String,
        genre: String,
        language: String,
        customThumbnailUrl: String,
        selectedPlaylist: VideoPlaylist?,
        allVideoPlaylists: List<VideoPlaylist>,
        isPublished: Boolean,
        onSaved: () -> Unit
    ) {
        val parsed = YouTubeLinkParser.extractAndValidate(youtubeInput)
        if (parsed !is YouTubeLinkParser.ParseResult.Valid) {
            _statusMessage.value = (parsed as YouTubeLinkParser.ParseResult.Invalid).reason
            return
        }
        if (title.isBlank()) {
            _statusMessage.value = "Video title is required."
            return
        }
        val cleanArtist = artistName.trim().ifBlank { "Resonance Channel" }
        val resolvedThumbnail = customThumbnailUrl.trim()
            .takeIf { it.startsWith("https://") || it.startsWith("http://") }
            ?: parsed.thumbnailUrl

        val videoToSave = (existingVideo ?: VideoSong()).copy(
            title = title.trim().take(160),
            artistName = cleanArtist.take(120),
            youtubeUrl = parsed.canonicalUrl,
            youtubeVideoId = parsed.videoId,
            thumbnailUrl = resolvedThumbnail,
            genre = genre.trim().ifBlank { "Music Video" }.take(60),
            language = language.trim().take(40),
            playlistId = selectedPlaylist?.id?.takeIf { it.isNotBlank() },
            playlistName = selectedPlaylist?.name?.takeIf { it.isNotBlank() },
            isPublished = isPublished
        )

        _isSaving.value = true
        viewModelScope.launch {
            runCatching {
                val savedId = catalogRepository.saveVideoSong(videoToSave)
                // Sync video playlist membership (add to selected, remove from previous if changed)
                val previousPlaylistId = existingVideo?.playlistId
                if (selectedPlaylist != null && selectedPlaylist.id.isNotBlank()) {
                    val freshTarget = allVideoPlaylists.firstOrNull { it.id == selectedPlaylist.id } ?: selectedPlaylist
                    val updatedIds = (freshTarget.videoIds + savedId).distinct()
                    val updatedThumb = freshTarget.thumbnailUrl.ifBlank { resolvedThumbnail }
                    if (updatedIds != freshTarget.videoIds || updatedThumb != freshTarget.thumbnailUrl) {
                        catalogRepository.saveVideoPlaylist(
                            freshTarget.copy(videoIds = updatedIds, thumbnailUrl = updatedThumb)
                        )
                    }
                }
                if (!previousPlaylistId.isNullOrBlank() && previousPlaylistId != selectedPlaylist?.id) {
                    val prev = allVideoPlaylists.firstOrNull { it.id == previousPlaylistId }
                    if (prev != null && prev.videoIds.contains(savedId)) {
                        catalogRepository.saveVideoPlaylist(
                            prev.copy(videoIds = prev.videoIds.filterNot { it == savedId })
                        )
                    }
                }
                savedId
            }.onSuccess {
                if (isPublished && existingVideo?.isPublished != true) {
                    ReleaseNotificationHelper.notifyNewRelease(
                        context = context,
                        title = "New Video Song",
                        body = "${videoToSave.title} — ${videoToSave.artistName}"
                    )
                }
                _statusMessage.value = if (isPublished) {
                    "Video \"${videoToSave.title}\" published live."
                } else {
                    "Video \"${videoToSave.title}\" saved as draft."
                }
                onSaved()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save video song."
            }
            _isSaving.value = false
        }
    }

    fun toggleVideoSongPublished(video: VideoSong) {
        viewModelScope.launch {
            runCatching { catalogRepository.setVideoSongPublished(video, !video.isPublished) }
                .onSuccess {
                    _statusMessage.value = if (!video.isPublished) "Published \"${video.title}\"" else "Moved \"${video.title}\" to drafts"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun deleteVideoSong(videoId: String) {
        viewModelScope.launch {
            runCatching { catalogRepository.deleteVideoSong(videoId) }
                .onSuccess { _statusMessage.value = "Video song removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun saveVideoPlaylist(
        name: String,
        description: String,
        thumbnailUrl: String,
        videoIds: List<String>,
        existingPlaylist: VideoPlaylist? = null,
        onSaved: (VideoPlaylist) -> Unit = {}
    ) {
        if (name.isBlank()) {
            _statusMessage.value = "Video playlist name is required."
            return
        }
        val cleanThumb = thumbnailUrl.trim()
            .takeIf { it.isBlank() || it.startsWith("https://") || it.startsWith("http://") }
            .orEmpty()
        val playlistToSave = (existingPlaylist ?: VideoPlaylist()).copy(
            name = name.trim().take(120),
            description = description.trim().take(500),
            thumbnailUrl = cleanThumb,
            videoIds = videoIds.distinct(),
            isPublished = true
        )
        _isSaving.value = true
        viewModelScope.launch {
            runCatching { catalogRepository.saveVideoPlaylist(playlistToSave) }
                .onSuccess { savedId ->
                    _statusMessage.value = "Video playlist \"${playlistToSave.name}\" saved."
                    onSaved(playlistToSave.copy(id = savedId))
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to save video playlist."
                }
            _isSaving.value = false
        }
    }

    fun deleteVideoPlaylist(playlistId: String) {
        viewModelScope.launch {
            runCatching { catalogRepository.deleteVideoPlaylist(playlistId) }
                .onSuccess { _statusMessage.value = "Video playlist removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun saveAppReleaseConfig(
        latestVersionCode: Int,
        latestVersionName: String,
        downloadUrl: String,
        releaseNotes: String,
        isMandatory: Boolean,
        isActive: Boolean,
        screenshotUrl: String = "",
        onSaved: () -> Unit = {}
    ) {
        if (latestVersionCode < 1) {
            _statusMessage.value = "Version code must be 1 or greater."
            return
        }
        val cleanName = latestVersionName.trim()
        if (cleanName.isBlank()) {
            _statusMessage.value = "Version name is required (e.g. 1.6.2)."
            return
        }
        val normalizedUrl = AppUpdateChecker.resolveDirectDownloadUrl(downloadUrl)
        if (isActive && normalizedUrl == null) {
            _statusMessage.value = "Enter a valid https:// update link (Drive, GitHub Release, or Store URL)."
            return
        }
        val rawScreenshot = screenshotUrl.trim()
        val normalizedScreenshot = if (rawScreenshot.isBlank()) {
            ""
        } else {
            val resolved = DriveLinkParser.normalizeImageUrl(rawScreenshot)
            if (resolved == null || (!resolved.startsWith("https://") && !resolved.startsWith("http://"))) {
                _statusMessage.value = "Screenshot link must be a valid https:// image or Google Drive URL."
                return
            }
            resolved.take(1000)
        }

        val config = AppReleaseConfig(
            id = "release",
            latestVersionCode = latestVersionCode,
            latestVersionName = cleanName.take(40),
            downloadUrl = normalizedUrl ?: downloadUrl.trim().take(1000),
            screenshotUrl = normalizedScreenshot,
            releaseNotes = releaseNotes.trim().take(2000),
            isMandatory = isMandatory,
            isActive = isActive
        )

        _isSaving.value = true
        viewModelScope.launch {
            runCatching { catalogRepository.saveAppReleaseConfig(config) }
                .onSuccess {
                    _statusMessage.value = if (isActive) {
                        "App update v$cleanName (Build $latestVersionCode) published! Older installs will auto-prompt on launch."
                    } else {
                        "App update prompt paused (inactive)."
                    }
                    onSaved()
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to save app update configuration."
                }
            _isSaving.value = false
        }
    }

    fun uploadApkReleaseToDrive(
        context: Context,
        apkUri: Uri,
        onUploaded: (DriveApkUploadResult) -> Unit
    ) {
        _apkUploadState.value = DriveUploadUiState.InProgress("Preparing APK upload to Google Drive...", 0.02f)
        runWithDriveToken(
            context = context,
            onError = { msg ->
                _apkUploadState.value = DriveUploadUiState.Error(msg)
                _statusMessage.value = msg
            }
        ) { token ->
            runCatching {
                driveUploadService.uploadApkReleaseFile(
                    context = context.applicationContext,
                    accessToken = token,
                    apkUri = apkUri,
                    onProgress = { fraction ->
                        val pct = (fraction * 100f).roundToInt().coerceIn(0, 100)
                        _apkUploadState.value = DriveUploadUiState.InProgress(
                            label = "Uploading APK to Google Drive... $pct%",
                            progress = fraction
                        )
                    }
                )
            }.onSuccess { result ->
                val sizeMb = if (result.sizeBytes > 0L) {
                    String.format(java.util.Locale.US, " (%.1f MB)", result.sizeBytes / (1024f * 1024f))
                } else ""
                _apkUploadState.value = DriveUploadUiState.Success(
                    "Uploaded \"${result.fileName}\"$sizeMb to Drive • Public link ready"
                )
                onUploaded(result)
            }.onFailure { err ->
                val message = err.localizedMessage ?: "Failed to upload APK to Google Drive."
                _apkUploadState.value = DriveUploadUiState.Error(message)
                _statusMessage.value = message
            }
        }
    }

    fun resetApkUploadState() {
        _apkUploadState.value = DriveUploadUiState.Idle
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private companion object {
        const val TAG = "AdminVM"
    }
}
