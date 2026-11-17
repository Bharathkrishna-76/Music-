package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadStatus
import com.example.data.local.DownloadedSongEntity
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.PlayHistoryEntry
import com.example.domain.model.Song
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ResonanceArtwork
import com.example.ui.components.SongRowItem
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.CatalogDashboardData
import java.util.Locale

enum class LibrarySection(val label: String) {
    ALL_SONGS("All Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
    FAVOURITES("Favourites"),
    RECENT("Recently Played"),
    DOWNLOADS("Downloads")
}

@Composable
fun LibraryScreen(
    dashboardState: UiState<CatalogDashboardData>,
    cachedOfflineSongs: List<Song>,
    favouriteIds: Set<String>,
    playHistory: List<PlayHistoryEntry>,
    downloads: List<DownloadedSongEntity>,
    currentSongId: String?,
    isPlaying: Boolean,
    isOnline: Boolean,
    onPlaySong: (Song, List<Song>, Long) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onClearHistory: () -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (Song) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onClearAllDownloads: () -> Unit
) {
    var activeSection by rememberSaveable { mutableStateOf(LibrarySection.ALL_SONGS) }
    var selectedGenre by rememberSaveable { mutableStateOf<String?>(null) }

    val data = (dashboardState as? UiState.Success)?.data
    val allSongs = if (isOnline && data != null) data.songs else cachedOfflineSongs
    val albums = data?.albums.orEmpty()
    val artists = data?.artists.orEmpty()
    val genres = data?.genres ?: allSongs.map { it.genre }.filter { it.isNotBlank() }.distinct().sorted()
    val downloadedIds = downloads.filter { it.status == DownloadStatus.COMPLETED.raw }.map { it.songId }.toSet()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("library_screen"),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(
                    text = "Your Library",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Text(
                    text = "${allSongs.size} compositions • ${downloadedIds.size} offline",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibrarySection.entries) { section ->
                    FilterChip(
                        selected = activeSection == section,
                        onClick = { activeSection = section },
                        label = { Text(section.label) },
                        leadingIcon = {
                            val icon = when (section) {
                                LibrarySection.ALL_SONGS -> Icons.Filled.MusicNote
                                LibrarySection.ALBUMS -> Icons.Filled.Album
                                LibrarySection.ARTISTS -> Icons.Filled.Person
                                LibrarySection.GENRES -> Icons.Filled.MusicNote
                                LibrarySection.FAVOURITES -> Icons.Filled.Favorite
                                LibrarySection.RECENT -> Icons.Filled.History
                                LibrarySection.DOWNLOADS -> Icons.Filled.Download
                            }
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletPrimary.copy(alpha = 0.25f),
                            selectedLabelColor = VioletPrimary
                        ),
                        modifier = Modifier.testTag("library_tab_${section.name.lowercase()}")
                    )
                }
            }
        }

        when (activeSection) {
            LibrarySection.ALL_SONGS -> {
                if (allSongs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Library Is Empty",
                            subtitle = "Published original tracks will appear here."
                        )
                    }
                } else {
                    items(allSongs, key = { it.id }) { song ->
                        SongRowItem(
                            song = song,
                            isCurrentSong = currentSongId == song.id,
                            isPlaying = isPlaying,
                            isFavourite = favouriteIds.contains(song.id),
                            isDownloaded = downloadedIds.contains(song.id),
                            onPlayClick = { onPlaySong(song, allSongs, 0L) },
                            onFavouriteClick = { onToggleFavourite(song.id) },
                            onMoreClick = { onSongMoreClick(song) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }

            LibrarySection.ALBUMS -> {
                if (albums.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Albums Yet",
                            subtitle = "Original albums and EPs will appear here."
                        )
                    }
                } else {
                    items(albums, key = { it.id }) { album ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clickable { onAlbumClick(album) }
                                .testTag("library_album_${album.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ResonanceArtwork(
                                    imageUrl = album.coverImageUrl,
                                    contentDescription = album.title,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(album.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${album.artistName} • ${album.releaseDate}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text(album.genre, style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                                }
                            }
                        }
                    }
                }
            }

            LibrarySection.ARTISTS -> {
                if (artists.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Artists Found",
                            subtitle = "Composer profiles will appear once published."
                        )
                    }
                } else {
                    items(artists, key = { it.id }) { artist ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clickable { onArtistClick(artist) }
                                .testTag("library_artist_${artist.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ResonanceArtwork(
                                    imageUrl = artist.photoUrl,
                                    contentDescription = artist.name,
                                    modifier = Modifier.size(60.dp),
                                    shape = RoundedCornerShape(50)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(artist.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(artist.genre, style = MaterialTheme.typography.bodyMedium, color = VioletPrimary)
                                    if (artist.biography.isNotBlank()) {
                                        Text(
                                            text = artist.biography,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LibrarySection.GENRES -> {
                if (genres.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Genres Cataloged",
                            subtitle = "Genres appear automatically from published compositions."
                        )
                    }
                } else {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(genres) { genre ->
                                val active = selectedGenre == genre
                                FilterChip(
                                    selected = active,
                                    onClick = { selectedGenre = if (active) null else genre },
                                    label = { Text(genre) }
                                )
                            }
                        }
                    }
                    val activeGenre = selectedGenre ?: genres.first()
                    val genreSongs = allSongs.filter { it.genre.equals(activeGenre, ignoreCase = true) }
                    items(genreSongs, key = { it.id }) { song ->
                        SongRowItem(
                            song = song,
                            isCurrentSong = currentSongId == song.id,
                            isPlaying = isPlaying,
                            isFavourite = favouriteIds.contains(song.id),
                            isDownloaded = downloadedIds.contains(song.id),
                            onPlayClick = { onPlaySong(song, genreSongs, 0L) },
                            onFavouriteClick = { onToggleFavourite(song.id) },
                            onMoreClick = { onSongMoreClick(song) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }

            LibrarySection.FAVOURITES -> {
                val favSongs = allSongs.filter { favouriteIds.contains(it.id) }
                if (favSongs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Favourites Yet",
                            subtitle = "Tap the heart icon on any composition to save it here."
                        )
                    }
                } else {
                    items(favSongs, key = { it.id }) { song ->
                        SongRowItem(
                            song = song,
                            isCurrentSong = currentSongId == song.id,
                            isPlaying = isPlaying,
                            isFavourite = true,
                            isDownloaded = downloadedIds.contains(song.id),
                            onPlayClick = { onPlaySong(song, favSongs, 0L) },
                            onFavouriteClick = { onToggleFavourite(song.id) },
                            onMoreClick = { onSongMoreClick(song) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }

            LibrarySection.RECENT -> {
                if (playHistory.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Listening History",
                            subtitle = "Songs you listen to will appear here with resume positions."
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${playHistory.size} played tracks", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            TextButton(
                                onClick = onClearHistory,
                                modifier = Modifier.testTag("clear_history_button")
                            ) {
                                Text("Clear History", color = RoseFavourite)
                            }
                        }
                    }
                    items(playHistory, key = { it.id.ifBlank { it.songId } }) { entry ->
                        val song = allSongs.firstOrNull { it.id == entry.songId }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clickable(enabled = song != null) {
                                    song?.let { onPlaySong(it, allSongs, entry.lastPositionMs) }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ResonanceArtwork(
                                    imageUrl = entry.coverImageUrl,
                                    contentDescription = entry.songTitle,
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.songTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        text = "${entry.artistName} • Resumed at ${formatDurationMs(entry.lastPositionMs)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Resume", tint = VioletPrimary)
                            }
                        }
                    }
                }
            }

            LibrarySection.DOWNLOADS -> {
                val totalBytes = downloads.sumOf { it.bytesDownloaded }
                val totalMb = String.format(Locale.US, "%.2f MB", totalBytes / (1024.0 * 1024.0))
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Offline Storage", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${downloads.size} items • $totalMb used", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        if (downloads.isNotEmpty()) {
                            TextButton(
                                onClick = onClearAllDownloads,
                                modifier = Modifier.testTag("clear_downloads_button")
                            ) {
                                Text("Clear Storage", color = RoseFavourite)
                            }
                        }
                    }
                }

                if (downloads.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Offline Downloads",
                            subtitle = "Download published songs from track options or the player for offline playback."
                        )
                    }
                } else {
                    items(downloads, key = { it.songId }) { dl ->
                        val status = DownloadStatus.fromRaw(dl.status)
                        val progress = if (dl.totalBytes > 0L) {
                            (dl.bytesDownloaded.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else if (status == DownloadStatus.COMPLETED) 1f else 0f
                        val matchedSong = allSongs.firstOrNull { it.id == dl.songId } ?: Song(
                            id = dl.songId,
                            title = dl.title,
                            artistName = dl.artistName,
                            albumTitle = dl.albumTitle,
                            genre = dl.genre,
                            coverImageUrl = dl.coverImageUrl,
                            durationMs = dl.durationMs,
                            lyrics = dl.lyrics,
                            isPublished = true
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clickable(enabled = status == DownloadStatus.COMPLETED) {
                                    onPlaySong(matchedSong, listOf(matchedSong), 0L)
                                }
                                .testTag("download_row_${dl.songId}"),
                            shape = RoundedCornerShape(16.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ResonanceArtwork(
                                        imageUrl = dl.coverImageUrl,
                                        contentDescription = dl.title,
                                        modifier = Modifier.size(50.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dl.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(
                                            text = "${dl.artistName} • ${status.raw} (${dl.audioQuality})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (status == DownloadStatus.COMPLETED) EmeraldSuccess else TextSecondary
                                        )
                                    }
                                    if (status == DownloadStatus.DOWNLOADING) {
                                        IconButton(
                                            onClick = { onPauseDownload(dl.songId) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.Pause, contentDescription = "Pause download", tint = VioletPrimary)
                                        }
                                    } else if (status == DownloadStatus.PAUSED || status == DownloadStatus.FAILED) {
                                        IconButton(
                                            onClick = { onResumeDownload(matchedSong) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Resume download", tint = VioletPrimary)
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteDownload(dl.songId) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete download", tint = RoseFavourite)
                                    }
                                }
                                if (status != DownloadStatus.COMPLETED) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = VioletPrimary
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
