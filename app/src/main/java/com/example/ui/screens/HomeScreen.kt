package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.Album
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.PlayHistoryEntry
import com.example.domain.model.Song
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MediaArtworkCard
import com.example.ui.components.ShimmerCatalogPlaceholder
import com.example.ui.components.SongRowItem
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.CatalogDashboardData
import java.util.Calendar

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
    onExploreAllClick: () -> Unit
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }
    val firstName = userProfile?.displayName?.substringBefore(" ")?.takeIf { it.isNotBlank() } ?: "Listener"
    var trendingTabIndex by remember { mutableIntStateOf(0) }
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
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = firstName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onSearchClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search catalog",
                            tint = TextPrimary
                        )
                    }
                    Box(contentAlignment = Alignment.TopEnd) {
                        IconButton(
                            onClick = onExploreAllClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_notifications_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "New releases",
                                tint = TextPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(top = 10.dp, end = 10.dp)
                                .size(9.dp)
                                .scale(if (reduceMotion) 1f else dotScale)
                                .clip(CircleShape)
                                .background(CyanAccent)
                        )
                    }
                    Surface(
                        onClick = onProfileClick,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, VioletPrimary),
                        modifier = Modifier
                            .size(40.dp)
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
                                    .background(CharcoalElevated)
                            ) {
                                Text(
                                    text = firstName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VioletPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isOnline) {
            item {
                Surface(
                    color = AmberWarning.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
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
                            color = TextPrimary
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
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(196.dp)
                            .clickable(enabled = featuredSong != null) {
                                featuredSong?.let { onPlaySong(it, data.songs) }
                            }
                            .testTag("featured_music_banner"),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (featuredSong != null && featuredSong.coverImageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = featuredSong.coverImageUrl,
                                    contentDescription = featuredSong.title,
                                    placeholder = painterResource(id = R.drawable.img_hero_featured),
                                    error = painterResource(id = R.drawable.img_hero_featured),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_hero_featured),
                                    contentDescription = "Featured studio showcase",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                ObsidianBlack.copy(alpha = 0.92f),
                                                ObsidianBlack.copy(alpha = 0.55f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    color = VioletPrimary.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "FEATURED PREMIERE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = featuredSong?.title ?: "Original Studio Vault",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = featuredSong?.let { "${it.artistName} • ${it.genre}" }
                                                ?: "Add compositions from Admin Studio to start streaming",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (featuredSong != null) {
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Surface(
                                            onClick = { onPlaySong(featuredSong, data.songs) },
                                            shape = CircleShape,
                                            color = VioletPrimary,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = "Play featured",
                                                    tint = ObsidianBlack
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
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
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(recentlyPlayed.take(10), key = { it.songId }) { entry ->
                                    val matchedSong = data.songs.firstOrNull { it.id == entry.songId }
                                    MediaArtworkCard(
                                        title = entry.songTitle,
                                        subtitle = entry.artistName,
                                        imageUrl = entry.coverImageUrl,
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
                                contentPadding = PaddingValues(horizontal = 20.dp),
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
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                tabs.forEachIndexed { idx, label ->
                                    FilterChip(
                                        selected = trendingTabIndex == idx,
                                        onClick = { trendingTabIndex = idx },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VioletPrimary.copy(alpha = 0.25f),
                                            selectedLabelColor = VioletPrimary
                                        ),
                                        modifier = Modifier.testTag("trending_tab_$idx")
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp),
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
                                contentPadding = PaddingValues(horizontal = 20.dp),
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
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(data.featuredPlaylists, key = { it.id }) { pl ->
                                    MediaArtworkCard(
                                        title = pl.name,
                                        subtitle = "${pl.songIds.size} tracks",
                                        imageUrl = pl.coverImageUrl,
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
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
