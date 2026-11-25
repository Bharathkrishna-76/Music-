package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.Song
import com.example.domain.model.UserPlaylist
import com.example.domain.streak.StreakAchievementEngine
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.MediaArtworkCard
import com.example.ui.components.NeumorphicButton
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.NeumorphicIconButton
import com.example.ui.components.ResonanceArtwork
import com.example.ui.components.SongRowItem
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.RoseFavourite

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
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val horizontalPad = responsive.horizontalPadding
    val coverSize = when {
        responsive.isShortHeight || responsive.isSmallWidth -> 156.dp
        responsive.isExpandedWidth -> 220.dp
        else -> 210.dp
    }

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
                    .padding(horizontal = horizontalPad, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeumorphicIconButton(onClick = onBack, size = 42.dp) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = neu.textPrimary)
                }
                Text("Album", style = MaterialTheme.typography.titleLarge, color = neu.textPrimary)
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeumorphicCard(cornerRadius = 24.dp) {
                    ResonanceArtwork(
                        imageUrl = album.coverImageUrl,
                        contentDescription = album.title,
                        modifier = Modifier.size(coverSize),
                        shape = RoundedCornerShape(24.dp)
                    )
                }
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = neu.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${album.artistName} • ${album.releaseDate} • ${album.genre}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.accent,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(enabled = album.artistId.isNotBlank()) {
                        onArtistClick(album.artistId)
                    }
                )
                if (songs.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NeumorphicButton(
                            onClick = { onPlaySong(songs.first(), songs) },
                            isAccent = true,
                            cornerRadius = 24.dp
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play Album", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        NeumorphicButton(
                            onClick = {
                                val shuffled = songs.shuffled()
                                onPlaySong(shuffled.first(), shuffled)
                            },
                            isAccent = false,
                            cornerRadius = 24.dp
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null, tint = neu.accentCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle", maxLines = 1)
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
                    modifier = Modifier.padding(horizontal = horizontalPad)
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
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val horizontalPad = responsive.horizontalPadding
    val avatarSize = if (responsive.isShortHeight || responsive.isSmallWidth) 124.dp else 150.dp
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
                    .padding(horizontal = horizontalPad, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeumorphicIconButton(onClick = onBack, size = 42.dp) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = neu.textPrimary)
                }
                Text("Composer & Artist", style = MaterialTheme.typography.titleLarge, color = neu.textPrimary)
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeumorphicCard(cornerRadius = 75.dp) {
                    ResonanceArtwork(
                        imageUrl = artist.photoUrl,
                        contentDescription = artist.name,
                        shape = CircleShape,
                        modifier = Modifier.size(avatarSize)
                    )
                }
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = neu.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (artist.genre.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = neu.accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = artist.genre,
                            style = MaterialTheme.typography.labelLarge,
                            color = neu.accent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }
                if (artist.biography.isNotBlank()) {
                    Text(
                        text = artist.biography,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (albums.isNotEmpty()) {
            item {
                SectionHeader("Discography", "${albums.size} albums")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = horizontalPad),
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
                    modifier = Modifier.padding(horizontal = horizontalPad)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    onSongMoreClick: (Song) -> Unit,
    availableSongs: List<Song> = emptyList(),
    onAddSongs: ((List<String>) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val horizontalPad = responsive.horizontalPadding
    val coverSize = if (responsive.isShortHeight || responsive.isSmallWidth) 150.dp else 190.dp
    var showAddTracksSheet by remember { mutableStateOf(false) }

    val totalDurationMs = remember(songs) { songs.sumOf { it.durationMs } }
    val existingIds = remember(songs) { songs.map { it.id }.toSet() }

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
                    .padding(horizontal = horizontalPad, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    NeumorphicIconButton(onClick = onBack, size = 42.dp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = neu.textPrimary)
                    }
                    Text(
                        text = if (isEditablePersonalPlaylist) "Personal Playlist" else "Curated Playlist",
                        style = MaterialTheme.typography.titleLarge,
                        color = neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isEditablePersonalPlaylist && onAddSongs != null && availableSongs.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    NeumorphicButton(
                        onClick = { showAddTracksSheet = true },
                        isAccent = false,
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("playlist_add_tracks_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = neu.accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Tracks", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeumorphicCard(cornerRadius = 24.dp) {
                    ResonanceArtwork(
                        imageUrl = coverImageUrl.ifBlank { songs.firstOrNull()?.coverImageUrl.orEmpty() },
                        contentDescription = title,
                        modifier = Modifier.size(coverSize),
                        shape = RoundedCornerShape(24.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = neu.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val summary = buildString {
                    append("${songs.size} ${if (songs.size == 1) "track" else "tracks"}")
                    if (totalDurationMs > 0L) append(" • ${formatDurationMs(totalDurationMs)}")
                    if (subtitle.isNotBlank()) append("\n$subtitle")
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary,
                    textAlign = TextAlign.Center
                )

                if (songs.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NeumorphicButton(
                            onClick = { onPlaySong(songs.first(), songs) },
                            isAccent = true,
                            cornerRadius = 24.dp
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play All", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        NeumorphicButton(
                            onClick = {
                                val shuffled = songs.shuffled()
                                onPlaySong(shuffled.first(), shuffled)
                            },
                            isAccent = false,
                            cornerRadius = 24.dp
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null, tint = neu.accentCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle", maxLines = 1)
                        }
                    }
                }
            }
        }

        if (songs.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Playlist Is Empty",
                    subtitle = if (isEditablePersonalPlaylist) {
                        "Tap Add Tracks to quickly select multiple compositions at once."
                    } else {
                        "Use the options menu (⋮) on any song to add tracks here."
                    },
                    actionLabel = if (isEditablePersonalPlaylist && onAddSongs != null && availableSongs.isNotEmpty()) "Add Tracks" else null,
                    onAction = if (isEditablePersonalPlaylist && onAddSongs != null && availableSongs.isNotEmpty()) {
                        { showAddTracksSheet = true }
                    } else null
                )
            }
        } else {
            items(songs, key = { it.id }) { song ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad),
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
                        IconButton(
                            onClick = { onRemoveSong(song.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove from playlist", tint = RoseFavourite)
                        }
                    }
                }
            }
        }
    }

    if (showAddTracksSheet && onAddSongs != null) {
        val candidates = remember(availableSongs, existingIds) {
            availableSongs.filterNot { it.id in existingIds }
        }
        val selectedIds = remember { mutableStateListOf<String>() }
        var filterQuery by remember { mutableStateOf("") }
        val filteredCandidates = remember(candidates, filterQuery) {
            if (filterQuery.isBlank()) candidates else candidates.filter {
                it.title.contains(filterQuery, ignoreCase = true) ||
                    it.artistName.contains(filterQuery, ignoreCase = true)
            }
        }
        val maxListHeight = (responsive.heightDp.dp * 0.48f).coerceIn(180.dp, 360.dp)

        ModalBottomSheet(
            onDismissRequest = { showAddTracksSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = neu.surface,
            contentColor = neu.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = horizontalPad, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Add Tracks to $title",
                    style = MaterialTheme.typography.titleLarge,
                    color = neu.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Search catalog tracks...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (filteredCandidates.isEmpty()) {
                    Text(
                        text = if (candidates.isEmpty()) "All catalog tracks are already in this playlist." else "No matching tracks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxListHeight),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredCandidates, key = { it.id }) { song ->
                            val isChecked = song.id in selectedIds
                            NeumorphicCard(
                                onClick = {
                                    if (isChecked) selectedIds.remove(song.id) else selectedIds.add(song.id)
                                },
                                cornerRadius = 14.dp,
                                accentBorder = if (isChecked) neu.accent.copy(alpha = 0.65f) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            if (checked && song.id !in selectedIds) selectedIds.add(song.id)
                                            else if (!checked) selectedIds.remove(song.id)
                                        }
                                    )
                                    ResonanceArtwork(
                                        imageUrl = song.coverImageUrl,
                                        contentDescription = song.title,
                                        modifier = Modifier.size(44.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(song.title, style = MaterialTheme.typography.titleSmall, color = neu.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(song.artistName, style = MaterialTheme.typography.bodySmall, color = neu.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
                NeumorphicButton(
                    onClick = {
                        onAddSongs(selectedIds.toList())
                        showAddTracksSheet = false
                    },
                    enabled = selectedIds.isNotEmpty(),
                    isAccent = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text("Add ${selectedIds.size} Selected Track(s)", fontWeight = FontWeight.SemiBold)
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
    onViewLyrics: ((Song) -> Unit)? = null,
    isOfflineDownloadUnlocked: Boolean = true,
    streakProgressDays: Int = StreakAchievementEngine.OFFLINE_UNLOCK_STREAK_DAYS,
    onOpenStreakSheet: () -> Unit = {}
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    var showPlaylistPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = neu.surface,
        contentColor = neu.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = responsive.horizontalPadding)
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
                    Text(song.title, style = MaterialTheme.typography.titleMedium, color = neu.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artistName, style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = neu.borderHighlight, modifier = Modifier.padding(vertical = 6.dp))

            if (!showPlaylistPicker) {
                OptionActionRow(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    title = "Add to Personal Playlist",
                    tint = neu.textPrimary,
                    onClick = { showPlaylistPicker = true }
                )
                OptionActionRow(
                    icon = when {
                        isDownloaded -> Icons.Filled.DownloadDone
                        !isOfflineDownloadUnlocked -> Icons.Filled.Lock
                        else -> Icons.Filled.Download
                    },
                    title = when {
                        isDownloaded -> "Remove Offline Vault Copy"
                        !isOfflineDownloadUnlocked -> "Offline Playback (Unlock at 30-Day Streak: $streakProgressDays/30)"
                        else -> "Save Offline (Inside Resonance Only)"
                    },
                    tint = when {
                        isDownloaded -> EmeraldSuccess
                        !isOfflineDownloadUnlocked -> AmberWarning
                        else -> neu.textPrimary
                    },
                    onClick = {
                        when {
                            isDownloaded -> onDeleteDownloadClick(song.id)
                            !isOfflineDownloadUnlocked -> onOpenStreakSheet()
                            else -> onDownloadClick(song)
                        }
                        onDismiss()
                    }
                )
                if (song.artistId.isNotBlank()) {
                    OptionActionRow(
                        icon = Icons.Filled.Person,
                        title = "Go to Artist (${song.artistName})",
                        tint = neu.textPrimary,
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
                        tint = neu.textPrimary,
                        onClick = {
                            onDismiss()
                            onViewAlbum(song.albumId)
                        }
                    )
                }
                OptionActionRow(
                    icon = Icons.Filled.Lyrics,
                    title = "View Synchronized Lyrics",
                    tint = neu.textPrimary,
                    onClick = {
                        onDismiss()
                        onViewLyrics?.invoke(song)
                    }
                )
                OptionActionRow(
                    icon = Icons.Filled.Share,
                    title = "Share Composition",
                    tint = neu.textPrimary,
                    onClick = {
                        onDismiss()
                        onShare(song)
                    }
                )
            } else {
                Text("Choose Playlist", style = MaterialTheme.typography.titleMedium, color = neu.accent)
                if (personalPlaylists.isEmpty()) {
                    Text("No playlists yet. Create one right away:", style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary)
                    NeumorphicButton(
                        onClick = {
                            onCreatePlaylistAndAdd("My Favourites Mix", song.id)
                            onDismiss()
                        },
                        isAccent = true
                    ) {
                        Text("Create \"My Favourites Mix\" & Add", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    personalPlaylists.forEach { pl ->
                        NeumorphicCard(
                            onClick = {
                                onAddToPlaylist(pl, song.id)
                                onDismiss()
                            },
                            cornerRadius = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    pl.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = neu.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${pl.songIds.size} tracks", style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary)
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
    icon: ImageVector,
    title: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tint, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
