package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.VideoPlaylist
import com.example.domain.model.VideoSong
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.ResonanceArtwork
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.RoseFavourite

fun openYouTubeVideo(context: Context, youtubeUrl: String) {
    val cleanUrl = youtubeUrl.trim()
    if (cleanUrl.isBlank()) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "Unable to open YouTube link on this device.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun VideosScreen(
    videoSongs: List<VideoSong>,
    videoPlaylists: List<VideoPlaylist>,
    bottomContentPadding: Dp
) {
    val context = LocalContext.current
    val responsive = LocalResponsiveWindowInfo.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var selectedLanguage by remember { mutableStateOf<String?>(null) }

    val availableLanguages = remember(videoSongs) {
        videoSongs.map { it.language.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val selectedPlaylist = remember(videoPlaylists, selectedPlaylistId) {
        videoPlaylists.firstOrNull { it.id == selectedPlaylistId }
    }

    val filteredVideos = remember(videoSongs, selectedPlaylist, selectedLanguage, searchQuery) {
        val q = searchQuery.trim().lowercase()
        videoSongs.filter { video ->
            val matchesPlaylist = if (selectedPlaylist == null) {
                true
            } else {
                video.playlistId == selectedPlaylist.id || selectedPlaylist.videoIds.contains(video.id)
            }
            val matchesLanguage = selectedLanguage == null ||
                video.language.equals(selectedLanguage, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                video.title.lowercase().contains(q) ||
                video.artistName.lowercase().contains(q) ||
                video.genre.lowercase().contains(q) ||
                video.language.lowercase().contains(q) ||
                (video.playlistName?.lowercase()?.contains(q) == true)
            matchesPlaylist && matchesLanguage && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("videos_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Screen Title & YouTube Subtitle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = responsive.horizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoseFavourite.copy(alpha = 0.16f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.OndemandVideo,
                        contentDescription = null,
                        tint = RoseFavourite,
                        modifier = Modifier.padding(10.dp).size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Video Songs",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Official music videos & playlists • Opens directly on YouTube",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search video songs, playlists, languages...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = responsive.horizontalPadding)
                    .testTag("videos_search_input")
            )
        }

        // Language Filter Chips (when available)
        if (availableLanguages.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = responsive.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedLanguage == null,
                        onClick = { selectedLanguage = null },
                        label = { Text("All Languages") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                            selectedLabelColor = CyanAccent
                        )
                    )
                    availableLanguages.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguage.equals(lang, ignoreCase = true),
                            onClick = {
                                selectedLanguage = if (selectedLanguage.equals(lang, ignoreCase = true)) null else lang
                            },
                            label = { Text(lang) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                                selectedLabelColor = CyanAccent
                            )
                        )
                    }
                }
            }
        }

        // Video Playlists Carousel (created by Admin while uploading videos)
        if (videoPlaylists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Video Playlists",
                        subtitle = if (selectedPlaylist != null) "Filtered: ${selectedPlaylist.name} (tap again to show all)" else "Curated playlists by the creator"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = responsive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(videoPlaylists, key = { it.id }) { playlist ->
                            val isSelected = playlist.id == selectedPlaylistId
                            val countInPlaylist = remember(videoSongs, playlist) {
                                videoSongs.count { it.playlistId == playlist.id || playlist.videoIds.contains(it.id) }
                            }
                            val coverThumb = remember(videoSongs, playlist) {
                                playlist.thumbnailUrl.ifBlank {
                                    videoSongs.firstOrNull {
                                        it.playlistId == playlist.id || playlist.videoIds.contains(it.id)
                                    }?.thumbnailUrl.orEmpty()
                                }
                            }
                            VideoPlaylistCard(
                                playlist = playlist,
                                thumbnailUrl = coverThumb,
                                videoCount = countInPlaylist,
                                isSelected = isSelected,
                                onClick = {
                                    selectedPlaylistId = if (isSelected) null else playlist.id
                                }
                            )
                        }
                    }
                }
            }
        }

        // Active Playlist Banner
        if (selectedPlaylist != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoseFavourite.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, RoseFavourite.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = responsive.horizontalPadding)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlaylistPlay, contentDescription = null, tint = RoseFavourite)
                            Column {
                                Text(
                                    text = selectedPlaylist.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (selectedPlaylist.description.isNotBlank()) {
                                    Text(
                                        text = selectedPlaylist.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { selectedPlaylistId = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear playlist filter")
                        }
                    }
                }
            }
        }

        // Video Songs List Header
        item {
            SectionHeader(
                title = if (selectedPlaylist != null) {
                    "${selectedPlaylist.name} (${filteredVideos.size})"
                } else {
                    "Watch on YouTube (${filteredVideos.size})"
                }
            )
        }

        if (filteredVideos.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = responsive.horizontalPadding)) {
                    EmptyStateCard(
                        title = if (videoSongs.isEmpty()) "No Video Songs Yet" else "No Matching Videos",
                        subtitle = if (videoSongs.isEmpty()) {
                            "Official YouTube music videos published by the creator will appear right here."
                        } else {
                            "Try clearing your search or language/playlist filter."
                        }
                    )
                }
            }
        } else {
            items(filteredVideos, key = { it.id }) { video ->
                Box(modifier = Modifier.padding(horizontal = responsive.horizontalPadding)) {
                    UserVideoSongCard(
                        video = video,
                        onClick = { openYouTubeVideo(context, video.youtubeUrl) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoPlaylistCard(
    playlist: VideoPlaylist,
    thumbnailUrl: String,
    videoCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) RoseFavourite.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) RoseFavourite else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .width(196.dp)
            .clickable(onClick = onClick)
            .testTag("video_playlist_card_${playlist.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                ResonanceArtwork(
                    imageUrl = thumbnailUrl,
                    contentDescription = playlist.name,
                    shape = RoundedCornerShape(0.dp),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Filled.PlaylistPlay, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(
                            text = "$videoCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = playlist.description.ifBlank { "$videoCount video song(s)" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun UserVideoSongCard(
    video: VideoSong,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("user_video_card_${video.id}")
    ) {
        Column {
            // 16:9 YouTube Thumbnail with Play Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                ResonanceArtwork(
                    imageUrl = video.thumbnailUrl,
                    contentDescription = video.title,
                    shape = RoundedCornerShape(0.dp),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f))
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = RoseFavourite.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Watch on YouTube",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                // YouTube Redirect Badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "Watch on YouTube",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = RoseFavourite,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                if (video.language.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = CyanAccent.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = video.language,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Video Metadata Row
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = listOfNotNull(
                            video.artistName.takeIf { it.isNotBlank() },
                            video.genre.takeIf { it.isNotBlank() },
                            video.playlistName?.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open in YouTube",
                        tint = RoseFavourite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
