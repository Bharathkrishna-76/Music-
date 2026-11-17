package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.PlaybackMode
import com.example.domain.model.Song
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ResonanceArtwork
import com.example.ui.components.ShimmerCatalogPlaceholder
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoseFavourite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.AdminData
import com.example.ui.viewmodel.AdminViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    adminState: UiState<AdminData>,
    appSettings: AppSettings,
    isSaving: Boolean,
    statusMessage: String?,
    adminViewModel: AdminViewModel,
    onPreviewSong: (Song) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Songs", "Albums", "Artists", "Playlists")

    var backendUrlInput by remember(appSettings.backendBaseUrl) { mutableStateOf(appSettings.backendBaseUrl) }
    var publicTestingEnabled by remember(appSettings.publicDriveTestingEnabled) {
        mutableStateOf(appSettings.publicDriveTestingEnabled)
    }

    var showSongEditor by remember { mutableStateOf(false) }
    var editingSong by remember { mutableStateOf<Song?>(null) }
    var showAlbumDialog by remember { mutableStateOf(false) }
    var showArtistDialog by remember { mutableStateOf(false) }
    var showFeaturedPlaylistDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_dashboard_screen"),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Column {
                        Text("Admin Studio", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Google Drive Audio & Catalog Manager", style = MaterialTheme.typography.bodyMedium, color = VioletPrimary)
                    }
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CyanAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(statusMessage, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        TextButton(onClick = { adminViewModel.clearStatusMessage() }) {
                            Text("OK", color = CyanAccent)
                        }
                    }
                }
            }
        }

        // Streaming Mode & Backend URL configuration
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Cloud, contentDescription = null, tint = CyanAccent)
                        Text("Streaming Mode & Backend Endpoint", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Production Backend Mode streams private Google Drive MP3s with Firebase ID token verification. Public Drive-Link Testing Mode streams publicly shared Drive files for prototype verification without deploying a backend.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = backendUrlInput,
                        onValueChange = { backendUrlInput = it },
                        label = { Text("Production Streaming Backend URL (HTTPS)") },
                        placeholder = { Text("https://resonance-stream-xyz.a.run.app") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_backend_url_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Public Drive-Link Testing Mode", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text("Only for prototype testing with public Drive files", style = MaterialTheme.typography.bodyMedium, color = AmberWarning)
                        }
                        Switch(
                            checked = publicTestingEnabled,
                            onCheckedChange = { publicTestingEnabled = it },
                            modifier = Modifier.testTag("admin_public_test_switch")
                        )
                    }
                    Button(
                        onClick = { adminViewModel.updateStreamingSettings(backendUrlInput, publicTestingEnabled) },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = ObsidianBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Streaming Configuration")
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

                // KPI Grid
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Catalog Overview", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            maxItemsInEachRow = 3
                        ) {
                            StatCard("Songs", "${stats.totalSongs}", Modifier.weight(1f))
                            StatCard("Published", "${stats.publishedSongs}", Modifier.weight(1f))
                            StatCard("Total Plays", "${stats.totalPlays}", Modifier.weight(1f))
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            maxItemsInEachRow = 3
                        ) {
                            StatCard("Albums", "${stats.totalAlbums}", Modifier.weight(1f))
                            StatCard("Artists", "${stats.totalArtists}", Modifier.weight(1f))
                            StatCard("Users", "${stats.registeredUsers}", Modifier.weight(1f))
                        }
                    }
                }

                // Most Played Songs
                if (stats.mostPlayedSongs.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Top Played Compositions", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                stats.mostPlayedSongs.forEachIndexed { idx, song ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${idx + 1}. ${song.title}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text("${song.playCount} plays", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                                    }
                                }
                            }
                        }
                    }
                }

                // Management Tabs + Action Button
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            FilterChip(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletPrimary.copy(alpha = 0.25f),
                                    selectedLabelColor = VioletPrimary
                                )
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            when (selectedTab) {
                                0 -> {
                                    editingSong = null
                                    showSongEditor = true
                                }
                                1 -> showAlbumDialog = true
                                2 -> showArtistDialog = true
                                3 -> showFeaturedPlaylistDialog = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = ObsidianBlack),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(50.dp)
                            .testTag("admin_add_entity_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (selectedTab) {
                                0 -> "Add New Song (Google Drive)"
                                1 -> "Create New Album"
                                2 -> "Add Composer / Artist"
                                else -> "Create Featured Playlist"
                            }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (data.songs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Songs Uploaded",
                                    subtitle = "Tap Add New Song to link a Google Drive MP3, upload cover art, and publish or save a draft."
                                )
                            }
                        } else {
                            items(data.songs, key = { it.id }) { song ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = CharcoalSurface,
                                    border = BorderStroke(1.dp, GlassBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ResonanceArtwork(
                                            imageUrl = song.coverImageUrl,
                                            contentDescription = song.title,
                                            modifier = Modifier.size(52.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(song.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = "${song.artistName} • ${if (song.isPublished) "PUBLISHED" else "DRAFT"}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (song.isPublished) EmeraldSuccess else AmberWarning
                                            )
                                        }
                                        IconButton(onClick = { onPreviewSong(song) }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Preview", tint = CyanAccent)
                                        }
                                        Switch(
                                            checked = song.isPublished,
                                            onCheckedChange = { adminViewModel.toggleSongPublished(song) }
                                        )
                                        IconButton(onClick = {
                                            editingSong = song
                                            showSongEditor = true
                                        }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit song", tint = VioletPrimary)
                                        }
                                        IconButton(onClick = { adminViewModel.deleteSong(song.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete song", tint = RoseFavourite)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        items(data.albums, key = { it.id }) { album ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ResonanceArtwork(imageUrl = album.coverImageUrl, contentDescription = album.title, modifier = Modifier.size(52.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(album.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text("${album.artistName} • ${album.releaseDate}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                    IconButton(onClick = { adminViewModel.deleteAlbum(album.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete album", tint = RoseFavourite)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        items(data.artists, key = { it.id }) { artist ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ResonanceArtwork(imageUrl = artist.photoUrl, contentDescription = artist.name, modifier = Modifier.size(52.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(artist.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(artist.genre, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                    IconButton(onClick = { adminViewModel.deleteArtist(artist.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete artist", tint = RoseFavourite)
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        items(data.featuredPlaylists, key = { it.id }) { fp ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ResonanceArtwork(imageUrl = fp.coverImageUrl, contentDescription = fp.name, modifier = Modifier.size(52.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(fp.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text("${fp.songIds.size} tracks", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                    IconButton(onClick = { adminViewModel.deleteFeaturedPlaylist(fp.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete playlist", tint = RoseFavourite)
                                    }
                                }
                            }
                        }
                    }
                }

                if (showSongEditor) {
                    item {
                        SongEditorDialog(
                            existingSong = editingSong,
                            artists = data.artists,
                            albums = data.albums,
                            isSaving = isSaving,
                            adminViewModel = adminViewModel,
                            onPreviewSong = onPreviewSong,
                            onDismiss = { showSongEditor = false },
                            onPickCover = { uri ->
                                adminViewModel.copyPickedCoverImageToAppStorage(context, uri)
                            }
                        )
                    }
                }

                if (showArtistDialog) {
                    item {
                        ArtistEditorDialog(
                            onDismiss = { showArtistDialog = false },
                            onPickPhoto = { uri -> adminViewModel.copyPickedCoverImageToAppStorage(context, uri) },
                            onSave = { name, bio, photo, genre ->
                                adminViewModel.saveArtist(name, bio, photo, genre)
                                showArtistDialog = false
                            }
                        )
                    }
                }

                if (showAlbumDialog) {
                    item {
                        AlbumEditorDialog(
                            artists = data.artists,
                            onDismiss = { showAlbumDialog = false },
                            onPickCover = { uri -> adminViewModel.copyPickedCoverImageToAppStorage(context, uri) },
                            onSave = { title, artist, cover, date, genre ->
                                adminViewModel.saveAlbum(context, title, artist, cover, date, genre)
                                showAlbumDialog = false
                            }
                        )
                    }
                }

                if (showFeaturedPlaylistDialog) {
                    item {
                        FeaturedPlaylistEditorDialog(
                            songs = data.songs,
                            onDismiss = { showFeaturedPlaylistDialog = false },
                            onPickCover = { uri -> adminViewModel.copyPickedCoverImageToAppStorage(context, uri) },
                            onSave = { name, desc, cover, songIds ->
                                adminViewModel.saveFeaturedPlaylist(context, name, desc, cover, songIds)
                                showFeaturedPlaylistDialog = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = VioletPrimary)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongEditorDialog(
    existingSong: Song?,
    artists: List<Artist>,
    albums: List<Album>,
    isSaving: Boolean,
    adminViewModel: AdminViewModel,
    onPreviewSong: (Song) -> Unit,
    onDismiss: () -> Unit,
    onPickCover: (android.net.Uri) -> String?
) {
    val context = LocalContext.current
    var title by remember(existingSong) { mutableStateOf(existingSong?.title.orEmpty()) }
    var selectedArtist by remember(existingSong, artists) {
        mutableStateOf(
            artists.firstOrNull { it.id == existingSong?.artistId } ?: artists.firstOrNull()
        )
    }
    var artistDropdownExpanded by remember { mutableStateOf(false) }

    var selectedAlbum by remember(existingSong, albums) {
        mutableStateOf(albums.firstOrNull { it.id == existingSong?.albumId })
    }
    var albumDropdownExpanded by remember { mutableStateOf(false) }

    var genre by remember(existingSong) { mutableStateOf(existingSong?.genre.orEmpty()) }
    var driveInput by remember(existingSong) { mutableStateOf(existingSong?.publicTestFileId.orEmpty()) }
    var lowDriveInput by remember { mutableStateOf("") }
    var mediumDriveInput by remember { mutableStateOf("") }
    var coverImageUrl by remember(existingSong) { mutableStateOf(existingSong?.coverImageUrl.orEmpty()) }
    var durationSecondsText by remember(existingSong) {
        mutableStateOf(((existingSong?.durationMs ?: 180_000L) / 1000L).toString())
    }
    var lyrics by remember(existingSong) { mutableStateOf(existingSong?.lyrics.orEmpty()) }
    var isFeatured by remember(existingSong) { mutableStateOf(existingSong?.isFeatured ?: false) }
    var downloadAllowed by remember(existingSong) { mutableStateOf(existingSong?.downloadAllowed ?: true) }
    var playbackMode by remember(existingSong) {
        mutableStateOf(PlaybackMode.fromRaw(existingSong?.playbackMode))
    }

    LaunchedEffect(existingSong?.id) {
        if (existingSong != null && existingSong.id.isNotBlank()) {
            val loadedId = adminViewModel.loadExistingDriveId(existingSong.id)
            if (loadedId.isNotBlank()) {
                driveInput = loadedId
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickCover(uri)?.let { coverImageUrl = it }
        }
    }

    val parsedResult = remember(driveInput) { DriveLinkParser.extractAndValidate(driveInput) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingSong == null) "Add Google Drive Track" else "Edit Track") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Song Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_song_title_input")
                )

                if (artists.isEmpty()) {
                    Text(
                        text = "Please create an Artist first in the Artists tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberWarning
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = artistDropdownExpanded,
                        onExpandedChange = { artistDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedArtist?.name ?: "Select Artist",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Artist *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = artistDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = artistDropdownExpanded,
                            onDismissRequest = { artistDropdownExpanded = false }
                        ) {
                            artists.forEach { artist ->
                                DropdownMenuItem(
                                    text = { Text(artist.name) },
                                    onClick = {
                                        selectedArtist = artist
                                        if (genre.isBlank()) genre = artist.genre
                                        artistDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = albumDropdownExpanded,
                    onExpandedChange = { albumDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedAlbum?.title ?: "Single / No Album",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Album (Optional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = albumDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = albumDropdownExpanded,
                        onDismissRequest = { albumDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Single / No Album") },
                            onClick = {
                                selectedAlbum = null
                                albumDropdownExpanded = false
                            }
                        )
                        albums.forEach { album ->
                            DropdownMenuItem(
                                text = { Text(album.title) },
                                onClick = {
                                    selectedAlbum = album
                                    albumDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = driveInput,
                    onValueChange = { driveInput = it },
                    label = { Text("Google Drive Share Link or File ID *") },
                    placeholder = { Text("https://drive.google.com/file/d/FILE_ID/view") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_song_drive_input")
                )

                // Live validation badge
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (parsedResult) {
                        is DriveLinkParser.ParseResult.Valid -> {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                            Text("Valid Drive ID: ${parsedResult.fileId}", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                        }
                        is DriveLinkParser.ParseResult.Invalid -> {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                            Text(parsedResult.reason, style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                        }
                    }
                }

                OutlinedTextField(
                    value = mediumDriveInput,
                    onValueChange = { mediumDriveInput = it },
                    label = { Text("Medium Quality Drive Link/ID (Optional 192 kbps)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lowDriveInput,
                    onValueChange = { lowDriveInput = it },
                    label = { Text("Data Saver Drive Link/ID (Optional 96 kbps)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Cover image picker + preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ResonanceArtwork(
                        imageUrl = coverImageUrl,
                        contentDescription = "Cover preview",
                        modifier = Modifier.size(56.dp)
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (coverImageUrl.isBlank()) "Pick Cover" else "Replace Cover")
                    }
                }

                OutlinedTextField(
                    value = coverImageUrl,
                    onValueChange = { coverImageUrl = it },
                    label = { Text("Cover Image URL (HTTPS or picked image)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = genre,
                        onValueChange = { genre = it },
                        label = { Text("Genre") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationSecondsText,
                        onValueChange = { durationSecondsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Seconds") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }

                OutlinedTextField(
                    value = lyrics,
                    onValueChange = { lyrics = it },
                    label = { Text("Lyrics or Timestamped LRC ([00:12.00] Line)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            lyrics = """
                                [00:00.00] ♪ Instrumental Intro ♪
                                [00:08.00] Echoes in the obsidian quiet
                                [00:15.50] Floating on a frequency
                                [00:23.00] In this melody we're infinite
                                [00:30.50] Pure original symphony
                                [00:38.00] ♪ Outro ♪
                            """.trimIndent()
                        }
                    ) {
                        Icon(Icons.Filled.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Insert Sample LRC Template", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Featured on Home Banner", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isFeatured, onCheckedChange = { isFeatured = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Allow Offline Downloads", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = downloadAllowed, onCheckedChange = { downloadAllowed = it })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlaybackMode.entries.forEach { mode ->
                        FilterChip(
                            selected = playbackMode == mode,
                            onClick = { playbackMode = mode },
                            label = { Text(if (mode == PlaybackMode.BACKEND) "Backend" else "Public Test") }
                        )
                    }
                }

                if (parsedResult is DriveLinkParser.ParseResult.Valid && selectedArtist != null) {
                    OutlinedButton(
                        onClick = {
                            onPreviewSong(
                                Song(
                                    id = existingSong?.id ?: "preview_${System.currentTimeMillis()}",
                                    title = title.ifBlank { "Preview Track" },
                                    artistId = selectedArtist!!.id,
                                    artistName = selectedArtist!!.name,
                                    coverImageUrl = coverImageUrl,
                                    durationMs = (durationSecondsText.toLongOrNull() ?: 180L) * 1000L,
                                    lyrics = lyrics,
                                    isPublished = true,
                                    playbackMode = playbackMode.raw,
                                    publicTestFileId = if (playbackMode == PlaybackMode.PUBLIC_TEST) parsedResult.fileId else null
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preview Audio")
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !isSaving && selectedArtist != null,
                    onClick = {
                        selectedArtist?.let { artist ->
                            adminViewModel.saveSong(
                                context = context,
                                existingSong = existingSong,
                                title = title,
                                artist = artist,
                                album = selectedAlbum,
                                genre = genre,
                                driveInput = driveInput,
                                lowDriveInput = lowDriveInput,
                                mediumDriveInput = mediumDriveInput,
                                coverImageUrl = coverImageUrl,
                                durationSeconds = durationSecondsText.toLongOrNull() ?: 180L,
                                lyrics = lyrics,
                                isPublished = false,
                                isFeatured = isFeatured,
                                downloadAllowed = downloadAllowed,
                                playbackMode = playbackMode,
                                onSaved = onDismiss
                            )
                        }
                    }
                ) {
                    Text("Draft")
                }
                Button(
                    enabled = !isSaving && selectedArtist != null,
                    onClick = {
                        selectedArtist?.let { artist ->
                            adminViewModel.saveSong(
                                context = context,
                                existingSong = existingSong,
                                title = title,
                                artist = artist,
                                album = selectedAlbum,
                                genre = genre,
                                driveInput = driveInput,
                                lowDriveInput = lowDriveInput,
                                mediumDriveInput = mediumDriveInput,
                                coverImageUrl = coverImageUrl,
                                durationSeconds = durationSecondsText.toLongOrNull() ?: 180L,
                                lyrics = lyrics,
                                isPublished = true,
                                isFeatured = isFeatured,
                                downloadAllowed = downloadAllowed,
                                playbackMode = playbackMode,
                                onSaved = onDismiss
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary, contentColor = ObsidianBlack)
                ) {
                    Text("Publish")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ArtistEditorDialog(
    onDismiss: () -> Unit,
    onPickPhoto: (android.net.Uri) -> String?,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Ambient Electronic") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri)?.let { photoUrl = it }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Artist / Composer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Artist Name *") }, singleLine = true)
                OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Primary Genre") }, singleLine = true)
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Biography") }, minLines = 2, maxLines = 4)
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (photoUrl.isBlank()) "Pick Artist Photo" else "Photo Selected")
                }
                OutlinedTextField(value = photoUrl, onValueChange = { photoUrl = it }, label = { Text("Or Photo HTTPS URL") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, bio, photoUrl, genre) }) { Text("Save Artist") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlbumEditorDialog(
    artists: List<Artist>,
    onDismiss: () -> Unit,
    onPickCover: (android.net.Uri) -> String?,
    onSave: (String, Artist, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedArtist by remember(artists) { mutableStateOf(artists.firstOrNull()) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var coverUrl by remember { mutableStateOf("") }
    var releaseDate by remember { mutableStateOf("2026") }
    var genre by remember { mutableStateOf("Original") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCover(uri)?.let { coverUrl = it }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Album") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Album Title *") }, singleLine = true)
                if (artists.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = dropdownExpanded, onExpandedChange = { dropdownExpanded = it }) {
                        OutlinedTextField(
                            value = selectedArtist?.name ?: "Select Artist",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Artist *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = dropdownExpanded, onDismissRequest = { dropdownExpanded = false }) {
                            artists.forEach { a ->
                                DropdownMenuItem(text = { Text(a.name) }, onClick = { selectedArtist = a; dropdownExpanded = false })
                            }
                        }
                    }
                } else {
                    Text("Create an Artist first.", color = AmberWarning)
                }
                OutlinedTextField(value = releaseDate, onValueChange = { releaseDate = it }, label = { Text("Release Date / Year") }, singleLine = true)
                OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true)
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (coverUrl.isBlank()) "Pick Cover Art" else "Cover Selected")
                }
                OutlinedTextField(value = coverUrl, onValueChange = { coverUrl = it }, label = { Text("Or Cover HTTPS URL") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = selectedArtist != null && title.isNotBlank(),
                onClick = { selectedArtist?.let { onSave(title, it, coverUrl, releaseDate, genre) } }
            ) { Text("Publish Album") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun FeaturedPlaylistEditorDialog(
    songs: List<Song>,
    onDismiss: () -> Unit,
    onPickCover: (android.net.Uri) -> String?,
    onSave: (String, String, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    val selectedSongIds = remember { mutableStateListOf<String>() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCover(uri)?.let { coverUrl = it }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Featured Playlist") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Playlist Name *") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (coverUrl.isBlank()) "Pick Cover Image" else "Cover Selected")
                }
                OutlinedTextField(value = coverUrl, onValueChange = { coverUrl = it }, label = { Text("Or Cover HTTPS URL") }, singleLine = true)
                Text("Select Included Tracks (${selectedSongIds.size})", style = MaterialTheme.typography.labelLarge)
                songs.take(20).forEach { s ->
                    val checked = selectedSongIds.contains(s.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selectedSongIds.remove(s.id) else selectedSongIds.add(s.id)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = {
                            if (it) selectedSongIds.add(s.id) else selectedSongIds.remove(s.id)
                        })
                        Text("${s.title} — ${s.artistName}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = { onSave(name, description, coverUrl, selectedSongIds.toList()) }) {
                Text("Publish Playlist")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
