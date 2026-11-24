package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.PlaybackMode
import com.example.domain.model.Song
import com.example.ui.components.ResonanceArtwork
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.AdminViewModel

private val QUICK_GENRES = listOf(
    "Original", "Electronic", "Ambient", "Lo-Fi", "Acoustic", "Pop", "Cinematic"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongEditorSheet(
    existingSong: Song?,
    artists: List<Artist>,
    albums: List<Album>,
    isSaving: Boolean,
    adminViewModel: AdminViewModel,
    onPreviewSong: (Song) -> Unit,
    onDismiss: () -> Unit,
    onPickCover: (Uri) -> String?
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingSong) { mutableStateOf(existingSong?.title.orEmpty()) }
    var selectedArtist by remember(existingSong, artists) {
        mutableStateOf(
            artists.firstOrNull { it.id == existingSong?.artistId } ?: artists.firstOrNull()
        )
    }
    var artistDropdownExpanded by remember { mutableStateOf(false) }
    var showQuickArtistDialog by remember { mutableStateOf(false) }

    var selectedAlbum by remember(existingSong, albums) {
        mutableStateOf(albums.firstOrNull { it.id == existingSong?.albumId })
    }
    var albumDropdownExpanded by remember { mutableStateOf(false) }

    var genre by remember(existingSong) { mutableStateOf(existingSong?.genre.orEmpty().ifBlank { "Original" }) }
    var driveInput by remember(existingSong) { mutableStateOf(existingSong?.publicTestFileId.orEmpty()) }
    var coverImageUrl by remember(existingSong) { mutableStateOf(existingSong?.coverImageUrl.orEmpty()) }
    var durationSecondsText by remember(existingSong) {
        mutableStateOf(((existingSong?.durationMs ?: 180_000L) / 1000L).toString())
    }
    var lyrics by remember(existingSong) { mutableStateOf(existingSong?.lyrics.orEmpty()) }
    var lyricsExpanded by remember(existingSong) { mutableStateOf(!existingSong?.lyrics.isNullOrBlank()) }
    var isFeatured by remember(existingSong) { mutableStateOf(existingSong?.isFeatured ?: false) }
    var downloadAllowed by remember(existingSong) { mutableStateOf(existingSong?.downloadAllowed ?: true) }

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (existingSong == null) "Upload Track" else "Edit Track",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Paste a Google Drive link & publish straight to listeners",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            )

            // Scrollable Form Body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // SECTION 1: Google Drive Audio Source
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (parsedResult is DriveLinkParser.ParseResult.Valid) {
                            EmeraldSuccess.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "1. Google Drive Audio",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                    if (clipText.isNotBlank()) {
                                        driveInput = clipText.trim()
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paste Link")
                            }
                        }

                        OutlinedTextField(
                            value = driveInput,
                            onValueChange = { driveInput = it },
                            label = { Text("Drive Share Link or File ID *") },
                            placeholder = { Text("https://drive.google.com/file/d/...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_song_drive_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                when (parsedResult) {
                                    is DriveLinkParser.ParseResult.Valid -> {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Ready • ${parsedResult.fileId}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldSuccess,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    is DriveLinkParser.ParseResult.Invalid -> {
                                        Icon(
                                            Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = AmberWarning,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = parsedResult.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberWarning,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
                                                coverImageUrl = coverImageUrl.ifBlank { selectedAlbum?.coverImageUrl.orEmpty() },
                                                durationMs = (durationSecondsText.toLongOrNull() ?: 180L) * 1000L,
                                                lyrics = lyrics,
                                                isPublished = true,
                                                playbackMode = PlaybackMode.PUBLIC_TEST.raw,
                                                publicTestFileId = parsedResult.fileId
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Preview")
                                }
                            }
                        }
                    }
                }

                // SECTION 2: Artwork & Core Details
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "2. Track Info & Artwork",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ResonanceArtwork(
                                imageUrl = coverImageUrl.ifBlank { selectedAlbum?.coverImageUrl.orEmpty() },
                                contentDescription = "Cover preview",
                                modifier = Modifier.size(72.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (coverImageUrl.isBlank()) "Choose Cover Art" else "Replace Cover Art")
                                }
                                OutlinedTextField(
                                    value = coverImageUrl,
                                    onValueChange = { coverImageUrl = it },
                                    label = { Text("Or Paste Image URL") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Song Title *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_song_title_input")
                        )

                        // Artist Selector + Inline Quick Create Artist
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ExposedDropdownMenuBox(
                                    expanded = artistDropdownExpanded,
                                    onExpandedChange = {
                                        if (artists.isNotEmpty()) artistDropdownExpanded = it
                                    }
                                ) {
                                    OutlinedTextField(
                                        value = selectedArtist?.name ?: "No Artists Yet",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Artist *") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = artistDropdownExpanded)
                                        },
                                        shape = RoundedCornerShape(14.dp),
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
                                                    if (genre.isBlank() || genre == "Original") {
                                                        genre = artist.genre.ifBlank { "Original" }
                                                    }
                                                    artistDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { showQuickArtistDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(54.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "New Artist", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New")
                            }
                        }

                        // Optional Album Dropdown
                        ExposedDropdownMenuBox(
                            expanded = albumDropdownExpanded,
                            onExpandedChange = { albumDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedAlbum?.title ?: "Single (No Album)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Album (Optional)") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = albumDropdownExpanded) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = albumDropdownExpanded,
                                onDismissRequest = { albumDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Single (No Album)") },
                                    onClick = {
                                        selectedAlbum = null
                                        albumDropdownExpanded = false
                                    }
                                )
                                albums.forEach { album ->
                                    DropdownMenuItem(
                                        text = { Text("${album.title} • ${album.artistName}") },
                                        onClick = {
                                            selectedAlbum = album
                                            albumDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Quick Genre Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QUICK_GENRES.forEach { preset ->
                                FilterChip(
                                    selected = genre.equals(preset, ignoreCase = true),
                                    onClick = { genre = preset },
                                    label = { Text(preset) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = genre,
                                onValueChange = { genre = it },
                                label = { Text("Genre") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = durationSecondsText,
                                onValueChange = { durationSecondsText = it.filter { c -> c.isDigit() } },
                                label = { Text("Duration (sec)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                    }
                }

                // SECTION 3: Options & Collapsible Lyrics
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Feature on Home Banner", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Highlight this track in the hero carousel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = isFeatured, onCheckedChange = { isFeatured = it })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Allow Offline Downloads", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Listeners can cache for offline playback",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = downloadAllowed, onCheckedChange = { downloadAllowed = it })
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { lyricsExpanded = !lyricsExpanded }
                                .minimumInteractiveComponentSize()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Lyrics, contentDescription = null, tint = CyanAccent)
                                Column {
                                    Text("Synchronized Lyrics (Optional)", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        if (lyrics.isBlank()) "Tap to paste LRC or plain lyrics" else "${lyrics.lines().size} lines added",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (lyricsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null
                            )
                        }

                        AnimatedVisibility(visible = lyricsExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = lyrics,
                                    onValueChange = { lyrics = it },
                                    label = { Text("Lyrics or Timestamped LRC ([00:12.00] Line)") },
                                    minLines = 4,
                                    maxLines = 8,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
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
                                        Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Insert Sample LRC")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            // Sticky Bottom Save / Publish Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = !isSaving && selectedArtist != null && parsedResult is DriveLinkParser.ParseResult.Valid && title.isNotBlank(),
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
                                coverImageUrl = coverImageUrl,
                                durationSeconds = durationSecondsText.toLongOrNull() ?: 180L,
                                lyrics = lyrics,
                                isPublished = false,
                                isFeatured = isFeatured,
                                downloadAllowed = downloadAllowed,
                                onSaved = onDismiss
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Save Draft")
                }

                Button(
                    enabled = !isSaving && selectedArtist != null && parsedResult is DriveLinkParser.ParseResult.Valid && title.isNotBlank(),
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
                                coverImageUrl = coverImageUrl,
                                durationSeconds = durationSecondsText.toLongOrNull() ?: 180L,
                                lyrics = lyrics,
                                isPublished = true,
                                isFeatured = isFeatured,
                                downloadAllowed = downloadAllowed,
                                onSaved = onDismiss
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = if (existingSong?.isPublished == true) "Save Changes" else "Publish Live",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showQuickArtistDialog) {
        QuickArtistCreateDialog(
            isSaving = isSaving,
            onDismiss = { showQuickArtistDialog = false },
            onCreate = { name, artistGenre ->
                adminViewModel.saveArtist(
                    name = name,
                    biography = "",
                    photoUrl = "",
                    genre = artistGenre
                ) { created ->
                    selectedArtist = created
                    if (genre == "Original" && created.genre.isNotBlank()) {
                        genre = created.genre
                    }
                    showQuickArtistDialog = false
                }
            }
        )
    }
}

@Composable
private fun QuickArtistCreateDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Original") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Add Artist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Artist Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Primary Genre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving && name.isNotBlank(),
                onClick = { onCreate(name, genre) }
            ) {
                Text("Add & Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistEditorSheet(
    existingArtist: Artist?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onPickPhoto: (Uri) -> String?,
    onSave: (String, String, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existingArtist) { mutableStateOf(existingArtist?.name.orEmpty()) }
    var bio by remember(existingArtist) { mutableStateOf(existingArtist?.biography.orEmpty()) }
    var photoUrl by remember(existingArtist) { mutableStateOf(existingArtist?.photoUrl.orEmpty()) }
    var genre by remember(existingArtist) { mutableStateOf(existingArtist?.genre.orEmpty().ifBlank { "Ambient Electronic" }) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri)?.let { photoUrl = it }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existingArtist == null) "Add Artist / Composer" else "Edit Artist",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResonanceArtwork(
                    imageUrl = photoUrl,
                    contentDescription = "Artist preview",
                    modifier = Modifier.size(72.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (photoUrl.isBlank()) "Pick Artist Photo" else "Change Photo")
                    }
                    OutlinedTextField(
                        value = photoUrl,
                        onValueChange = { photoUrl = it },
                        label = { Text("Or Photo HTTPS URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Artist Name *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = genre,
                onValueChange = { genre = it },
                label = { Text("Primary Genre") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Biography") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = !isSaving && name.isNotBlank(),
                    onClick = { onSave(name, bio, photoUrl, genre) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) {
                    Text(if (existingArtist == null) "Save Artist" else "Update Artist")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumEditorSheet(
    existingAlbum: Album?,
    artists: List<Artist>,
    isSaving: Boolean,
    adminViewModel: AdminViewModel,
    onDismiss: () -> Unit,
    onPickCover: (Uri) -> String?,
    onSave: (String, Artist, String, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(existingAlbum) { mutableStateOf(existingAlbum?.title.orEmpty()) }
    var selectedArtist by remember(existingAlbum, artists) {
        mutableStateOf(artists.firstOrNull { it.id == existingAlbum?.artistId } ?: artists.firstOrNull())
    }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var showQuickArtistDialog by remember { mutableStateOf(false) }
    var coverUrl by remember(existingAlbum) { mutableStateOf(existingAlbum?.coverImageUrl.orEmpty()) }
    var releaseDate by remember(existingAlbum) { mutableStateOf(existingAlbum?.releaseDate.orEmpty().ifBlank { "2026" }) }
    var genre by remember(existingAlbum) { mutableStateOf(existingAlbum?.genre.orEmpty().ifBlank { "Original" }) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCover(uri)?.let { coverUrl = it }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existingAlbum == null) "Create Album" else "Edit Album",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResonanceArtwork(
                    imageUrl = coverUrl,
                    contentDescription = "Album cover",
                    modifier = Modifier.size(72.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (coverUrl.isBlank()) "Pick Cover Art" else "Replace Cover")
                    }
                    OutlinedTextField(
                        value = coverUrl,
                        onValueChange = { coverUrl = it },
                        label = { Text("Or Cover HTTPS URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Album Title *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { if (artists.isNotEmpty()) dropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedArtist?.name ?: "No Artists Yet",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Artist *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = dropdownExpanded, onDismissRequest = { dropdownExpanded = false }) {
                            artists.forEach { a ->
                                DropdownMenuItem(text = { Text(a.name) }, onClick = { selectedArtist = a; dropdownExpanded = false })
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showQuickArtistDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "New Artist", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = releaseDate,
                    onValueChange = { releaseDate = it },
                    label = { Text("Release Year") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Genre") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = !isSaving && selectedArtist != null && title.isNotBlank(),
                    onClick = { selectedArtist?.let { onSave(title, it, coverUrl, releaseDate, genre) } },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) {
                    Text(if (existingAlbum == null) "Publish Album" else "Update Album")
                }
            }
        }
    }

    if (showQuickArtistDialog) {
        QuickArtistCreateDialog(
            isSaving = isSaving,
            onDismiss = { showQuickArtistDialog = false },
            onCreate = { name, artistGenre ->
                adminViewModel.saveArtist(name = name, biography = "", photoUrl = "", genre = artistGenre) { created ->
                    selectedArtist = created
                    showQuickArtistDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeaturedPlaylistEditorSheet(
    existingPlaylist: FeaturedPlaylist?,
    songs: List<Song>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onPickCover: (Uri) -> String?,
    onSave: (String, String, String, List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existingPlaylist) { mutableStateOf(existingPlaylist?.name.orEmpty()) }
    var description by remember(existingPlaylist) { mutableStateOf(existingPlaylist?.description.orEmpty()) }
    var coverUrl by remember(existingPlaylist) { mutableStateOf(existingPlaylist?.coverImageUrl.orEmpty()) }
    var trackSearch by remember { mutableStateOf("") }
    val selectedSongIds = remember(existingPlaylist) {
        mutableStateListOf<String>().apply {
            existingPlaylist?.songIds?.let { addAll(it) }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCover(uri)?.let { coverUrl = it }
    }

    val filteredSongs = remember(songs, trackSearch) {
        if (trackSearch.isBlank()) songs
        else songs.filter {
            it.title.contains(trackSearch, ignoreCase = true) ||
                it.artistName.contains(trackSearch, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingPlaylist == null) "Create Featured Playlist" else "Edit Featured Playlist",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResonanceArtwork(
                    imageUrl = coverUrl,
                    contentDescription = "Playlist cover",
                    modifier = Modifier.size(64.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (coverUrl.isBlank()) "Pick Cover Image" else "Change Cover")
                    }
                    OutlinedTextField(
                        value = coverUrl,
                        onValueChange = { coverUrl = it },
                        label = { Text("Or Cover HTTPS URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist Name *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Select Tracks (${selectedSongIds.size} selected)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = trackSearch,
                onValueChange = { trackSearch = it },
                placeholder = { Text("Filter tracks...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                filteredSongs.forEach { s ->
                    val checked = selectedSongIds.contains(s.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selectedSongIds.remove(s.id) else selectedSongIds.add(s.id)
                            }
                            .minimumInteractiveComponentSize()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) selectedSongIds.add(s.id) else selectedSongIds.remove(s.id)
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                s.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                s.artistName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = !isSaving && name.isNotBlank(),
                    onClick = { onSave(name, description, coverUrl, selectedSongIds.toList()) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) {
                    Text(if (existingPlaylist == null) "Publish Playlist" else "Update Playlist")
                }
            }
        }
    }
}
