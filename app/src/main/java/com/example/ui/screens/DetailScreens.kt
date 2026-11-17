package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.Song
import com.example.domain.model.UserPlaylist
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MediaArtworkCard
import com.example.ui.components.ResonanceArtwork
import com.example.ui.components.SongRowItem
import com.example.ui.theme.CharcoalDeep
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary

@Composable
fun AlbumDetailScreen(
    album: Album,
    songs: List<Song>,
    currentSongId: String?,
    isPlaying: Boolean,
    favouriteIds: Set<String>,
    downloadedIds: Set<String>,
    onBack: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onArtistClick: (String) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onSongMoreClick: (Song) -> Unit
) {
    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("album_detail_screen"),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("Album", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResonanceArtwork(
                    imageUrl = album.coverImageUrl,
                    contentDescription = album.title,
                    modifier = Modifier.size(210.dp),
                    shape = RoundedCornerShape(22.dp)
                )
                Text(album.title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(
                    text = "${album.artistName} • ${album.releaseDate} • ${album.genre}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VioletPrimary,
                    modifier = Modifier.clickable(enabled = album.artistId.isNotBlank()) {
                        onArtistClick(album.artistId)
                    }
                )
                if (songs.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { onPlaySong(songs.first(), songs) },
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = ObsidianBlack),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play Album")
                        }
                        OutlinedButton(
                            onClick = {
                                val shuffled = songs.shuffled()
                                onPlaySong(shuffled.first(), shuffled)
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null, tint = CyanAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle", color = TextPrimary)
                        }
                    }
                }
            }
        }

        if (songs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Published Tracks",
                    subtitle = "Tracks assigned to this album will appear once published."
                )
            }
        } else {
            items(songs, key = { it.id }) { song ->
                SongRowItem(
                    song = song,
                    isCurrentSong = currentSongId == song.id,
                    isPlaying = isPlaying,
                    isFavourite = favouriteIds.contains(song.id),
                    isDownloaded = downloadedIds.contains(song.id),
                    onPlayClick = { onPlaySong(song, songs) },
                    onFavouriteClick = { onToggleFavourite(song.id) },
                    onMoreClick = { onSongMoreClick(song) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
fun ArtistProfileScreen(
    artist: Artist,
    albums: List<Album>,
    songs: List<Song>,
    currentSongId: String?,
    isPlaying: Boolean,
    favouriteIds: Set<String>,
    downloadedIds: Set<String>,
    onBack: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onSongMoreClick: (Song) -> Unit
) {
    BackHandler(onBack = onBack)
    val popularSongs = remember(songs) { songs.sortedByDescending { it.playCount } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("artist_profile_screen"),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("Composer & Artist", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResonanceArtwork(
                    imageUrl = artist.photoUrl,
                    contentDescription = artist.name,
                    shape = CircleShape,
                    modifier = Modifier.size(150.dp)
                )
                Text(artist.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                if (artist.genre.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = VioletPrimary.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = artist.genre,
                            style = MaterialTheme.typography.labelLarge,
                            color = VioletPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }
                if (artist.biography.isNotBlank()) {
                    Text(
                        text = artist.biography,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        if (albums.isNotEmpty()) {
            item {
                SectionHeader("Discography", "${albums.size} albums")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(albums, key = { it.id }) { album ->
                        MediaArtworkCard(
                            title = album.title,
                            subtitle = album.releaseDate,
                            imageUrl = album.coverImageUrl,
                            onClick = { onAlbumClick(album) }
                        )
                    }
                }
            }
        }

        item {
            SectionHeader("Popular Compositions", "${popularSongs.size} published works")
        }

        if (popularSongs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Tracks Available",
                    subtitle = "No published songs are linked to this artist yet."
                )
            }
        } else {
            items(popularSongs, key = { it.id }) { song ->
                SongRowItem(
                    song = song,
                    isCurrentSong = currentSongId == song.id,
                    isPlaying = isPlaying,
                    isFavourite = favouriteIds.contains(song.id),
                    isDownloaded = downloadedIds.contains(song.id),
                    onPlayClick = { onPlaySong(song, popularSongs) },
                    onFavouriteClick = { onToggleFavourite(song.id) },
                    onMoreClick = { onSongMoreClick(song) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    title: String,
    subtitle: String,
    coverImageUrl: String,
    songs: List<Song>,
    isEditablePersonalPlaylist: Boolean,
    currentSongId: String?,
    isPlaying: Boolean,
    favouriteIds: Set<String>,
    downloadedIds: Set<String>,
    onBack: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onRemoveSong: ((String) -> Unit)? = null,
    onToggleFavourite: (String) -> Unit,
    onSongMoreClick: (Song) -> Unit
) {
    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("playlist_detail_screen"),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text(
                    text = if (isEditablePersonalPlaylist) "Personal Playlist" else "Curated Playlist",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResonanceArtwork(
                    imageUrl = coverImageUrl,
                    contentDescription = title,
                    modifier = Modifier.size(190.dp),
                    shape = RoundedCornerShape(22.dp)
                )
                Text(title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                if (songs.isNotEmpty()) {
                    Button(
                        onClick = { onPlaySong(songs.first(), songs) },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = ObsidianBlack),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play All (${songs.size})")
                    }
                }
            }
        }

        if (songs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Playlist Is Empty",
                    subtitle = "Use the options menu (⋮) on any song to add tracks here."
                )
            }
        } else {
            items(songs, key = { it.id }) { song ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SongRowItem(
                        song = song,
                        isCurrentSong = currentSongId == song.id,
                        isPlaying = isPlaying,
                        isFavourite = favouriteIds.contains(song.id),
                        isDownloaded = downloadedIds.contains(song.id),
                        onPlayClick = { onPlaySong(song, songs) },
                        onFavouriteClick = { onToggleFavourite(song.id) },
                        onMoreClick = { onSongMoreClick(song) },
                        modifier = Modifier.weight(1f)
                    )
                    if (isEditablePersonalPlaylist && onRemoveSong != null) {
                        IconButton(onClick = { onRemoveSong(song.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove from playlist", tint = RoseFavourite)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsBottomSheet(
    song: Song,
    isDownloaded: Boolean,
    personalPlaylists: List<UserPlaylist>,
    onDismiss: () -> Unit,
    onAddToPlaylist: (UserPlaylist, String) -> Unit,
    onCreatePlaylistAndAdd: (String, String) -> Unit,
    onDownloadClick: (Song) -> Unit,
    onDeleteDownloadClick: (String) -> Unit,
    onViewArtist: (String) -> Unit,
    onViewAlbum: (String) -> Unit,
    onShare: (Song) -> Unit,
    onViewLyrics: ((Song) -> Unit)? = null
) {
    var showPlaylistPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CharcoalDeep,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ResonanceArtwork(
                    imageUrl = song.coverImageUrl,
                    contentDescription = song.title,
                    modifier = Modifier.size(54.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artistName, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 6.dp))

            if (!showPlaylistPicker) {
                OptionActionRow(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    title = "Add to Personal Playlist",
                    onClick = { showPlaylistPicker = true }
                )
                OptionActionRow(
                    icon = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                    title = if (isDownloaded) "Remove Offline Download" else "Download for Offline Listening",
                    tint = if (isDownloaded) EmeraldSuccess else TextPrimary,
                    onClick = {
                        if (isDownloaded) onDeleteDownloadClick(song.id) else onDownloadClick(song)
                        onDismiss()
                    }
                )
                if (song.artistId.isNotBlank()) {
                    OptionActionRow(
                        icon = Icons.Filled.Person,
                        title = "Go to Artist (${song.artistName})",
                        onClick = {
                            onDismiss()
                            onViewArtist(song.artistId)
                        }
                    )
                }
                if (!song.albumId.isNullOrBlank()) {
                    OptionActionRow(
                        icon = Icons.Filled.Album,
                        title = "Go to Album (${song.albumTitle ?: "Album"})",
                        onClick = {
                            onDismiss()
                            onViewAlbum(song.albumId)
                        }
                    )
                }
                OptionActionRow(
                    icon = Icons.Filled.Lyrics,
                    title = "View Synchronized Lyrics",
                    onClick = {
                        onDismiss()
                        onViewLyrics?.invoke(song)
                    }
                )
                OptionActionRow(
                    icon = Icons.Filled.Share,
                    title = "Share Composition",
                    onClick = {
                        onDismiss()
                        onShare(song)
                    }
                )
            } else {
                Text("Choose Playlist", style = MaterialTheme.typography.titleMedium, color = VioletPrimary)
                if (personalPlaylists.isEmpty()) {
                    Text("No playlists yet. Create one right away:", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Button(
                        onClick = {
                            onCreatePlaylistAndAdd("My Favourites Mix", song.id)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = ObsidianBlack)
                    ) {
                        Text("Create \"My Favourites Mix\" & Add")
                    }
                } else {
                    personalPlaylists.forEach { pl ->
                        Surface(
                            onClick = {
                                onAddToPlaylist(pl, song.id)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pl.name, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text("${pl.songIds.size} tracks", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
                TextButton(onClick = { showPlaylistPicker = false }) {
                    Text("Back to Options")
                }
            }
        }
    }
}

@Composable
private fun OptionActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: androidx.compose.ui.graphics.Color = TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}
