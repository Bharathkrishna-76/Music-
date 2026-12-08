package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.Album
import java.io.File
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.PlayHistoryEntry
import com.example.domain.model.Song
import com.example.domain.model.UiState
import com.example.domain.model.UserListeningStats
import com.example.domain.model.UserProfile
import androidx.compose.foundation.lazy.itemsIndexed
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HomeDailyStreakCard
import com.example.ui.components.InteractivePlaygroundStrip
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.MediaArtworkCard
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.NeumorphicChip
import com.example.ui.components.NeumorphicIconButton
import com.example.ui.components.ResonanceArtwork
import com.example.ui.components.ShimmerCatalogPlaceholder
import com.example.ui.components.SongRowItem
import com.example.domain.update.AppUpdateDecision
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.CatalogDashboardData
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userProfile: UserProfile?,
    dashboardState: UiState<CatalogDashboardData>,
    recentlyPlayed: List<PlayHistoryEntry>,
    currentSongId: String?,
    isPlaying: Boolean,
    isOnline: Boolean,
    favouriteIds: Set<String>,
    downloadedIds: Set<String>,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onFeaturedPlaylistClick: (FeaturedPlaylist) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onExploreAllClick: () -> Unit,
    isTrustedAdmin: Boolean = false,
    onOpenAdminDashboard: () -> Unit = {},
    listeningStats: UserListeningStats = UserListeningStats(),
    playlistsCount: Int = 0,
    onOpenStreakSheet: () -> Unit = {},
    availableUpdate: AppUpdateDecision.UpdateAvailable? = null,
    onOpenUpdatePopup: () -> Unit = {},
    activeAmbientCount: Int = 0,
    shakeToSkipEnabled: Boolean = false,
    isRemixActive: Boolean = false,
    onOpenVibeWheel: () -> Unit = {},
    onOpenRemixLab: () -> Unit = {},
    onOpenAmbientMixer: () -> Unit = {},
    onOpenBeatPad: () -> Unit = {},
    onOpenDriveMode: () -> Unit = {},
    onToggleShakeToSkip: () -> Unit = {}
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val horizPad = responsive.horizontalPadding
    val headerIconBtnSize = if (responsive.isSmallWidth) 36.dp else 42.dp
    val headerBtnSpacing = if (responsive.isSmallWidth) 5.dp else 8.dp
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }
    val firstName = userProfile?.displayName?.substringBefore(" ")?.takeIf { it.isNotBlank() } ?: "Listener"
    var trendingTabIndex by remember { mutableIntStateOf(0) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val reduceMotion = LocalReduceMotion.current
    val pulseTransition = rememberInfiniteTransition(label = "new_release_dot")
    val dotScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "dot_scale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizPad, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = firstName,
                        style = if (responsive.isSmallWidth) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                        color = neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(headerBtnSpacing)
                ) {
                    if (isTrustedAdmin) {
                        NeumorphicIconButton(
                            onClick = onOpenAdminDashboard,
                            size = headerIconBtnSize,
                            modifier = Modifier.testTag("home_admin_studio_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Creator Studio",
                                tint = neu.accent,
                                modifier = Modifier.size(if (responsive.isSmallWidth) 18.dp else 20.dp)
                            )
                        }
                    }
                    NeumorphicIconButton(
                        onClick = onSearchClick,
                        size = headerIconBtnSize,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search catalog",
                            tint = neu.textPrimary,
                            modifier = Modifier.size(if (responsive.isSmallWidth) 18.dp else 20.dp)
                        )
                    }
                    Box(contentAlignment = Alignment.TopEnd) {
                        NeumorphicIconButton(
                            onClick = { showNotificationsSheet = true },
                            size = headerIconBtnSize,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Release alerts",
                                tint = neu.textPrimary,
                                modifier = Modifier.size(if (responsive.isSmallWidth) 18.dp else 20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp, end = 6.dp)
                                .size(9.dp)
                                .scale(if (reduceMotion) 1f else dotScale)
                                .clip(CircleShape)
                                .background(neu.accentCyan)
                        )
                    }
                    Surface(
                        onClick = onProfileClick,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, neu.accent),
                        modifier = Modifier
                            .size(headerIconBtnSize)
                            .testTag("home_profile_avatar")
                    ) {
                        if (!userProfile?.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = userProfile?.photoUrl,
                                contentDescription = "Profile",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(neu.elevated)
                            ) {
                                Text(
                                    text = firstName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = neu.accent
                                )
                            }
                        }
                    }
                }
            }
        }

        if (availableUpdate != null) {
            item(key = "home_update_available_banner") {
                val cfg = availableUpdate.config
                val bannerAccent = if (cfg.isMandatory) AmberWarning else VioletPrimary
                NeumorphicCard(
                    onClick = onOpenUpdatePopup,
                    cornerRadius = 20.dp,
                    accentBorder = bannerAccent.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizPad)
                        .testTag("home_update_available_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        bannerAccent.copy(alpha = if (neu.isDark) 0.22f else 0.12f),
                                        CyanAccent.copy(alpha = if (neu.isDark) 0.12f else 0.06f)
                                    )
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(bannerAccent.copy(alpha = 0.22f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = bannerAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (cfg.isMandatory) {
                                    "Important Update: v${cfg.latestVersionName}"
                                } else {
                                    "Update Ready: v${cfg.latestVersionName}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = neu.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tap to download & install Build ${cfg.latestVersionCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = neu.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = bannerAccent
                        ) {
                            Text(
                                text = "Update",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!isOnline) {
            item {
                NeumorphicCard(
                    cornerRadius = 16.dp,
                    accentBorder = AmberWarning.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizPad)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.WifiOff, contentDescription = null, tint = AmberWarning)
                        Text(
                            text = "Offline mode active. Downloaded tracks remain ready.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = neu.textPrimary
                        )
                    }
                }
            }
        }

        when (dashboardState) {
            is UiState.Loading -> {
                item { ShimmerCatalogPlaceholder() }
            }
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        title = "Connection Interrupted",
                        subtitle = dashboardState.message,
                        actionLabel = "Browse Library",
                        onAction = onExploreAllClick
                    )
                }
            }
            is UiState.Success -> {
                val data = dashboardState.data
                val featuredSong = data.songs.firstOrNull { it.isFeatured } ?: data.songs.firstOrNull()

                // Featured Music Banner
                item {
                    NeumorphicCard(
                        onClick = if (featuredSong != null) {
                            { onPlaySong(featuredSong, data.songs) }
                        } else null,
                        cornerRadius = 24.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizPad)
                            .heightIn(min = 188.dp)
                            .testTag("featured_music_banner")
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 188.dp)) {
                            val bannerContext = LocalContext.current
                            val bannerPrimaryUrl = remember(featuredSong?.coverImageUrl) {
                                val candidate = DriveLinkParser.normalizeImageUrl(featuredSong?.coverImageUrl)
                                if (candidate != null && candidate.startsWith("file://", ignoreCase = true)) {
                                    val localPath = Uri.parse(candidate).path
                                    if (localPath != null && File(localPath).exists()) candidate else null
                                } else {
                                    candidate
                                }
                            }
                            var activeBannerUrl by remember(bannerPrimaryUrl) { mutableStateOf(bannerPrimaryUrl) }
                            var bannerFallbackAttempts by remember(bannerPrimaryUrl) { mutableStateOf(0) }

                            if (featuredSong != null && !activeBannerUrl.isNullOrBlank()) {
                                val bannerReq = remember(activeBannerUrl, bannerContext) {
                                    ImageRequest.Builder(bannerContext)
                                        .data(activeBannerUrl)
                                        .crossfade(true)
                                        .build()
                                }
                                AsyncImage(
                                    model = bannerReq,
                                    contentDescription = featuredSong.title,
                                    placeholder = painterResource(id = R.drawable.img_hero_featured),
                                    error = painterResource(id = R.drawable.img_hero_featured),
                                    onError = {
                                        if (bannerFallbackAttempts < 4) {
                                            val fallback = DriveLinkParser.fallbackImageUrlFor(activeBannerUrl)
                                            if (!fallback.isNullOrBlank() && fallback != activeBannerUrl) {
                                                bannerFallbackAttempts += 1
                                                activeBannerUrl = fallback
                                            }
                                        }
                                    },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_hero_featured),
                                    contentDescription = "Featured studio showcase",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                ObsidianBlack.copy(alpha = 0.90f),
                                                ObsidianBlack.copy(alpha = 0.52f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 188.dp)
                                    .padding(if (responsive.isSmallWidth) 14.dp else 20.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "FEATURED PREMIERE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF67E8F9),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = featuredSong?.title ?: "Original Studio Vault",
                                            style = if (responsive.isSmallWidth) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = featuredSong?.let { "${it.artistName} • ${it.genre}" }
                                                ?: "Add compositions from Creator Studio to start streaming",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFD6DAE6),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (featuredSong != null) {
                                        Spacer(modifier = Modifier.width(12.dp))
                                        NeumorphicIconButton(
                                            onClick = { onPlaySong(featuredSong, data.songs) },
                                            size = 48.dp,
                                            isAccent = true
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Play featured"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Animated Daily Listening Streak & Trophy Progress Card
                item(key = "home_daily_streak_item") {
                    HomeDailyStreakCard(
                        stats = listeningStats,
                        playlistsCount = playlistsCount,
                        favouritesCount = favouriteIds.size,
                        onClick = onOpenStreakSheet
                    )
                }

                // Interactive Studio: Spin the Vibe, Remix & Loop, Ambient Mixer, Beat Pad, Drive Mode & Shake Skip
                item(key = "home_interactive_studio_item") {
                    InteractivePlaygroundStrip(
                        horizontalPaddingDp = horizPad,
                        activeAmbientCount = activeAmbientCount,
                        shakeToSkipEnabled = shakeToSkipEnabled,
                        isRemixActive = isRemixActive,
                        onOpenVibeWheel = onOpenVibeWheel,
                        onOpenRemixLab = onOpenRemixLab,
                        onOpenAmbientMixer = onOpenAmbientMixer,
                        onOpenBeatPad = onOpenBeatPad,
                        onOpenDriveMode = onOpenDriveMode,
                        onToggleShakeToSkip = onToggleShakeToSkip
                    )
                }

                if (data.songs.isEmpty() && data.albums.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Published Compositions Yet",
                            subtitle = "Original tracks published by the composer will appear here automatically.",
                            actionLabel = "Explore Catalog",
                            onAction = onExploreAllClick
                        )
                    }
                } else {
                    // Recently Played
                    if (recentlyPlayed.isNotEmpty()) {
                        item {
                            SectionHeader("Recently Played", "Continue where you paused")
                            Spacer(modifier = Modifier.height(10.dp))
                            val uniqueRecent = remember(recentlyPlayed) {
                                recentlyPlayed.distinctBy { it.songId }.take(10)
                            }
                            val songById = remember(data.songs) { data.songs.associateBy { it.id } }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = horizPad),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(uniqueRecent, key = { it.songId }) { entry ->
                                    val matchedSong = songById[entry.songId]
                                    val resolvedCover = matchedSong?.coverImageUrl?.takeIf { it.isNotBlank() }
                                        ?: entry.coverImageUrl
                                    MediaArtworkCard(
                                        title = matchedSong?.title?.takeIf { it.isNotBlank() } ?: entry.songTitle,
                                        subtitle = matchedSong?.artistName?.takeIf { it.isNotBlank() } ?: entry.artistName,
                                        imageUrl = resolvedCover,
                                        isPlaying = currentSongId == entry.songId && isPlaying,
                                        onClick = {
                                            matchedSong?.let { onPlaySong(it, data.songs) }
                                        },
                                        onPlayClick = {
                                            matchedSong?.let { onPlaySong(it, data.songs) }
                                        },
                                        testTag = "recent_played_card_${entry.songId}"
                                    )
                                }
                            }
                        }
                    }

                    // Recently Added Songs
                    if (data.recentlyAdded.isNotEmpty()) {
                        item {
                            SectionHeader("Recently Added", "Fresh from the studio")
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = horizPad),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(data.recentlyAdded.take(12), key = { it.id }) { song ->
                                    MediaArtworkCard(
                                        title = song.title,
                                        subtitle = song.artistName,
                                        imageUrl = song.coverImageUrl,
                                        isPlaying = currentSongId == song.id && isPlaying,
                                        badgeText = "NEW",
                                        onClick = { onPlaySong(song, data.recentlyAdded) },
                                        onPlayClick = { onPlaySong(song, data.recentlyAdded) },
                                        testTag = "recent_added_card_${song.id}"
                                    )
                                }
                            }
                        }
                    }

                    // Trending Compositions (Today / Week / Month)
                    item {
                        val tabs = listOf("Today", "This Week", "This Month")
                        val trendingSongs = when (trendingTabIndex) {
                            1 -> data.trendingWeek
                            2 -> data.trendingMonth
                            else -> data.trendingToday
                        }
                        Column {
                            SectionHeader("Trending Compositions", "Most listened across Resonance")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = horizPad, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(tabs) { idx, label ->
                                    NeumorphicChip(
                                        label = label,
                                        selected = trendingTabIndex == idx,
                                        onClick = { trendingTabIndex = idx },
                                        modifier = Modifier.testTag("trending_tab_$idx")
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.padding(horizontal = horizPad),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                trendingSongs.take(5).forEachIndexed { index, song ->
                                    SongRowItem(
                                        song = song,
                                        isCurrentSong = currentSongId == song.id,
                                        isPlaying = isPlaying,
                                        isFavourite = favouriteIds.contains(song.id),
                                        isDownloaded = downloadedIds.contains(song.id),
                                        trailingRank = index + 1,
                                        onPlayClick = { onPlaySong(song, trendingSongs) },
                                        onFavouriteClick = { onToggleFavourite(song.id) },
                                        onMoreClick = { onSongMoreClick(song) }
                                    )
                                }
                            }
                        }
                    }

                    // Popular Albums & New Releases
                    if (data.popularAlbums.isNotEmpty()) {
                        item {
                            SectionHeader("Popular Albums & Releases", "Complete studio collections")
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = horizPad),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(data.popularAlbums, key = { it.id }) { album ->
                                    MediaArtworkCard(
                                        title = album.title,
                                        subtitle = "${album.artistName} • ${album.releaseDate}",
                                        imageUrl = album.coverImageUrl,
                                        badgeText = if (data.newReleases.take(3).any { it.id == album.id }) "RELEASE" else null,
                                        onClick = { onAlbumClick(album) },
                                        testTag = "album_card_${album.id}"
                                    )
                                }
                            }
                        }
                    }

                    // Recommended Playlists
                    if (data.featuredPlaylists.isNotEmpty()) {
                        item {
                            SectionHeader("Recommended Playlists", "Curated moods & instrumentals")
                            Spacer(modifier = Modifier.height(10.dp))
                            val songByIdForPlaylists = remember(data.songs) { data.songs.associateBy { it.id } }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = horizPad),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(data.featuredPlaylists, key = { it.id }) { pl ->
                                    val plCover = pl.coverImageUrl.ifBlank {
                                        pl.songIds.firstNotNullOfOrNull { id ->
                                            songByIdForPlaylists[id]?.coverImageUrl?.takeIf { it.isNotBlank() }
                                        }.orEmpty()
                                    }
                                    MediaArtworkCard(
                                        title = pl.name,
                                        subtitle = "${pl.songIds.size} tracks",
                                        imageUrl = plCover,
                                        onClick = { onFeaturedPlaylistClick(pl) },
                                        testTag = "featured_playlist_card_${pl.id}"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // In-App Release Alerts Bottom Sheet
    if (showNotificationsSheet) {
        val data = (dashboardState as? UiState.Success)?.data
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = neu.surface,
            contentColor = neu.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = horizPad, vertical = 8.dp)
                    .testTag("release_alerts_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = neu.accent)
                    Column {
                        Text("Release Alerts & Drops", style = MaterialTheme.typography.titleLarge, color = neu.textPrimary)
                        Text("Newest studio tracks, albums & playlists", style = MaterialTheme.typography.bodySmall, color = neu.textSecondary)
                    }
                }
                HorizontalDivider(color = neu.borderHighlight)

                val latestSongs = data?.recentlyAdded?.take(6).orEmpty()
                val latestAlbums = data?.newReleases?.take(3).orEmpty()

                if (latestSongs.isEmpty() && latestAlbums.isEmpty()) {
                    Text(
                        text = "You're all caught up! New compositions will appear here as soon as they drop.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (responsive.isShortHeight) 240.dp else 420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        if (latestAlbums.isNotEmpty()) {
                            item {
                                Text("Latest Albums", style = MaterialTheme.typography.labelLarge, color = neu.accent)
                            }
                            items(latestAlbums, key = { "alert_alb_${it.id}" }) { album ->
                                NeumorphicCard(
                                    onClick = {
                                        showNotificationsSheet = false
                                        onAlbumClick(album)
                                    },
                                    cornerRadius = 16.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ResonanceArtwork(
                                            imageUrl = album.coverImageUrl,
                                            contentDescription = album.title,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(album.title, style = MaterialTheme.typography.titleSmall, color = neu.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("New Album • ${album.artistName}", style = MaterialTheme.typography.bodySmall, color = neu.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(Icons.Filled.Album, contentDescription = null, tint = neu.accentCyan)
                                    }
                                }
                            }
                        }

                        if (latestSongs.isNotEmpty()) {
                            item {
                                Text("Fresh Releases", style = MaterialTheme.typography.labelLarge, color = neu.accent)
                            }
                            items(latestSongs, key = { "alert_song_${it.id}" }) { song ->
                                NeumorphicCard(
                                    onClick = {
                                        showNotificationsSheet = false
                                        onPlaySong(song, latestSongs)
                                    },
                                    cornerRadius = 16.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ResonanceArtwork(
                                            imageUrl = song.coverImageUrl,
                                            contentDescription = song.title,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(song.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = neu.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${song.artistName} • ${song.genre}", style = MaterialTheme.typography.bodySmall, color = neu.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(Icons.Filled.MusicNote, contentDescription = "Play", tint = neu.accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    Column(modifier = Modifier.padding(horizontal = responsive.horizontalPadding)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = neu.textPrimary
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = neu.textSecondary
            )
        }
    }
}
