package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.Song
import com.example.domain.model.UiState
import com.example.domain.model.VideoPlaylist
import com.example.domain.model.VideoSong
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.NeumorphicButton
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.NeumorphicChip
import com.example.ui.components.NeumorphicIconButton
import com.example.ui.components.ResonanceArtwork
import com.example.ui.components.ShimmerCatalogPlaceholder
import com.example.ui.components.neumorphicInset
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.AdminData
import com.example.ui.viewmodel.AdminViewModel

private sealed interface DeleteTarget {
    val label: String
    data class SongTarget(val song: Song) : DeleteTarget {
        override val label: String get() = song.title
    }
    data class AlbumTarget(val album: Album) : DeleteTarget {
        override val label: String get() = album.title
    }
    data class ArtistTarget(val artist: Artist) : DeleteTarget {
        override val label: String get() = artist.name
    }
    data class PlaylistTarget(val playlist: FeaturedPlaylist) : DeleteTarget {
        override val label: String get() = playlist.name
    }
    data class VideoTarget(val video: VideoSong) : DeleteTarget {
        override val label: String get() = video.title
    }
    data class VideoPlaylistTarget(val playlist: VideoPlaylist) : DeleteTarget {
        override val label: String get() = playlist.name
    }
}

@Composable
fun AdminDashboardScreen(
    adminState: UiState<AdminData>,
    isSaving: Boolean,
    statusMessage: String?,
    adminViewModel: AdminViewModel,
    onPreviewSong: (Song) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val horizontalPad = responsive.horizontalPadding
    val batchProgress by adminViewModel.batchUploadProgress.collectAsStateWithLifecycle()
    val batchFraction by adminViewModel.batchUploadFraction.collectAsStateWithLifecycle()
    val coverUploadState by adminViewModel.coverUploadState.collectAsStateWithLifecycle()
    val audioUploadState by adminViewModel.audioUploadState.collectAsStateWithLifecycle()
    val apkUploadState by adminViewModel.apkUploadState.collectAsStateWithLifecycle()
    val appReleaseConfig by adminViewModel.appReleaseConfig.collectAsStateWithLifecycle()
    val pendingDriveConsent by adminViewModel.pendingDriveConsent.collectAsStateWithLifecycle()

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        adminViewModel.onDriveConsentResult(
            context = context,
            resultOk = result.resultCode == Activity.RESULT_OK,
            data = result.data
        )
    }

    LaunchedEffect(pendingDriveConsent) {
        val intentSender = pendingDriveConsent ?: return@LaunchedEffect
        runCatching {
            driveConsentLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        }.onFailure {
            adminViewModel.clearPendingDriveConsent()
            adminViewModel.onDriveConsentResult(context, resultOk = false, data = null)
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedUserFilter by remember { mutableStateOf(AdminUserFilter.ALL) }
    var userSearchQuery by remember { mutableStateOf("") }

    var showSongSheet by remember { mutableStateOf(false) }
    var showBatchSheet by remember { mutableStateOf(false) }
    var editingSong by remember { mutableStateOf<Song?>(null) }

    var showArtistSheet by remember { mutableStateOf(false) }
    var editingArtist by remember { mutableStateOf<Artist?>(null) }

    var showAlbumSheet by remember { mutableStateOf(false) }
    var editingAlbum by remember { mutableStateOf<Album?>(null) }

    var showPlaylistSheet by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<FeaturedPlaylist?>(null) }

    var showVideoSheet by remember { mutableStateOf(false) }
    var editingVideo by remember { mutableStateOf<VideoSong?>(null) }

    var showVideoPlaylistSheet by remember { mutableStateOf(false) }
    var editingVideoPlaylist by remember { mutableStateOf<VideoPlaylist?>(null) }

    var pendingDelete by remember { mutableStateOf<DeleteTarget?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_dashboard_screen"),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Streamlined Studio Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    NeumorphicIconButton(
                        onClick = onBack,
                        size = if (responsive.isSmallWidth) 38.dp else 42.dp
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = neu.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(if (responsive.isSmallWidth) 8.dp else 10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Creator Studio",
                            style = if (responsive.isSmallWidth) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = neu.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Drive Catalog & Group Releases",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (selectedTab == 0 || selectedTab == 1) {
                        NeumorphicIconButton(
                            onClick = { adminViewModel.refreshUserCount() },
                            size = if (responsive.isSmallWidth) 36.dp else 40.dp,
                            modifier = Modifier.testTag("admin_refresh_analytics_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh analytics & users",
                                tint = neu.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else if (selectedTab == 2) {
                        NeumorphicButton(
                            onClick = {
                                adminViewModel.resetUploadStates()
                                showBatchSheet = true
                            },
                            isAccent = false,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = if (responsive.isSmallWidth) 8.dp else 10.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("admin_batch_upload_button")
                        ) {
                            Icon(Icons.Filled.LibraryAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = neu.accent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Group", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    } else if (selectedTab == 3) {
                        NeumorphicButton(
                            onClick = {
                                editingVideoPlaylist = null
                                showVideoPlaylistSheet = true
                            },
                            isAccent = false,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = if (responsive.isSmallWidth) 8.dp else 10.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("admin_add_video_playlist_button")
                        ) {
                            Icon(Icons.Filled.PlaylistPlay, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoseFavourite)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Playlist", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }

                    if (selectedTab != 1 && selectedTab != 7) {
                        NeumorphicButton(
                            onClick = {
                                adminViewModel.resetUploadStates()
                                when (selectedTab) {
                                    0, 2 -> {
                                        editingSong = null
                                        showSongSheet = true
                                    }
                                    3 -> {
                                        editingVideo = null
                                        showVideoSheet = true
                                    }
                                    4 -> {
                                        editingAlbum = null
                                        showAlbumSheet = true
                                    }
                                    5 -> {
                                        editingArtist = null
                                        showArtistSheet = true
                                    }
                                    else -> {
                                        editingPlaylist = null
                                        showPlaylistSheet = true
                                    }
                                }
                            },
                            isAccent = true,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = if (responsive.isSmallWidth) 10.dp else 12.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("admin_add_entity_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when (selectedTab) {
                                    0, 2 -> "Track"
                                    3 -> "Video"
                                    4 -> "Album"
                                    5 -> "Artist"
                                    else -> "Playlist"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Animated Status Banner
        item {
            AnimatedVisibility(
                visible = !statusMessage.isNullOrBlank(),
                enter = fadeIn(spring()),
                exit = fadeOut(spring())
            ) {
                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CyanAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { adminViewModel.clearStatusMessage() }) {
                                Text("Dismiss", color = CyanAccent)
                            }
                        }
                    }
                }
            }
        }

        when (adminState) {
            is UiState.Loading -> {
                item { ShimmerCatalogPlaceholder() }
            }
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        title = "Admin Access Denied",
                        subtitle = adminState.message
                    )
                }
            }
            is UiState.Success -> {
                val data = adminState.data
                val stats = data.stats

                // Scrollable Studio Tabs (Analytics + Users + Catalog Management)
                item {
                    val tabItems = listOf(
                        Triple("Analytics", null, Icons.Filled.BarChart),
                        Triple("Users", data.analytics.totalRegisteredUsers, Icons.Filled.Group),
                        Triple("Tracks", data.songs.size, Icons.Filled.LibraryMusic),
                        Triple("Videos", data.videoSongs.size, Icons.Filled.OndemandVideo),
                        Triple("Albums", data.albums.size, Icons.Filled.Album),
                        Triple("Artists", data.artists.size, Icons.Filled.Person),
                        Triple("Playlists", data.featuredPlaylists.size, Icons.AutoMirrored.Filled.QueueMusic),
                        Triple("App Update", null, Icons.Filled.SystemUpdate)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = horizontalPad),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("admin_tabs_row")
                    ) {
                        items(tabItems.size) { idx ->
                            val (label, count, icon) = tabItems[idx]
                            val chipLabel = if (count != null) "$label ($count)" else label
                            NeumorphicChip(
                                label = chipLabel,
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("admin_tab_${label.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }

                // Compact KPI Strip + Search Bar on Catalog Management tabs (2..6)
                if (selectedTab in 2..6) {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                StudioMetricCard(
                                    label = "Tracks",
                                    value = "${stats.totalSongs}",
                                    icon = Icons.Filled.MusicNote,
                                    accent = VioletPrimary
                                )
                            }
                            item {
                                StudioMetricCard(
                                    label = "Live",
                                    value = "${stats.publishedSongs}",
                                    icon = Icons.Filled.Public,
                                    accent = EmeraldSuccess
                                )
                            }
                            item {
                                StudioMetricCard(
                                    label = "Plays",
                                    value = "${stats.totalPlays}",
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    accent = CyanAccent
                                )
                            }
                            item {
                                StudioMetricCard(
                                    label = "Albums",
                                    value = "${stats.totalAlbums}",
                                    icon = Icons.Filled.Album,
                                    accent = ElectricBlue
                                )
                            }
                            item {
                                StudioMetricCard(
                                    label = "Artists",
                                    value = "${stats.totalArtists}",
                                    icon = Icons.Filled.Person,
                                    accent = AmberWarning
                                )
                            }
                            item {
                                StudioMetricCard(
                                    label = "Listeners",
                                    value = "${stats.registeredUsers}",
                                    icon = Icons.Filled.Group,
                                    accent = RoseFavourite
                                )
                            }
                        }
                    }

                    // Inline Search Bar
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = when (selectedTab) {
                                        2 -> "Search tracks by title, artist, genre or language..."
                                        3 -> "Search YouTube video songs & video playlists..."
                                        4 -> "Search albums..."
                                        5 -> "Search artists..."
                                        else -> "Search playlists..."
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad)
                        )
                    }
                }

                // Tab Content Lists
                when (selectedTab) {
                    0 -> {
                        adminAnalyticsContent(
                            analytics = data.analytics,
                            onPreviewSong = onPreviewSong,
                            onOpenUsersTab = { filter ->
                                selectedUserFilter = filter
                                selectedTab = 1
                            }
                        )
                    }

                    1 -> {
                        adminUsersTabContent(
                            analytics = data.analytics,
                            selectedFilter = selectedUserFilter,
                            onFilterChange = { selectedUserFilter = it },
                            searchQuery = userSearchQuery,
                            onSearchQueryChange = { userSearchQuery = it }
                        )
                    }

                    2 -> {
                        val filteredSongs = data.songs.filter {
                            searchQuery.isBlank() ||
                                it.title.contains(searchQuery, ignoreCase = true) ||
                                it.artistName.contains(searchQuery, ignoreCase = true) ||
                                it.genre.contains(searchQuery, ignoreCase = true) ||
                                it.language.contains(searchQuery, ignoreCase = true)
                        }
                        if (filteredSongs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = if (data.songs.isEmpty()) "No Tracks Yet" else "No Matching Tracks",
                                    subtitle = if (data.songs.isEmpty()) {
                                        "Tap + Track or Group above to upload your first Google Drive MP3."
                                    } else {
                                        "Try clearing or refining your search query."
                                    }
                                )
                            }
                        } else {
                            items(filteredSongs, key = { it.id }) { song ->
                                AdminSongCard(
                                    song = song,
                                    onPreview = { onPreviewSong(song) },
                                    onTogglePublished = { adminViewModel.toggleSongPublished(song) },
                                    onEdit = {
                                        editingSong = song
                                        showSongSheet = true
                                    },
                                    onDelete = { pendingDelete = DeleteTarget.SongTarget(song) }
                                )
                            }
                        }
                    }

                    3 -> {
                        if (data.videoPlaylists.isNotEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Video Playlists (${data.videoPlaylists.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = neu.textPrimary,
                                        modifier = Modifier.padding(horizontal = horizontalPad)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = horizontalPad),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(data.videoPlaylists, key = { it.id }) { vpl ->
                                            AdminVideoPlaylistMiniCard(
                                                playlist = vpl,
                                                onEdit = {
                                                    editingVideoPlaylist = vpl
                                                    showVideoPlaylistSheet = true
                                                },
                                                onDelete = { pendingDelete = DeleteTarget.VideoPlaylistTarget(vpl) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val filteredVideos = data.videoSongs.filter {
                            searchQuery.isBlank() ||
                                it.title.contains(searchQuery, ignoreCase = true) ||
                                it.artistName.contains(searchQuery, ignoreCase = true) ||
                                it.language.contains(searchQuery, ignoreCase = true) ||
                                (it.playlistName?.contains(searchQuery, ignoreCase = true) == true)
                        }
                        if (filteredVideos.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = if (data.videoSongs.isEmpty()) "No YouTube Video Songs Yet" else "No Matching Videos",
                                    subtitle = if (data.videoSongs.isEmpty()) {
                                        "Tap + Video above to paste a YouTube channel link, auto-fetch thumbnail, and publish with playlists."
                                    } else {
                                        "Try clearing or refining your search query."
                                    }
                                )
                            }
                        } else {
                            items(filteredVideos, key = { it.id }) { video ->
                                AdminVideoSongCard(
                                    video = video,
                                    onOpenYouTube = { openYouTubeVideo(context, video.youtubeUrl) },
                                    onTogglePublished = { adminViewModel.toggleVideoSongPublished(video) },
                                    onEdit = {
                                        editingVideo = video
                                        showVideoSheet = true
                                    },
                                    onDelete = { pendingDelete = DeleteTarget.VideoTarget(video) }
                                )
                            }
                        }
                    }

                    4 -> {
                        val filteredAlbums = data.albums.filter {
                            searchQuery.isBlank() ||
                                it.title.contains(searchQuery, ignoreCase = true) ||
                                it.artistName.contains(searchQuery, ignoreCase = true)
                        }
                        if (filteredAlbums.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Albums Yet",
                                    subtitle = "Tap + Album above to group your tracks into an album."
                                )
                            }
                        } else {
                            items(filteredAlbums, key = { it.id }) { album ->
                                AdminCatalogEntityCard(
                                    imageUrl = album.coverImageUrl,
                                    title = album.title,
                                    subtitle = "${album.artistName} • ${album.releaseDate} • ${album.genre}",
                                    onEdit = {
                                        editingAlbum = album
                                        showAlbumSheet = true
                                    },
                                    onDelete = { pendingDelete = DeleteTarget.AlbumTarget(album) }
                                )
                            }
                        }
                    }

                    5 -> {
                        val filteredArtists = data.artists.filter {
                            searchQuery.isBlank() ||
                                it.name.contains(searchQuery, ignoreCase = true) ||
                                it.genre.contains(searchQuery, ignoreCase = true)
                        }
                        if (filteredArtists.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Artists Yet",
                                    subtitle = "Tap + Artist above or add an artist inline while uploading a track."
                                )
                            }
                        } else {
                            items(filteredArtists, key = { it.id }) { artist ->
                                AdminCatalogEntityCard(
                                    imageUrl = artist.photoUrl,
                                    title = artist.name,
                                    subtitle = artist.genre.ifBlank { "Original Artist" },
                                    onEdit = {
                                        editingArtist = artist
                                        showArtistSheet = true
                                    },
                                    onDelete = { pendingDelete = DeleteTarget.ArtistTarget(artist) }
                                )
                            }
                        }
                    }

                    6 -> {
                        val filteredPlaylists = data.featuredPlaylists.filter {
                            searchQuery.isBlank() ||
                                it.name.contains(searchQuery, ignoreCase = true)
                        }
                        if (filteredPlaylists.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Featured Playlists",
                                    subtitle = "Tap + Playlist above to curate a featured collection for Home."
                                )
                            }
                        } else {
                            items(filteredPlaylists, key = { it.id }) { fp ->
                                AdminCatalogEntityCard(
                                    imageUrl = fp.coverImageUrl,
                                    title = fp.name,
                                    subtitle = "${fp.songIds.size} tracks • ${fp.description.ifBlank { "Curated playlist" }}",
                                    onEdit = {
                                        editingPlaylist = fp
                                        showPlaylistSheet = true
                                    },
                                    onDelete = { pendingDelete = DeleteTarget.PlaylistTarget(fp) }
                                )
                            }
                        }
                    }

                    7 -> {
                        item(key = "admin_app_updates_tab") {
                            AdminAppUpdatesTabContent(
                                currentRelease = appReleaseConfig,
                                apkUploadState = apkUploadState,
                                screenshotUploadState = coverUploadState,
                                isSaving = isSaving,
                                onUploadApkToDrive = { apkUri, onUploaded ->
                                    adminViewModel.uploadApkReleaseToDrive(
                                        context = context,
                                        apkUri = apkUri
                                    ) { result ->
                                        onUploaded(result)
                                    }
                                },
                                onUploadScreenshotToDrive = { imageUri, onUploaded ->
                                    adminViewModel.uploadCoverImageToDrive(
                                        context = context,
                                        imageUri = imageUri,
                                        labelPrefix = "release_screenshot"
                                    ) { result ->
                                        onUploaded(result.publicImageUrl)
                                    }
                                },
                                onSaveRelease = { code, name, url, screenshotUrl, notes, mandatory, active ->
                                    adminViewModel.saveAppReleaseConfig(
                                        latestVersionCode = code,
                                        latestVersionName = name,
                                        downloadUrl = url,
                                        releaseNotes = notes,
                                        isMandatory = mandatory,
                                        isActive = active,
                                        screenshotUrl = screenshotUrl
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val successData = (adminState as? UiState.Success)?.data
    if (successData != null) {
        if (showSongSheet) {
            SongEditorSheet(
                existingSong = editingSong,
                artists = successData.artists,
                albums = successData.albums,
                featuredPlaylists = successData.featuredPlaylists,
                isSaving = isSaving,
                coverUploadState = coverUploadState,
                audioUploadState = audioUploadState,
                adminViewModel = adminViewModel,
                onPreviewSong = onPreviewSong,
                onDismiss = {
                    adminViewModel.resetUploadStates()
                    showSongSheet = false
                }
            )
        }

        if (showBatchSheet) {
            BatchSongUploadSheet(
                artists = successData.artists,
                albums = successData.albums,
                featuredPlaylists = successData.featuredPlaylists,
                isSaving = isSaving,
                batchProgress = batchProgress,
                batchFraction = batchFraction,
                coverUploadState = coverUploadState,
                adminViewModel = adminViewModel,
                onDismiss = {
                    adminViewModel.resetUploadStates()
                    showBatchSheet = false
                }
            )
        }

        if (showArtistSheet) {
            ArtistEditorSheet(
                existingArtist = editingArtist,
                isSaving = isSaving,
                coverUploadState = coverUploadState,
                adminViewModel = adminViewModel,
                onDismiss = {
                    adminViewModel.resetUploadStates()
                    showArtistSheet = false
                },
                onSave = { name, bio, photo, genre ->
                    adminViewModel.saveArtist(
                        name = name,
                        biography = bio,
                        photoUrl = photo,
                        genre = genre,
                        existingArtist = editingArtist
                    ) {
                        adminViewModel.resetUploadStates()
                        showArtistSheet = false
                    }
                }
            )
        }

        if (showAlbumSheet) {
            AlbumEditorSheet(
                existingAlbum = editingAlbum,
                artists = successData.artists,
                isSaving = isSaving,
                coverUploadState = coverUploadState,
                adminViewModel = adminViewModel,
                onDismiss = {
                    adminViewModel.resetUploadStates()
                    showAlbumSheet = false
                },
                onSave = { title, artist, cover, date, genre ->
                    adminViewModel.saveAlbum(
                        context = context,
                        title = title,
                        artist = artist,
                        coverImageUrl = cover,
                        releaseDate = date,
                        genre = genre,
                        existingAlbum = editingAlbum
                    ) {
                        adminViewModel.resetUploadStates()
                        showAlbumSheet = false
                    }
                }
            )
        }

        if (showPlaylistSheet) {
            FeaturedPlaylistEditorSheet(
                existingPlaylist = editingPlaylist,
                songs = successData.songs,
                isSaving = isSaving,
                coverUploadState = coverUploadState,
                adminViewModel = adminViewModel,
                onDismiss = {
                    adminViewModel.resetUploadStates()
                    showPlaylistSheet = false
                },
                onSave = { name, desc, cover, songIds ->
                    adminViewModel.saveFeaturedPlaylist(
                        context = context,
                        name = name,
                        description = desc,
                        coverImageUrl = cover,
                        songIds = songIds,
                        existingPlaylist = editingPlaylist
                    ) {
                        adminViewModel.resetUploadStates()
                        showPlaylistSheet = false
                    }
                }
            )
        }

        if (showVideoSheet) {
            VideoSongEditorSheet(
                existingVideo = editingVideo,
                videoPlaylists = successData.videoPlaylists,
                isSaving = isSaving,
                adminViewModel = adminViewModel,
                onDismiss = { showVideoSheet = false }
            )
        }

        if (showVideoPlaylistSheet) {
            VideoPlaylistEditorSheet(
                existingPlaylist = editingVideoPlaylist,
                allVideos = successData.videoSongs,
                isSaving = isSaving,
                onDismiss = { showVideoPlaylistSheet = false },
                onSave = { name, desc, thumb, videoIds ->
                    adminViewModel.saveVideoPlaylist(
                        name = name,
                        description = desc,
                        thumbnailUrl = thumb,
                        videoIds = videoIds,
                        existingPlaylist = editingVideoPlaylist
                    ) {
                        showVideoPlaylistSheet = false
                    }
                }
            )
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove \"${target.label}\"?") },
            text = { Text("This permanently deletes the item from the catalog.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoseFavourite,
                        contentColor = Color.White
                    ),
                    onClick = {
                        when (target) {
                            is DeleteTarget.SongTarget -> adminViewModel.deleteSong(target.song.id)
                            is DeleteTarget.AlbumTarget -> adminViewModel.deleteAlbum(target.album.id)
                            is DeleteTarget.ArtistTarget -> adminViewModel.deleteArtist(target.artist.id)
                            is DeleteTarget.PlaylistTarget -> adminViewModel.deleteFeaturedPlaylist(target.playlist.id)
                            is DeleteTarget.VideoTarget -> adminViewModel.deleteVideoSong(target.video.id)
                            is DeleteTarget.VideoPlaylistTarget -> adminViewModel.deleteVideoPlaylist(target.playlist.id)
                        }
                        pendingDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StudioMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color
) {
    val neu = LocalNeumorphicColors.current
    NeumorphicCard(
        cornerRadius = 20.dp,
        accentBorder = accent.copy(alpha = 0.28f),
        modifier = Modifier.width(114.dp)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f))
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = neu.textPrimary
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = neu.textSecondary
                )
            }
        }
    }
}

@Composable
private fun AdminSongCard(
    song: Song,
    onPreview: () -> Unit,
    onTogglePublished: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val responsive = LocalResponsiveWindowInfo.current
    NeumorphicCard(
        onClick = onEdit,
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResonanceArtwork(
                    imageUrl = song.coverImageUrl,
                    contentDescription = song.title,
                    modifier = Modifier.size(if (responsive.isSmallWidth) 48.dp else 56.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (song.isPublished) EmeraldSuccess.copy(alpha = 0.18f) else AmberWarning.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = if (song.isPublished) "LIVE" else "DRAFT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (song.isPublished) EmeraldSuccess else AmberWarning,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(song.artistName)
                            if (song.genre.isNotBlank()) append(" • ${song.genre}")
                            if (song.language.isNotBlank()) append(" • ${song.language}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!song.albumTitle.isNullOrBlank()) {
                        Text(
                            text = "Album: ${song.albumTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (DriveLinkParser.isLocalDeviceUri(song.coverImageUrl)) {
                        Text(
                            text = "Local cover only • Edit & re-pick to upload to Drive",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberWarning,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPreview,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Preview", tint = CyanAccent)
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit song", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete song", tint = RoseFavourite)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (song.isPublished) "Published" else "Draft",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Switch(
                        checked = song.isPublished,
                        onCheckedChange = { onTogglePublished() }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminVideoPlaylistMiniCard(
    playlist: VideoPlaylist,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    NeumorphicCard(
        onClick = onEdit,
        cornerRadius = 16.dp,
        accentBorder = RoseFavourite.copy(alpha = 0.25f),
        modifier = Modifier.width(210.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ResonanceArtwork(
                imageUrl = playlist.thumbnailUrl,
                contentDescription = playlist.name,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(width = 56.dp, height = 38.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${playlist.videoIds.size} video(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete playlist", tint = RoseFavourite, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AdminVideoSongCard(
    video: VideoSong,
    onOpenYouTube: () -> Unit,
    onTogglePublished: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val responsive = LocalResponsiveWindowInfo.current
    NeumorphicCard(
        onClick = onEdit,
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResonanceArtwork(
                    imageUrl = video.thumbnailUrl,
                    contentDescription = video.title,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(width = 88.dp, height = 54.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (video.isPublished) EmeraldSuccess.copy(alpha = 0.18f) else AmberWarning.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = if (video.isPublished) "LIVE" else "DRAFT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (video.isPublished) EmeraldSuccess else AmberWarning,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = listOfNotNull(
                            video.artistName.takeIf { it.isNotBlank() },
                            video.genre.takeIf { it.isNotBlank() },
                            video.language.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!video.playlistName.isNullOrBlank()) {
                        Text(
                            text = "Video Playlist: ${video.playlistName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoseFavourite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenYouTube, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open on YouTube", tint = RoseFavourite)
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit video", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete video", tint = RoseFavourite)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (video.isPublished) "Published" else "Draft",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = video.isPublished,
                        onCheckedChange = { onTogglePublished() }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminCatalogEntityCard(
    imageUrl: String,
    title: String,
    subtitle: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val responsive = LocalResponsiveWindowInfo.current
    NeumorphicCard(
        onClick = onEdit,
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = responsive.horizontalPadding)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ResonanceArtwork(
                imageUrl = imageUrl,
                contentDescription = title,
                modifier = Modifier.size(if (responsive.isSmallWidth) 46.dp else 54.dp)
            )
            Spacer(modifier = Modifier.width(if (responsive.isSmallWidth) 10.dp else 12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (DriveLinkParser.isLocalDeviceUri(imageUrl)) {
                    Text(
                        text = "Local image only • Tap to upload to Drive",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberWarning,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = RoseFavourite)
            }
        }
    }
}
