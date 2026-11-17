package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.DownloadStatus
import com.example.data.local.OfflineDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AuthRepository
import com.example.data.remote.MusicCatalogRepository
import com.example.data.remote.UserLibraryRepository
import com.example.domain.model.AudioQuality
import com.example.domain.model.Song
import com.example.domain.model.UiState
import com.example.domain.playback.DriveAwarePlaybackStreamProvider
import com.example.service.OfflineDownloadManager
import com.example.service.PlaybackController
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SynchronizedLyricsOverlay
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AnimatedSplashScreen
import com.example.ui.screens.ArtistProfileScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FullScreenPlayerSheet
import com.example.ui.screens.GoogleSignInScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TrackOptionsBottomSheet
import com.example.ui.theme.CharcoalDeep
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ResonanceGradients
import com.example.ui.theme.ResonanceTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.CatalogViewModel
import com.example.ui.viewmodel.PlayerViewModel
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val LIBRARY = "library"
    const val PLAYLISTS = "playlists"
    const val PROFILE = "profile"
    const val ALBUM_DETAIL = "album/{albumId}"
    const val ARTIST_DETAIL = "artist/{artistId}"
    const val USER_PLAYLIST_DETAIL = "user_playlist/{playlistId}"
    const val FEATURED_PLAYLIST_DETAIL = "featured_playlist/{playlistId}"
    const val ADMIN_DASHBOARD = "admin_dashboard"
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {

    private var pendingDeepLinkSongId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBlack.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(CharcoalDeep.toArgb())
        )
        pendingDeepLinkSongId = extractDeepLinkSongId(intent)

        setContent {
            val context = LocalContext.current
            val db = remember(context) {
                FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
            }
            val prefs = remember(context) { UserPreferencesDataStore(context.applicationContext) }
            val authRepository = remember(db) { AuthRepository(db) }

            val authViewModel: AuthViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { AuthViewModel(authRepository, prefs) }
                }
            )

            val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
            val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
            val userProfile by authViewModel.userProfile.collectAsStateWithLifecycle()
            val appSettings by authViewModel.appSettings.collectAsStateWithLifecycle()

            ResonanceTheme(themeMode = appSettings.themeMode) {
                LaunchedEffect(Unit) {
                    authViewModel.finishSplashAndAttemptAutoSignIn(context)
                }

                AnimatedContent(
                    targetState = Triple(
                        authUiState.isSplashVisible,
                        appSettings.onboardingCompleted,
                        appSettings.skipAuthRequested to currentUser?.uid
                    ),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "root_gate"
                ) { (showSplash, onboardingCompleted, authInfo) ->
                    val (skipAuthRequested, uid) = authInfo
                    when {
                        showSplash -> AnimatedSplashScreen()
                        !onboardingCompleted -> OnboardingScreen(
                            onFinished = { authViewModel.completeOnboarding() }
                        )
                        uid == null && !skipAuthRequested -> GoogleSignInScreen(
                            isSigningIn = authUiState.isSigningIn,
                            authError = authUiState.authError,
                            onSignInClick = { activity -> authViewModel.signInWithGoogle(activity) },
                            onSkip = { authViewModel.skipAuth() },
                            onDismissError = { authViewModel.clearAuthError() }
                        )
                        else -> {
                            val activeUid = uid ?: "guest_local_visitor"
                            key(activeUid) {
                                ResonanceAuthenticatedShell(
                                    uid = activeUid,
                                    firebaseUser = currentUser,
                                    userProfile = userProfile,
                                    isTrustedAdmin = authUiState.isTrustedAdmin,
                                    appSettings = appSettings,
                                    db = db,
                                    authRepository = authRepository,
                                    prefs = prefs,
                                    deepLinkSongId = pendingDeepLinkSongId,
                                    onDeepLinkConsumed = { pendingDeepLinkSongId = null },
                                    onSignInClick = { activity -> authViewModel.signInWithGoogle(activity) },
                                    onSignOut = { authViewModel.signOut(context) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkSongId = extractDeepLinkSongId(intent)
    }

    private fun extractDeepLinkSongId(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        if (uri.scheme == "resonance" && uri.host == "song") {
            return uri.pathSegments.firstOrNull()
        }
        return null
    }
}

@Composable
private fun ResonanceAuthenticatedShell(
    uid: String,
    firebaseUser: FirebaseUser?,
    userProfile: com.example.domain.model.UserProfile?,
    isTrustedAdmin: Boolean,
    appSettings: com.example.data.local.AppSettings,
    db: FirebaseFirestore,
    authRepository: AuthRepository,
    prefs: UserPreferencesDataStore,
    deepLinkSongId: String?,
    onDeepLinkConsumed: () -> Unit,
    onSignInClick: (Activity) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val offlineDb = remember(context) { OfflineDatabase.getInstance(context.applicationContext) }
    val catalogRepository = remember(db) { MusicCatalogRepository(db) }
    val libraryRepository = remember(db) { UserLibraryRepository(db) }
    val streamProvider = remember(offlineDb) { DriveAwarePlaybackStreamProvider(offlineDb.downloadDao()) }
    val downloadManager = remember(context, offlineDb, streamProvider, authRepository) {
        OfflineDownloadManager(
            context = context.applicationContext,
            downloadDao = offlineDb.downloadDao(),
            streamProvider = streamProvider,
            authRepository = authRepository
        )
    }
    val playbackController = remember(context, streamProvider, libraryRepository) {
        PlaybackController(
            context = context.applicationContext,
            streamProvider = streamProvider,
            onPlayStarted = { song ->
                scope.launch {
                    libraryRepository.recordPlayHistory(song, 0L)
                    libraryRepository.recordPlayEvent(song.id)
                }
            },
            onPositionCheckpoint = { song, posMs ->
                scope.launch {
                    libraryRepository.recordPlayHistory(song, posMs)
                }
            }
        )
    }

    val catalogViewModel: CatalogViewModel = viewModel(
        key = "catalog_$uid",
        factory = viewModelFactory {
            initializer {
                CatalogViewModel(
                    currentUserId = uid,
                    catalogRepository = catalogRepository,
                    libraryRepository = libraryRepository,
                    cachedCatalogDao = offlineDb.cachedCatalogDao(),
                    favouriteDao = offlineDb.favouriteDao(),
                    localPlaylistDao = offlineDb.localPlaylistDao(),
                    downloadManager = downloadManager
                )
            }
        }
    )

    val playerViewModel: PlayerViewModel = viewModel(
        key = "player_$uid",
        factory = viewModelFactory {
            initializer { PlayerViewModel(playbackController, prefs) }
        }
    )

    val dashboardState by catalogViewModel.dashboardState.collectAsStateWithLifecycle()
    val cachedOfflineSongs by catalogViewModel.cachedOfflineSongs.collectAsStateWithLifecycle()
    val favouriteIds by catalogViewModel.favouriteIds.collectAsStateWithLifecycle()
    val userPlaylists by catalogViewModel.userPlaylists.collectAsStateWithLifecycle()
    val playHistory by catalogViewModel.playHistory.collectAsStateWithLifecycle()
    val downloads by catalogViewModel.downloads.collectAsStateWithLifecycle()
    val searchQuery by catalogViewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by catalogViewModel.sortOption.collectAsStateWithLifecycle()
    val selectedGenre by catalogViewModel.selectedGenre.collectAsStateWithLifecycle()
    val hasMorePages by catalogViewModel.hasMorePages.collectAsStateWithLifecycle()
    val isLoadingMore by catalogViewModel.isLoadingMore.collectAsStateWithLifecycle()
    val actionMessage by catalogViewModel.actionMessage.collectAsStateWithLifecycle()

    val playbackState by playerViewModel.playbackState.collectAsStateWithLifecycle()
    val audioEffectsState by playerViewModel.audioEffectsState.collectAsStateWithLifecycle()

    val preferredQuality = AudioQuality.fromRaw(userProfile?.preferredAudioQuality)
    val downloadedIds = remember(downloads) {
        downloads.filter { it.status == DownloadStatus.COMPLETED.raw }.map { it.songId }.toSet()
    }

    var showFullPlayer by rememberSaveable { mutableStateOf(false) }
    var showLyricsOverlay by rememberSaveable { mutableStateOf(false) }
    var openEqOnPlayer by remember { mutableStateOf(false) }
    var selectedSongForOptions by remember { mutableStateOf<Song?>(null) }

    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            catalogViewModel.clearActionMessage()
        }
    }

    // Handle deep link (resonance://song/{songId})
    LaunchedEffect(deepLinkSongId, dashboardState) {
        val targetId = deepLinkSongId ?: return@LaunchedEffect
        val songs = (dashboardState as? UiState.Success)?.data?.songs ?: return@LaunchedEffect
        val matched = songs.firstOrNull { it.id == targetId }
        if (matched != null) {
            playerViewModel.playSong(matched, songs, preferredQuality)
            showFullPlayer = true
            onDeepLinkConsumed()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val navItems = remember {
        listOf(
            NavTabItem(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
            NavTabItem(Routes.EXPLORE, "Explore", Icons.Filled.Explore, Icons.Outlined.Explore),
            NavTabItem(Routes.LIBRARY, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
            NavTabItem(Routes.PLAYLISTS, "Playlists", Icons.Filled.QueueMusic, Icons.Outlined.QueueMusic),
            NavTabItem(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    val isTopLevelRoute = navItems.any { it.route == currentRoute }

    val playSongs: (Song, List<Song>, Long) -> Unit = { song, queue, startPos ->
        playerViewModel.playSong(song, queue, preferredQuality, startPos)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ResonanceGradients.DeepBackdrop)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        MiniPlayerBar(
                            playback = playbackState,
                            onExpand = { showFullPlayer = true },
                            onTogglePlayPause = { playerViewModel.togglePlayPause() },
                            onNext = { playerViewModel.next() },
                            onOpenLyrics = { showLyricsOverlay = true }
                        )
                        if (isTopLevelRoute) {
                            NavigationBar(
                                containerColor = CharcoalDeep.copy(alpha = 0.96f),
                                tonalElevation = 0.dp,
                                modifier = Modifier.testTag("bottom_navigation_bar")
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentRoute == item.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(item.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = VioletPrimary,
                                            selectedTextColor = VioletPrimary,
                                            indicatorColor = CharcoalElevated,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${item.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && isTopLevelRoute) {
                    NavigationRail(
                        containerColor = CharcoalDeep.copy(alpha = 0.96f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VioletPrimary,
                                    selectedTextColor = VioletPrimary,
                                    indicatorColor = CharcoalElevated,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                userProfile = userProfile,
                                dashboardState = dashboardState,
                                recentlyPlayed = playHistory,
                                currentSongId = playbackState.currentSong?.id,
                                isPlaying = playbackState.isPlaying,
                                isOnline = playbackState.isOnline,
                                favouriteIds = favouriteIds,
                                downloadedIds = downloadedIds,
                                onSearchClick = { navController.navigate(Routes.EXPLORE) },
                                onProfileClick = { navController.navigate(Routes.PROFILE) },
                                onPlaySong = { song, queue -> playSongs(song, queue, 0L) },
                                onAlbumClick = { album -> navController.navigate("album/${album.id}") },
                                onFeaturedPlaylistClick = { fp -> navController.navigate("featured_playlist/${fp.id}") },
                                onToggleFavourite = { songId -> catalogViewModel.toggleFavourite(songId) },
                                onSongMoreClick = { song -> selectedSongForOptions = song },
                                onExploreAllClick = { navController.navigate(Routes.EXPLORE) }
                            )
                        }

                        composable(Routes.EXPLORE) {
                            val allSongs = (dashboardState as? UiState.Success)?.data?.songs.orEmpty()
                            val filtered = remember(allSongs, searchQuery, sortOption, selectedGenre) {
                                catalogViewModel.filterAndSortSongs(allSongs)
                            }
                            ExploreScreen(
                                dashboardState = dashboardState,
                                searchQuery = searchQuery,
                                sortOption = sortOption,
                                selectedGenre = selectedGenre,
                                filteredSongs = filtered,
                                currentSongId = playbackState.currentSong?.id,
                                isPlaying = playbackState.isPlaying,
                                favouriteIds = favouriteIds,
                                downloadedIds = downloadedIds,
                                hasMorePages = hasMorePages,
                                isLoadingMore = isLoadingMore,
                                onSearchQueryChange = { catalogViewModel.setSearchQuery(it) },
                                onSortChange = { catalogViewModel.setSortOption(it) },
                                onGenreSelect = { catalogViewModel.setSelectedGenre(it) },
                                onPlaySong = { song, queue -> playSongs(song, queue, 0L) },
                                onAlbumClick = { album -> navController.navigate("album/${album.id}") },
                                onArtistClick = { artist -> navController.navigate("artist/${artist.id}") },
                                onToggleFavourite = { catalogViewModel.toggleFavourite(it) },
                                onSongMoreClick = { selectedSongForOptions = it },
                                onLoadMore = { catalogViewModel.loadNextSongsPage() }
                            )
                        }

                        composable(Routes.LIBRARY) {
                            LibraryScreen(
                                dashboardState = dashboardState,
                                cachedOfflineSongs = cachedOfflineSongs,
                                favouriteIds = favouriteIds,
                                playHistory = playHistory,
                                downloads = downloads,
                                currentSongId = playbackState.currentSong?.id,
                                isPlaying = playbackState.isPlaying,
                                isOnline = playbackState.isOnline,
                                onPlaySong = playSongs,
                                onAlbumClick = { album -> navController.navigate("album/${album.id}") },
                                onArtistClick = { artist -> navController.navigate("artist/${artist.id}") },
                                onToggleFavourite = { catalogViewModel.toggleFavourite(it) },
                                onSongMoreClick = { selectedSongForOptions = it },
                                onClearHistory = { catalogViewModel.clearPlayHistory() },
                                onPauseDownload = { catalogViewModel.pauseDownload(it) },
                                onResumeDownload = { song ->
                                    catalogViewModel.startOrResumeDownload(
                                        song = song,
                                        quality = preferredQuality,
                                        backendBaseUrl = appSettings.backendBaseUrl,
                                        allowPublicTestingMode = appSettings.publicDriveTestingEnabled
                                    )
                                },
                                onDeleteDownload = { catalogViewModel.deleteDownload(it) },
                                onClearAllDownloads = { catalogViewModel.clearAllDownloads() }
                            )
                        }

                        composable(Routes.PLAYLISTS) {
                            val featured = (dashboardState as? UiState.Success)?.data?.featuredPlaylists.orEmpty()
                            PlaylistsScreen(
                                personalPlaylists = userPlaylists,
                                featuredPlaylists = featured,
                                onCreatePlaylist = { catalogViewModel.createPlaylist(it) },
                                onDeletePlaylist = { catalogViewModel.deletePlaylist(it) },
                                onOpenPersonalPlaylist = { pl -> navController.navigate("user_playlist/${pl.id}") },
                                onOpenFeaturedPlaylist = { fp -> navController.navigate("featured_playlist/${fp.id}") }
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                firebaseUser = firebaseUser,
                                userProfile = userProfile,
                                appSettings = appSettings,
                                isTrustedAdmin = isTrustedAdmin,
                                onSelectAudioQuality = { catalogViewModel.updatePreferredAudioQuality(it) },
                                onToggleNotifications = { catalogViewModel.updateNotificationPreference(it) },
                                onOpenEqualizer = {
                                    if (playbackState.currentSong != null) {
                                        openEqOnPlayer = true
                                        showFullPlayer = true
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Play any track to adjust the Studio Audio Equalizer.")
                                        }
                                    }
                                },
                                onOpenAdminDashboard = {
                                    if (isTrustedAdmin) {
                                        navController.navigate(Routes.ADMIN_DASHBOARD)
                                    }
                                },
                                onSignInClick = onSignInClick,
                                onSignOut = onSignOut,
                                onUpdateThemeMode = { mode ->
                                    scope.launch { prefs.setThemeMode(mode) }
                                },
                                onUpdateCrossfade = { secs ->
                                    scope.launch { prefs.setCrossfadeSeconds(secs) }
                                },
                                onToggleExplicitFilter = { enabled ->
                                    scope.launch { prefs.setExplicitFilterEnabled(enabled) }
                                },
                                onToggleDataSaver = { enabled ->
                                    scope.launch { prefs.setDataSaverEnabled(enabled) }
                                },
                                onUpdateDefaultSleepTimer = { mins ->
                                    scope.launch { prefs.setDefaultSleepTimerMinutes(mins) }
                                },
                                onUpdateLyricsFontSize = { size ->
                                    scope.launch { prefs.setLyricsFontSize(size) }
                                },
                                onClearCache = {
                                    catalogViewModel.clearAllDownloads()
                                },
                                onExportBackup = {
                                    val backupJson = buildString {
                                        append("{\n  \"app\": \"Resonance\",\n  \"exportedAt\": ${System.currentTimeMillis()},\n")
                                        append("  \"favouritesCount\": ${favouriteIds.size},\n")
                                        append("  \"playlistsCount\": ${userPlaylists.size}\n}")
                                    }
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Resonance Library Backup", backupJson))
                                }
                            )
                        }

                        composable(Routes.ALBUM_DETAIL) { entry ->
                            val albumId = entry.arguments?.getString("albumId").orEmpty()
                            val data = (dashboardState as? UiState.Success)?.data
                            val album = data?.albums?.firstOrNull { it.id == albumId }
                            if (album != null) {
                                val albumSongs = data.songs.filter { it.albumId == album.id }
                                AlbumDetailScreen(
                                    album = album,
                                    songs = albumSongs,
                                    currentSongId = playbackState.currentSong?.id,
                                    isPlaying = playbackState.isPlaying,
                                    favouriteIds = favouriteIds,
                                    downloadedIds = downloadedIds,
                                    onBack = { navController.popBackStack() },
                                    onPlaySong = { s, q -> playSongs(s, q, 0L) },
                                    onArtistClick = { artistId -> navController.navigate("artist/$artistId") },
                                    onToggleFavourite = { catalogViewModel.toggleFavourite(it) },
                                    onSongMoreClick = { selectedSongForOptions = it }
                                )
                            }
                        }

                        composable(Routes.ARTIST_DETAIL) { entry ->
                            val artistId = entry.arguments?.getString("artistId").orEmpty()
                            val data = (dashboardState as? UiState.Success)?.data
                            val artist = data?.artists?.firstOrNull { it.id == artistId }
                            if (artist != null) {
                                ArtistProfileScreen(
                                    artist = artist,
                                    albums = data.albums.filter { it.artistId == artist.id },
                                    songs = data.songs.filter { it.artistId == artist.id },
                                    currentSongId = playbackState.currentSong?.id,
                                    isPlaying = playbackState.isPlaying,
                                    favouriteIds = favouriteIds,
                                    downloadedIds = downloadedIds,
                                    onBack = { navController.popBackStack() },
                                    onPlaySong = { s, q -> playSongs(s, q, 0L) },
                                    onAlbumClick = { album -> navController.navigate("album/${album.id}") },
                                    onToggleFavourite = { catalogViewModel.toggleFavourite(it) },
                                    onSongMoreClick = { selectedSongForOptions = it }
                                )
                            }
                        }

                        composable(Routes.USER_PLAYLIST_DETAIL) { entry ->
                            val playlistId = entry.arguments?.getString("playlistId").orEmpty()
                            val playlist = userPlaylists.firstOrNull { it.id == playlistId }
                            val allSongs = (dashboardState as? UiState.Success)?.data?.songs.orEmpty()
                            if (playlist != null) {
                                val playlistSongs = playlist.songIds.mapNotNull { id -> allSongs.firstOrNull { it.id == id } }
                                PlaylistDetailScreen(
                                    title = playlist.name,
                                    subtitle = "${playlistSongs.size} tracks in personal playlist",
                                    coverImageUrl = playlist.coverImageUrl.ifBlank { playlistSongs.firstOrNull()?.coverImageUrl.orEmpty() },
                                    songs = playlistSongs,
                                    isEditablePersonalPlaylist = true,
                                    currentSongId = playbackState.currentSong?.id,
                                    isPlaying = playbackState.isPlaying,
                                    favouriteIds = favouriteIds,
                                    downloadedIds = downloadedIds,
                                    onBack = { navController.popBackStack() },
                                    onPlaySong = { s, q -> playSongs(s, q, 0L) },
                                    onRemoveSong = { songId -> catalogViewModel.removeSongFromPlaylist(playlist, songId) },
                                    onToggleFavourite = { catalogViewModel.toggleFavourite(it) },
                                    onSongMoreClick = { selectedSongForOptions = it }
                                )
                            }
                        }

                        composable(Routes.FEATURED_PLAYLIST_DETAIL) { entry ->
                            val playlistId = entry.arguments?.getString("playlistId").orEmpty()
                            val data = (dashboardState as? UiState.Success)?.data
                            val fp = data?.featuredPlaylists?.firstOrNull { it.id == playlistId }
                            if (fp != null) {
                                val playlistSongs = fp.songIds.mapNotNull { id -> data.songs.firstOrNull { it.id == id } }
                                PlaylistDetailScreen(
                                    title = fp.name,
                                    subtitle = fp.description,
                                    coverImageUrl = fp.coverImageUrl.ifBlank { playlistSongs.firstOrNull()?.coverImageUrl.orEmpty() },
                                    songs = playlistSongs,
                                    isEditablePersonalPlaylist = false,
                                    currentSongId = playbackState.currentSong?.id,
                                    isPlaying = playbackState.isPlaying,
                                    favouriteIds = favouriteIds,
                                    downloadedIds = downloadedIds,
                                    onBack = { navController.popBackStack() },
                                    onPlaySong = { s, q -> playSongs(s, q, 0L) },
                                    onToggleFavourite = { catalogViewModel.toggleFavourite(it) },
                                    onSongMoreClick = { selectedSongForOptions = it }
                                )
                            }
                        }

                        composable(Routes.ADMIN_DASHBOARD) {
                            if (isTrustedAdmin) {
                                val adminViewModel: AdminViewModel = viewModel(
                                    key = "admin_$uid",
                                    factory = viewModelFactory {
                                        initializer { AdminViewModel(catalogRepository, prefs) }
                                    }
                                )
                                val adminState by adminViewModel.adminState.collectAsStateWithLifecycle()
                                val isSaving by adminViewModel.isSaving.collectAsStateWithLifecycle()
                                val statusMessage by adminViewModel.statusMessage.collectAsStateWithLifecycle()

                                AdminDashboardScreen(
                                    adminState = adminState,
                                    appSettings = appSettings,
                                    isSaving = isSaving,
                                    statusMessage = statusMessage,
                                    adminViewModel = adminViewModel,
                                    onPreviewSong = { song ->
                                        playSongs(song, listOf(song), 0L)
                                        showFullPlayer = true
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }

                    if (useNavigationRail) {
                        Column(
                            modifier = Modifier
                                .align(androidx.compose.ui.Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                        ) {
                            MiniPlayerBar(
                                playback = playbackState,
                                onExpand = { showFullPlayer = true },
                                onTogglePlayPause = { playerViewModel.togglePlayPause() },
                                onNext = { playerViewModel.next() },
                                onOpenLyrics = { showLyricsOverlay = true }
                            )
                        }
                    }
                }
            }
        }

        // Expanding Full-Screen Player Overlay
        AnimatedVisibility(
            visible = showFullPlayer && playbackState.currentSong != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            FullScreenPlayerSheet(
                playback = playbackState,
                audioEffectsState = audioEffectsState,
                isFavourite = playbackState.currentSong?.id?.let { favouriteIds.contains(it) } == true,
                isDownloaded = playbackState.currentSong?.id?.let { downloadedIds.contains(it) } == true,
                showEqualizerOnOpen = openEqOnPlayer,
                onEqualizerDialogShown = { openEqOnPlayer = false },
                onCollapse = { showFullPlayer = false },
                onTogglePlayPause = { playerViewModel.togglePlayPause() },
                onNext = { playerViewModel.next() },
                onPrevious = { playerViewModel.previous() },
                onSeekTo = { playerViewModel.seekTo(it) },
                onToggleShuffle = { playerViewModel.toggleShuffle() },
                onCycleRepeat = { playerViewModel.cycleRepeatMode() },
                onToggleFavourite = { catalogViewModel.toggleFavourite(it) },
                onDownloadClick = { song ->
                    if (downloadedIds.contains(song.id)) {
                        catalogViewModel.deleteDownload(song.id)
                    } else {
                        catalogViewModel.startOrResumeDownload(
                            song = song,
                            quality = preferredQuality,
                            backendBaseUrl = appSettings.backendBaseUrl,
                            allowPublicTestingMode = appSettings.publicDriveTestingEnabled
                        )
                    }
                },
                onShareClick = { song -> playerViewModel.shareSong(context, song) },
                onArtistClick = { artistId ->
                    showFullPlayer = false
                    navController.navigate("artist/$artistId")
                },
                onMoveQueueItem = { from, to -> playerViewModel.moveQueueItem(from, to) },
                onRemoveFromQueue = { idx -> playerViewModel.removeFromQueue(idx) },
                onPlayQueueIndex = { idx -> playerViewModel.playQueueIndex(idx) },
                onStartSleepTimer = { mins -> playerViewModel.startSleepTimer(mins) },
                onCancelSleepTimer = { playerViewModel.cancelSleepTimer() },
                onApplyEqualizerPreset = { preset, bass, treble ->
                    playerViewModel.applyEqualizerPreset(preset, bass, treble)
                },
                onSetCustomEqBand = { idx, level -> playerViewModel.setCustomBand(idx, level) },
                onRetry = { playerViewModel.retryPlayback(preferredQuality) },
                onOpenLyricsOverlay = { showLyricsOverlay = true }
            )
        }

        // Scrollable Synchronized Lyrics Overlay
        AnimatedVisibility(
            visible = showLyricsOverlay && playbackState.currentSong != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            playbackState.currentSong?.let { activeSong ->
                SynchronizedLyricsOverlay(
                    song = activeSong,
                    playback = playbackState,
                    onSeekTo = { playerViewModel.seekTo(it) },
                    onTogglePlayPause = { playerViewModel.togglePlayPause() },
                    onNext = { playerViewModel.next() },
                    onPrevious = { playerViewModel.previous() },
                    onDismiss = { showLyricsOverlay = false },
                    fontSizeMode = appSettings.lyricsFontSize,
                    onCycleFontSize = {
                        val nextSize = when (appSettings.lyricsFontSize.uppercase()) {
                            "SMALL" -> "MEDIUM"
                            "MEDIUM" -> "LARGE"
                            else -> "SMALL"
                        }
                        scope.launch { prefs.setLyricsFontSize(nextSize) }
                    }
                )
            }
        }

        selectedSongForOptions?.let { song ->
            TrackOptionsBottomSheet(
                song = song,
                isDownloaded = downloadedIds.contains(song.id),
                personalPlaylists = userPlaylists,
                onDismiss = { selectedSongForOptions = null },
                onAddToPlaylist = { pl, songId -> catalogViewModel.addSongToPlaylist(pl, songId) },
                onCreatePlaylistAndAdd = { name, songId ->
                    catalogViewModel.createPlaylistAndAddSong(name, songId)
                },
                onDownloadClick = { target ->
                    catalogViewModel.startOrResumeDownload(
                        song = target,
                        quality = preferredQuality,
                        backendBaseUrl = appSettings.backendBaseUrl,
                        allowPublicTestingMode = appSettings.publicDriveTestingEnabled
                    )
                },
                onDeleteDownloadClick = { id -> catalogViewModel.deleteDownload(id) },
                onViewArtist = { artistId -> navController.navigate("artist/$artistId") },
                onViewAlbum = { albumId -> navController.navigate("album/$albumId") },
                onShare = { target -> playerViewModel.shareSong(context, target) },
                onViewLyrics = { targetSong ->
                    if (playbackState.currentSong?.id != targetSong.id) {
                        val allSongs = (dashboardState as? UiState.Success)?.data?.songs.orEmpty()
                        playerViewModel.playSong(targetSong, allSongs, preferredQuality)
                    }
                    showLyricsOverlay = true
                }
            )
        }
    }
}
