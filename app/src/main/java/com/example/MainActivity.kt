package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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
import com.example.domain.streak.StreakAchievementEngine
import com.example.domain.update.AppUpdateChecker
import com.example.domain.update.AppUpdateDecision
import com.example.service.AmbientSoundscapeEngine
import com.example.service.OfflineDownloadManager
import com.example.service.PlaybackController
import com.example.service.ShakeToSkipEffect
import com.example.ui.components.AchievementCelebrationDialog
import com.example.ui.components.AmbientMixerBottomSheet
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.DriveFocusModeOverlay
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.PlayerVisualStyle
import com.example.ui.components.SpeedPitchRemixBottomSheet
import com.example.ui.components.StreakAndAchievementsSheet
import com.example.ui.components.SynchronizedLyricsOverlay
import com.example.ui.components.TapBpmBeatPadBottomSheet
import com.example.ui.components.VibeSpinWheelDialog
import com.example.ui.components.rememberCurrentResponsiveWindowInfo
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.security.AppIntegrityGuard
import com.example.security.IntegrityBlockedScreen
import com.example.security.IntegrityResult
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TermsAcceptanceGateScreen
import com.example.ui.screens.TrackOptionsBottomSheet
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.ResonanceGradients
import com.example.ui.theme.ResonanceTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.CatalogViewModel
import com.example.ui.viewmodel.PlayerViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object Routes {
    const val MAIN_TABS = "main_tabs"
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val VIDEOS = "videos"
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
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        pendingDeepLinkSongId = extractDeepLinkSongId(intent)

        setContent {
            val context = LocalContext.current
            val integrityResult = remember(context) { AppIntegrityGuard.verify(context) }

            if (integrityResult is IntegrityResult.Blocked) {
                ResonanceTheme(themeMode = "DARK") {
                    IntegrityBlockedScreen(reason = integrityResult.reason)
                }
                return@setContent
            }

            val db = remember(context) {
                val appCtx = context.applicationContext
                if (FirebaseApp.getApps(appCtx).isEmpty()) {
                    runCatching { FirebaseApp.initializeApp(appCtx) }
                }
                if (FirebaseApp.getApps(appCtx).isEmpty()) {
                    null
                } else {
                    runCatching {
                        FirebaseFirestore.getInstance(
                            appCtx.getString(R.string.firestore_database_id)
                        )
                    }.getOrNull()
                }
            }

            if (db == null) {
                ResonanceTheme(themeMode = "DARK") {
                    FirebaseConfigMissingScreen()
                }
                return@setContent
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
                val isDark = LocalIsDarkTheme.current
                LaunchedEffect(isDark) {
                    val transparent = Color.Transparent.toArgb()
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(transparent)
                        } else {
                            SystemBarStyle.light(transparent, transparent)
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(transparent)
                        } else {
                            SystemBarStyle.light(transparent, transparent)
                        }
                    )
                }

                LaunchedEffect(Unit) {
                    authViewModel.finishSplashAndAttemptAutoSignIn(context)
                }

                val rootResponsiveInfo = rememberCurrentResponsiveWindowInfo()
                CompositionLocalProvider(LocalResponsiveWindowInfo provides rootResponsiveInfo) {
                    AnimatedContent(
                        targetState = Triple(
                            authUiState.isSplashVisible,
                            appSettings.onboardingCompleted,
                            appSettings.termsAccepted to currentUser?.uid
                        ),
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "root_gate"
                    ) { (showSplash, onboardingCompleted, authInfo) ->
                        val (termsAccepted, uid) = authInfo
                        when {
                            showSplash -> AnimatedSplashScreen()
                            !onboardingCompleted -> OnboardingScreen(
                                onFinished = { authViewModel.completeOnboarding() }
                            )
                            uid == null -> GoogleSignInScreen(
                                isSigningIn = authUiState.isSigningIn,
                                authError = authUiState.authError,
                                initialTermsAccepted = termsAccepted,
                                onTermsAcceptedChange = { accepted ->
                                    if (accepted) {
                                        authViewModel.acceptTerms()
                                    }
                                },
                                onSignInClick = { activity -> authViewModel.signInWithGoogle(activity) },
                                onDismissError = { authViewModel.clearAuthError() }
                            )
                            !termsAccepted -> TermsAcceptanceGateScreen(
                                userEmail = currentUser?.email,
                                onAcceptAndProceed = { authViewModel.acceptTerms() },
                                onSignOut = { authViewModel.signOut(context) }
                            )
                            else -> {
                                key(uid) {
                                    ResonanceAuthenticatedShell(
                                        uid = uid,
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

    val latestDisplayName by rememberUpdatedState(
        userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
            ?: "Listener"
    )

    val playbackController = remember(context, streamProvider, libraryRepository, catalogViewModel) {
        var watchCheckpointTicks = 0
        PlaybackController(
            context = context.applicationContext,
            streamProvider = streamProvider,
            onPlayStarted = { song ->
                watchCheckpointTicks = 0
                val listenerName = latestDisplayName
                catalogViewModel.recordListeningActivity(
                    addedListenMs = 0L,
                    isNewSongPlay = !song.id.startsWith("preview_") && song.id.isNotBlank(),
                    displayName = listenerName
                )
                if (!song.id.startsWith("preview_") && song.id.isNotBlank()) {
                    scope.launch {
                        libraryRepository.recordPlayHistory(song, 0L)
                        libraryRepository.recordPlayEvent(
                            songId = song.id,
                            durationMs = 0L,
                            songTitle = song.title,
                            artistName = song.artistName,
                            userDisplayName = listenerName
                        )
                    }
                }
            },
            onPositionCheckpoint = { song, posMs ->
                val listenerName = latestDisplayName
                catalogViewModel.recordListeningActivity(
                    addedListenMs = 10_000L,
                    isNewSongPlay = false,
                    displayName = listenerName
                )
                if (!song.id.startsWith("preview_") && song.id.isNotBlank()) {
                    watchCheckpointTicks += 1
                    val shouldLogWatchPing = watchCheckpointTicks % 3 == 0
                    scope.launch {
                        libraryRepository.recordPlayHistory(song, posMs)
                        if (shouldLogWatchPing) {
                            libraryRepository.recordPlayEvent(
                                songId = song.id,
                                durationMs = 30_000L,
                                songTitle = song.title,
                                artistName = song.artistName,
                                userDisplayName = listenerName
                            )
                        }
                    }
                }
            }
        )
    }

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
    val listeningStats by catalogViewModel.listeningStats.collectAsStateWithLifecycle()
    val achievementCelebration by catalogViewModel.achievementCelebration.collectAsStateWithLifecycle()
    val searchQuery by catalogViewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by catalogViewModel.sortOption.collectAsStateWithLifecycle()
    val selectedGenre by catalogViewModel.selectedGenre.collectAsStateWithLifecycle()
    val selectedLanguage by catalogViewModel.selectedLanguage.collectAsStateWithLifecycle()
    val hasMorePages by catalogViewModel.hasMorePages.collectAsStateWithLifecycle()
    val isLoadingMore by catalogViewModel.isLoadingMore.collectAsStateWithLifecycle()
    val actionMessage by catalogViewModel.actionMessage.collectAsStateWithLifecycle()
    val appReleaseConfig by catalogViewModel.appReleaseConfig.collectAsStateWithLifecycle()

    // Force-refresh latest update metadata whenever the app launches or returns to foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, catalogViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                catalogViewModel.refreshAppReleaseConfig()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var dismissedUpdateVersionInSession by rememberSaveable { mutableStateOf(0) }
    var manualUpdatePrompt by remember { mutableStateOf<AppUpdateDecision.UpdateAvailable?>(null) }

    val currentInstallTimeMs = remember(context) { readInstalledPackageLastUpdateTimeMs(context) }

    // Record installed version upgrade once; once updated, clear stale update prompts automatically
    LaunchedEffect(appSettings.lastSeenInstalledVersionCode) {
        val currentCode = BuildConfig.VERSION_CODE
        val prevCode = appSettings.lastSeenInstalledVersionCode
        if (currentCode != prevCode) {
            prefs.setLastSeenInstalledVersionCode(currentCode)
            prefs.clearStaleUpdateTracking(currentCode)
            if (prevCode > 0 && currentCode > prevCode) {
                snackbarHostState.showSnackbar("Updated to Resonance v${BuildConfig.VERSION_NAME} (Build $currentCode)!")
            }
        }
    }

    // Detect verified post-download APK install via PackageInfo.lastUpdateTime so phones never
    // re-prompt after downloading & installing an update even if remote metadata lagged/overshot.
    val pendingInstallVerified = appSettings.pendingUpdateVersionCode > 0 &&
        appSettings.pendingUpdateBaselineInstallTimeMs > 0L &&
        currentInstallTimeMs > appSettings.pendingUpdateBaselineInstallTimeMs

    LaunchedEffect(pendingInstallVerified, appSettings.pendingUpdateVersionCode) {
        if (pendingInstallVerified) {
            prefs.markUpdateInstallCompleted(
                maxOf(BuildConfig.VERSION_CODE, appSettings.pendingUpdateVersionCode)
            )
            snackbarHostState.showSnackbar("Update installed — Resonance is up to date!")
        }
    }

    val effectiveCompletedVersionCode = if (pendingInstallVerified) {
        maxOf(appSettings.completedUpdateVersionCode, appSettings.pendingUpdateVersionCode)
    } else {
        appSettings.completedUpdateVersionCode
    }

    val homeBannerUpdate = remember(
        appReleaseConfig,
        effectiveCompletedVersionCode,
        isTrustedAdmin
    ) {
        AppUpdateChecker.evaluate(
            config = appReleaseConfig,
            installedVersionCode = BuildConfig.VERSION_CODE,
            installedVersionName = BuildConfig.VERSION_NAME,
            dismissedVersionCode = 0,
            ignoreDismissed = true,
            isAdmin = isTrustedAdmin,
            completedVersionCode = effectiveCompletedVersionCode
        ) as? AppUpdateDecision.UpdateAvailable
    }

    val autoUpdateDecision = remember(
        appReleaseConfig,
        appSettings.dismissedUpdateVersionCode,
        dismissedUpdateVersionInSession,
        isTrustedAdmin,
        effectiveCompletedVersionCode
    ) {
        val decision = AppUpdateChecker.evaluate(
            config = appReleaseConfig,
            installedVersionCode = BuildConfig.VERSION_CODE,
            installedVersionName = BuildConfig.VERSION_NAME,
            dismissedVersionCode = appSettings.dismissedUpdateVersionCode,
            isAdmin = isTrustedAdmin,
            completedVersionCode = effectiveCompletedVersionCode
        )
        if (decision is AppUpdateDecision.UpdateAvailable &&
            (!decision.config.isMandatory || isTrustedAdmin) &&
            dismissedUpdateVersionInSession >= decision.config.latestVersionCode
        ) {
            AppUpdateDecision.UpToDate
        } else {
            decision
        }
    }

    val playbackState by playerViewModel.playbackState.collectAsStateWithLifecycle()
    val audioEffectsState by playerViewModel.audioEffectsState.collectAsStateWithLifecycle()
    val ambientMixerState by AmbientSoundscapeEngine.mixerState.collectAsStateWithLifecycle()

    val preferredQuality = AudioQuality.fromRaw(userProfile?.preferredAudioQuality)
    val downloadedIds = remember(downloads) {
        downloads.filter { it.status == DownloadStatus.COMPLETED.raw }.map { it.songId }.toSet()
    }
    val isOfflineDownloadUnlocked = remember(listeningStats) {
        StreakAchievementEngine.isOfflineDownloadUnlocked(listeningStats)
    }
    val streakProgressDays = remember(listeningStats) {
        StreakAchievementEngine.offlineUnlockProgressDays(listeningStats)
    }

    var showFullPlayer by rememberSaveable { mutableStateOf(false) }
    var showLyricsOverlay by rememberSaveable { mutableStateOf(false) }
    var showStreakSheet by rememberSaveable { mutableStateOf(false) }
    var showRemixLabSheet by rememberSaveable { mutableStateOf(false) }
    var showAmbientMixerSheet by rememberSaveable { mutableStateOf(false) }
    var showBeatPadSheet by rememberSaveable { mutableStateOf(false) }
    var showDriveModeOverlay by rememberSaveable { mutableStateOf(false) }
    var showVibeWheelDialog by rememberSaveable { mutableStateOf(false) }
    var openEqOnPlayer by remember { mutableStateOf(false) }
    var selectedSongForOptions by remember { mutableStateOf<Song?>(null) }

    val isRemixActive = kotlin.math.abs(playbackState.playbackSpeed - 1.0f) > 0.02f ||
        kotlin.math.abs(playbackState.playbackPitch - 1.0f) > 0.02f ||
        (playbackState.loopStartMs != null && playbackState.loopEndMs != null)

    val toggleShakeToSkip: () -> Unit = {
        val next = !appSettings.shakeToSkipEnabled
        scope.launch {
            prefs.setShakeToSkipEnabled(next)
            snackbarHostState.showSnackbar(
                if (next) "Shake-to-Skip armed! Shake your phone to jump to the next track."
                else "Shake-to-Skip turned off."
            )
        }
    }

    ShakeToSkipEffect(
        enabled = appSettings.shakeToSkipEnabled,
        onShake = {
            if (playbackState.currentSong != null && playbackState.queue.size > 1) {
                playerViewModel.next()
                scope.launch { snackbarHostState.showSnackbar("Shook to next track!") }
            } else {
                val allSongs = (dashboardState as? UiState.Success)?.data?.songs.orEmpty()
                if (allSongs.isNotEmpty()) {
                    val surprise = allSongs.random()
                    playerViewModel.playSong(surprise, allSongs.shuffled(), preferredQuality)
                    scope.launch { snackbarHostState.showSnackbar("Shake Surprise: ${surprise.title}") }
                }
            }
        }
    )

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
    var selectedTab by rememberSaveable { mutableStateOf(Routes.HOME) }

    val navItems = remember {
        listOf(
            NavTabItem(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
            NavTabItem(Routes.EXPLORE, "Explore", Icons.Filled.Explore, Icons.Outlined.Explore),
            NavTabItem(Routes.VIDEOS, "Videos", Icons.Filled.OndemandVideo, Icons.Outlined.OndemandVideo),
            NavTabItem(Routes.LIBRARY, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
            NavTabItem(Routes.PLAYLISTS, "Playlists", Icons.AutoMirrored.Filled.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic),
            NavTabItem(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    val isTopLevelRoute = currentRoute == null || currentRoute == Routes.MAIN_TABS

    val switchToTab: (String) -> Unit = { targetTab ->
        selectedTab = targetTab
        if (navController.currentDestination?.route != Routes.MAIN_TABS) {
            navController.popBackStack(Routes.MAIN_TABS, inclusive = false)
        }
    }

    val playSongs: (Song, List<Song>, Long) -> Unit = { song, queue, startPos ->
        playerViewModel.playSong(song, queue, preferredQuality, startPos)
    }

    val neu = LocalNeumorphicColors.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ResonanceGradients.adaptiveBackdrop())
    ) {
        val responsiveInfo = rememberCurrentResponsiveWindowInfo(
            maxWidthDp = maxWidth.value.toInt(),
            maxHeightDp = maxHeight.value.toInt()
        )
        val useNavigationRail = responsiveInfo.useNavigationRail

        CompositionLocalProvider(LocalResponsiveWindowInfo provides responsiveInfo) {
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
                                    containerColor = neu.navBarBackground,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.testTag("bottom_navigation_bar")
                                ) {
                                    navItems.forEach { item ->
                                        val selected = selectedTab == item.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { switchToTab(item.route) },
                                            alwaysShowLabel = !responsiveInfo.isSmallWidth || selected,
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = item.label,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    softWrap = false
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = neu.accent,
                                                selectedTextColor = neu.accent,
                                                indicatorColor = neu.elevated,
                                                unselectedIconColor = neu.textSecondary,
                                                unselectedTextColor = neu.textSecondary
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
                            containerColor = neu.navBarBackground,
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        ) {
                            navItems.forEach { item ->
                                val selected = selectedTab == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { switchToTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = neu.accent,
                                        selectedTextColor = neu.accent,
                                        indicatorColor = neu.elevated,
                                        unselectedIconColor = neu.textSecondary,
                                        unselectedTextColor = neu.textSecondary
                                    )
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = responsiveInfo.maxContentWidth)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.MAIN_TABS,
                                enterTransition = { fadeIn(animationSpec = tween(200)) },
                                exitTransition = { fadeOut(animationSpec = tween(160)) },
                                popEnterTransition = { fadeIn(animationSpec = tween(200)) },
                                popExitTransition = { fadeOut(animationSpec = tween(160)) }
                            ) {
                        composable(Routes.MAIN_TABS) {
                            BackHandler(enabled = selectedTab != Routes.HOME) {
                                selectedTab = Routes.HOME
                            }
                            Crossfade(
                                targetState = selectedTab,
                                animationSpec = tween(durationMillis = 180),
                                label = "main_tab_crossfade"
                            ) { activeTab ->
                                when (activeTab) {
                                    Routes.HOME -> {
                                        HomeScreen(
                                            userProfile = userProfile,
                                            dashboardState = dashboardState,
                                            recentlyPlayed = playHistory,
                                            currentSongId = playbackState.currentSong?.id,
                                            isPlaying = playbackState.isPlaying,
                                            isOnline = playbackState.isOnline,
                                            favouriteIds = favouriteIds,
                                            downloadedIds = downloadedIds,
                                            onSearchClick = { switchToTab(Routes.EXPLORE) },
                                            onProfileClick = { switchToTab(Routes.PROFILE) },
                                            onPlaySong = { song, queue -> playSongs(song, queue, 0L) },
                                            onAlbumClick = { album -> navController.navigate("album/${album.id}") },
                                            onFeaturedPlaylistClick = { fp -> navController.navigate("featured_playlist/${fp.id}") },
                                            onToggleFavourite = { songId -> catalogViewModel.toggleFavourite(songId) },
                                            onSongMoreClick = { song -> selectedSongForOptions = song },
                                            onExploreAllClick = { switchToTab(Routes.EXPLORE) },
                                            isTrustedAdmin = isTrustedAdmin,
                                            onOpenAdminDashboard = {
                                                if (isTrustedAdmin) {
                                                    navController.navigate(Routes.ADMIN_DASHBOARD)
                                                }
                                            },
                                            listeningStats = listeningStats,
                                            playlistsCount = userPlaylists.size,
                                            onOpenStreakSheet = { showStreakSheet = true },
                                            availableUpdate = homeBannerUpdate,
                                            onOpenUpdatePopup = {
                                                homeBannerUpdate?.let { manualUpdatePrompt = it }
                                            },
                                            activeAmbientCount = ambientMixerState.activeCount,
                                            shakeToSkipEnabled = appSettings.shakeToSkipEnabled,
                                            isRemixActive = isRemixActive,
                                            onOpenVibeWheel = { showVibeWheelDialog = true },
                                            onOpenRemixLab = { showRemixLabSheet = true },
                                            onOpenAmbientMixer = { showAmbientMixerSheet = true },
                                            onOpenBeatPad = { showBeatPadSheet = true },
                                            onOpenDriveMode = { showDriveModeOverlay = true },
                                            onToggleShakeToSkip = toggleShakeToSkip
                                        )
                                    }

                                    Routes.EXPLORE -> {
                                        val allSongs = (dashboardState as? UiState.Success)?.data?.songs.orEmpty()
                                        val filtered = remember(allSongs, searchQuery, sortOption, selectedGenre, selectedLanguage) {
                                            catalogViewModel.filterAndSortSongs(allSongs)
                                        }
                                        ExploreScreen(
                                            dashboardState = dashboardState,
                                            searchQuery = searchQuery,
                                            sortOption = sortOption,
                                            selectedGenre = selectedGenre,
                                            selectedLanguage = selectedLanguage,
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
                                            onLanguageSelect = { catalogViewModel.setSelectedLanguage(it) },
                                            onPlaySong = { song, queue -> playSongs(song, queue, 0L) },
                                            onAlbumClick = { album -> navController.navigate("album/${album.id}") },
                                            onArtistClick = { artist -> navController.navigate("artist/${artist.id}") },
                                            onToggleFavourite = { catalogViewModel.toggleFavourite(it) },
                                            onSongMoreClick = { selectedSongForOptions = it },
                                            onLoadMore = { catalogViewModel.loadNextSongsPage() }
                                        )
                                    }

                                    Routes.VIDEOS -> {
                                        val data = (dashboardState as? UiState.Success)?.data
                                        VideosScreen(
                                            videoSongs = data?.videoSongs.orEmpty(),
                                            videoPlaylists = data?.videoPlaylists.orEmpty(),
                                            bottomContentPadding = 140.dp
                                        )
                                    }

                                    Routes.LIBRARY -> {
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
                                            onClearAllDownloads = { catalogViewModel.clearAllDownloads() },
                                            isOfflineDownloadUnlocked = isOfflineDownloadUnlocked,
                                            streakProgressDays = streakProgressDays,
                                            onOpenStreakSheet = { showStreakSheet = true }
                                        )
                                    }

                                    Routes.PLAYLISTS -> {
                                        val data = (dashboardState as? UiState.Success)?.data
                                        val featured = data?.featuredPlaylists.orEmpty()
                                        val allSongs = data?.songs.orEmpty()
                                        PlaylistsScreen(
                                            personalPlaylists = userPlaylists,
                                            featuredPlaylists = featured,
                                            onCreatePlaylist = { catalogViewModel.createPlaylist(it) },
                                            onRenamePlaylist = { pl, newName -> catalogViewModel.renamePlaylist(pl, newName) },
                                            onDeletePlaylist = { catalogViewModel.deletePlaylist(it) },
                                            onOpenPersonalPlaylist = { pl -> navController.navigate("user_playlist/${pl.id}") },
                                            onOpenFeaturedPlaylist = { fp -> navController.navigate("featured_playlist/${fp.id}") },
                                            onQuickPlayPersonal = { pl ->
                                                val songs = pl.songIds.mapNotNull { id -> allSongs.firstOrNull { it.id == id } }
                                                songs.firstOrNull()?.let { first -> playSongs(first, songs, 0L) }
                                            },
                                            onQuickPlayFeatured = { fp ->
                                                val songs = fp.songIds.mapNotNull { id -> allSongs.firstOrNull { it.id == id } }
                                                songs.firstOrNull()?.let { first -> playSongs(first, songs, 0L) }
                                            }
                                        )
                                    }

                                    Routes.PROFILE -> {
                                        ProfileScreen(
                                            firebaseUser = firebaseUser,
                                            userProfile = userProfile,
                                            appSettings = appSettings,
                                            isTrustedAdmin = isTrustedAdmin,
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
                                            },
                                            listeningStats = listeningStats,
                                            playlistsCount = userPlaylists.size,
                                            favouritesCount = favouriteIds.size,
                                            onOpenStreakSheet = { showStreakSheet = true },
                                            appReleaseConfig = appReleaseConfig,
                                            onCheckForUpdatesClick = {
                                                catalogViewModel.refreshAppReleaseConfig { result ->
                                                    val freshConfig = result.config
                                                    val check = AppUpdateChecker.evaluate(
                                                        config = freshConfig,
                                                        installedVersionCode = BuildConfig.VERSION_CODE,
                                                        installedVersionName = BuildConfig.VERSION_NAME,
                                                        dismissedVersionCode = 0,
                                                        ignoreDismissed = true,
                                                        isAdmin = isTrustedAdmin,
                                                        completedVersionCode = 0
                                                    )
                                                    when (check) {
                                                        is AppUpdateDecision.UpdateAvailable -> {
                                                            manualUpdatePrompt = check
                                                        }
                                                        AppUpdateDecision.UpToDate -> {
                                                            val repoNote = result.checkedRepo.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                                                            val statusText = when {
                                                                !result.errorDetail.isNullOrBlank() -> result.errorDetail
                                                                freshConfig == null ->
                                                                    "No release found$repoNote • Installed v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})."
                                                                !freshConfig.isActive ->
                                                                    "Updates are currently paused (v${freshConfig.latestVersionName})."
                                                                AppUpdateChecker.normalizeUpdateUrl(freshConfig.downloadUrl) == null ->
                                                                    "Published release is missing a valid https:// APK download link."
                                                                else ->
                                                                    "Up to date$repoNote • Installed v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) / Latest v${freshConfig.latestVersionName} (Build ${freshConfig.latestVersionCode})."
                                                            }
                                                            scope.launch {
                                                                snackbarHostState.showSnackbar(statusText)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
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
                            } else {
                                BackHandler { navController.popBackStack() }
                                EmptyStateCard(
                                    title = "Album Not Found",
                                    subtitle = "This album may have been removed or unpublished.",
                                    actionLabel = "Go Back",
                                    onAction = { navController.popBackStack() }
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
                            } else {
                                BackHandler { navController.popBackStack() }
                                EmptyStateCard(
                                    title = "Artist Not Found",
                                    subtitle = "This artist profile is currently unavailable.",
                                    actionLabel = "Go Back",
                                    onAction = { navController.popBackStack() }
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
                                    coverImageUrl = playlist.coverImageUrl.ifBlank {
                                        playlistSongs.firstNotNullOfOrNull { it.coverImageUrl.takeIf { u -> u.isNotBlank() } }.orEmpty()
                                    },
                                    songs = playlistSongs,
                                    isEditablePersonalPlaylist = true,
                                    availableSongs = allSongs,
                                    currentSongId = playbackState.currentSong?.id,
                                    isPlaying = playbackState.isPlaying,
                                    favouriteIds = favouriteIds,
                                    downloadedIds = downloadedIds,
                                    onBack = { navController.popBackStack() },
                                    onPlaySong = { s, q -> playSongs(s, q, 0L) },
                                    onRemoveSong = { songId -> catalogViewModel.removeSongFromPlaylist(playlist, songId) },
                                    onAddSongs = { ids -> catalogViewModel.addSongsToPlaylist(playlist, ids) },
                                    onToggleFavourite = { catalogViewModel.toggleFavourite(it) },
                                    onSongMoreClick = { selectedSongForOptions = it }
                                )
                            } else {
                                BackHandler { navController.popBackStack() }
                                EmptyStateCard(
                                    title = "Playlist Not Found",
                                    subtitle = "This playlist may have been deleted.",
                                    actionLabel = "Go Back",
                                    onAction = { navController.popBackStack() }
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
                                    coverImageUrl = fp.coverImageUrl.ifBlank {
                                        playlistSongs.firstNotNullOfOrNull { it.coverImageUrl.takeIf { u -> u.isNotBlank() } }.orEmpty()
                                    },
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
                            } else {
                                BackHandler { navController.popBackStack() }
                                EmptyStateCard(
                                    title = "Featured Playlist Not Found",
                                    subtitle = "This curated playlist is currently unavailable.",
                                    actionLabel = "Go Back",
                                    onAction = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(Routes.ADMIN_DASHBOARD) {
                            if (isTrustedAdmin) {
                                val adminViewModel: AdminViewModel = viewModel(
                                    key = "admin_$uid",
                                    factory = viewModelFactory {
                                        initializer { AdminViewModel(catalogRepository) }
                                    }
                                )
                                val adminState by adminViewModel.adminState.collectAsStateWithLifecycle()
                                val isSaving by adminViewModel.isSaving.collectAsStateWithLifecycle()
                                val statusMessage by adminViewModel.statusMessage.collectAsStateWithLifecycle()

                                var isCheckingAdminUpdate by remember { mutableStateOf(false) }
                                var adminUpdateStatus by remember { mutableStateOf<String?>(null) }

                                AdminDashboardScreen(
                                    adminState = adminState,
                                    isSaving = isSaving,
                                    statusMessage = statusMessage,
                                    adminViewModel = adminViewModel,
                                    onPreviewSong = { song ->
                                        playSongs(song, listOf(song), 0L)
                                        showFullPlayer = true
                                    },
                                    onBack = { navController.popBackStack() },
                                    latestReleaseConfig = appReleaseConfig,
                                    isCheckingUpdate = isCheckingAdminUpdate,
                                    updateCheckStatus = adminUpdateStatus,
                                    onCheckForUpdates = {
                                        isCheckingAdminUpdate = true
                                        catalogViewModel.refreshAppReleaseConfig { result ->
                                            isCheckingAdminUpdate = false
                                            val freshConfig = result.config
                                            val check = AppUpdateChecker.evaluate(
                                                config = freshConfig,
                                                installedVersionCode = BuildConfig.VERSION_CODE,
                                                installedVersionName = BuildConfig.VERSION_NAME,
                                                dismissedVersionCode = 0,
                                                ignoreDismissed = true,
                                                isAdmin = isTrustedAdmin,
                                                completedVersionCode = 0
                                            )
                                            when (check) {
                                                is AppUpdateDecision.UpdateAvailable -> {
                                                    adminUpdateStatus = "Update v${check.config.latestVersionName} (Build ${check.config.latestVersionCode}) ready to install."
                                                    manualUpdatePrompt = check
                                                }
                                                AppUpdateDecision.UpToDate -> {
                                                    val repoLabel = result.checkedRepo.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                                                    adminUpdateStatus = when {
                                                        !result.errorDetail.isNullOrBlank() -> result.errorDetail
                                                        freshConfig != null ->
                                                            "Up to date$repoLabel • Installed v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) / Latest v${freshConfig.latestVersionName} (Build ${freshConfig.latestVersionCode})."
                                                        else ->
                                                            "No release detected$repoLabel • Installed v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})."
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    onOpenUpdatePopup = { update ->
                                        manualUpdatePrompt = update
                                    }
                                )
                            }
                        }
                            }
                        }

                        if (useNavigationRail) {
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
                onOpenLyricsOverlay = { showLyricsOverlay = true },
                isOfflineDownloadUnlocked = isOfflineDownloadUnlocked,
                streakProgressDays = streakProgressDays,
                onOpenStreakSheet = {
                    showFullPlayer = false
                    showStreakSheet = true
                },
                selectedVisualStyle = PlayerVisualStyle.fromRaw(appSettings.playerVisualStyle),
                onSelectVisualStyle = { style ->
                    scope.launch { prefs.setPlayerVisualStyle(style.name) }
                },
                activeAmbientCount = ambientMixerState.activeCount,
                shakeToSkipEnabled = appSettings.shakeToSkipEnabled,
                onOpenRemixLab = { showRemixLabSheet = true },
                onOpenAmbientMixer = { showAmbientMixerSheet = true },
                onOpenBeatPad = { showBeatPadSheet = true },
                onOpenDriveMode = { showDriveModeOverlay = true },
                onToggleShakeToSkip = toggleShakeToSkip,
                onClearLoop = { playerViewModel.clearLoopPoints() }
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
                },
                isOfflineDownloadUnlocked = isOfflineDownloadUnlocked,
                streakProgressDays = streakProgressDays,
                onOpenStreakSheet = { showStreakSheet = true }
            )
        }

        if (showStreakSheet) {
            StreakAndAchievementsSheet(
                stats = listeningStats,
                playlistsCount = userPlaylists.size,
                favouritesCount = favouriteIds.size,
                onDismiss = { showStreakSheet = false }
            )
        }

        if (showRemixLabSheet) {
            SpeedPitchRemixBottomSheet(
                playback = playbackState,
                onApplySpeedPitch = { spd, ptc -> playerViewModel.setSpeedAndPitch(spd, ptc) },
                onSetLoopA = { playerViewModel.setLoopPointA() },
                onSetLoopB = { playerViewModel.setLoopPointB() },
                onClearLoop = { playerViewModel.clearLoopPoints() },
                onDismiss = { showRemixLabSheet = false }
            )
        }

        if (showAmbientMixerSheet) {
            AmbientMixerBottomSheet(
                mixerState = ambientMixerState,
                onDismiss = { showAmbientMixerSheet = false }
            )
        }

        if (showBeatPadSheet) {
            TapBpmBeatPadBottomSheet(
                onDismiss = { showBeatPadSheet = false }
            )
        }

        if (showVibeWheelDialog) {
            val wheelSongs = (dashboardState as? UiState.Success)?.data?.songs.orEmpty()
            VibeSpinWheelDialog(
                songs = wheelSongs,
                onPlaySong = { winner, queue -> playSongs(winner, queue, 0L) },
                onDismiss = { showVibeWheelDialog = false }
            )
        }

        AnimatedVisibility(
            visible = showDriveModeOverlay,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            DriveFocusModeOverlay(
                playback = playbackState,
                isFavourite = playbackState.currentSong?.id?.let { favouriteIds.contains(it) } == true,
                onTogglePlayPause = { playerViewModel.togglePlayPause() },
                onNext = { playerViewModel.next() },
                onPrevious = { playerViewModel.previous() },
                onToggleFavourite = { catalogViewModel.toggleFavourite(it) },
                onDismiss = { showDriveModeOverlay = false }
            )
        }

        achievementCelebration?.let { celebration ->
            AchievementCelebrationDialog(
                celebration = celebration,
                onDismiss = { catalogViewModel.dismissAchievementCelebration() }
            )
        }

        val isInsideAdminStudio = currentRoute == Routes.ADMIN_DASHBOARD
        val activeUpdatePrompt = manualUpdatePrompt
            ?: if (isInsideAdminStudio) {
                null
            } else {
                autoUpdateDecision as? AppUpdateDecision.UpdateAvailable
            }
        activeUpdatePrompt?.let { update ->
            AppUpdateDialog(
                update = update,
                isAdmin = isTrustedAdmin,
                onUpdateNow = {
                    scope.launch {
                        prefs.recordUpdateDownloadStarted(
                            targetVersionCode = update.config.latestVersionCode,
                            baselineInstallTimeMs = currentInstallTimeMs
                        )
                    }
                },
                onLater = {
                    dismissedUpdateVersionInSession = update.config.latestVersionCode
                    manualUpdatePrompt = null
                },
                onSkipVersion = {
                    dismissedUpdateVersionInSession = update.config.latestVersionCode
                    manualUpdatePrompt = null
                    scope.launch {
                        prefs.setDismissedUpdateVersionCode(update.config.latestVersionCode)
                    }
                },
                onManageInAdmin = if (isTrustedAdmin) {
                    {
                        dismissedUpdateVersionInSession = update.config.latestVersionCode
                        manualUpdatePrompt = null
                        if (navController.currentDestination?.route != Routes.ADMIN_DASHBOARD) {
                            navController.navigate(Routes.ADMIN_DASHBOARD)
                        }
                    }
                } else {
                    null
                }
            )
        }
        }
    }
}

@Suppress("DEPRECATION")
private fun readInstalledPackageLastUpdateTimeMs(context: Context): Long {
    return runCatching {
        val pkgInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        pkgInfo.lastUpdateTime
    }.getOrDefault(0L)
}

@Composable
private fun FirebaseConfigMissingScreen() {
    val neu = LocalNeumorphicColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ResonanceGradients.adaptiveBackdrop())
            .padding(24.dp)
    ) {
        EmptyStateCard(
            title = "Firebase Configuration Missing",
            subtitle = "This preview build was compiled without app/google-services.json. GitHub Actions automatically restores it from the GOOGLE_SERVICES_JSON secret when building release APKs. To test live cloud sync in AI Studio preview, restore app/google-services.json locally (it stays ignored by .gitignore).",
            modifier = Modifier.widthIn(max = 460.dp)
        )
    }
}
