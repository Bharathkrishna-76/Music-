package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.FeaturedPlaylist
import com.example.ui.components.NeumorphicButton
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.NeumorphicChip
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.RoseFavourite
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.BatchTrackDraft
import com.example.ui.viewmodel.DriveUploadUiState

private val BATCH_QUICK_GENRES = listOf(
    "Original", "Electronic", "Ambient", "Lo-Fi", "Acoustic", "Pop", "Cinematic"
)

private val BATCH_QUICK_LANGUAGES = listOf(
    "Kannada", "Hindi", "English", "Tamil", "Telugu", "Malayalam", "Punjabi", "Instrumental"
)

/**
 * Parses bulk lines like:
 *   "Midnight Echo | https://drive.google.com/file/d/..."
 *   "https://drive.google.com/file/d/..."
 */
fun parseBulkTrackLines(rawText: String, startIndex: Int = 1): List<BatchTrackDraft> {
    var counter = startIndex
    return rawText
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .mapNotNull { line ->
            val parts = when {
                line.contains("|") -> line.split("|", limit = 2)
                line.contains(" - http") -> {
                    val idx = line.indexOf(" - http")
                    listOf(line.substring(0, idx), line.substring(idx + 3))
                }
                else -> listOf("", line)
            }
            val parsedTitle = parts[0].trim()
            val parsedDrive = parts.getOrElse(1) { "" }.trim()
            if (parsedDrive.isBlank()) return@mapNotNull null
            val title = parsedTitle.ifBlank { "Track ${counter++}" }
            BatchTrackDraft(title = title, driveInput = parsedDrive)
        }
        .toList()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchSongUploadSheet(
    artists: List<Artist>,
    albums: List<Album>,
    featuredPlaylists: List<FeaturedPlaylist>,
    isSaving: Boolean,
    batchProgress: String?,
    batchFraction: Float?,
    coverUploadState: DriveUploadUiState,
    adminViewModel: AdminViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val neu = LocalNeumorphicColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedArtist by remember(artists) { mutableStateOf(artists.firstOrNull()) }
    var artistDropdownExpanded by remember { mutableStateOf(false) }

    var createNewAlbum by remember { mutableStateOf(false) }
    var newAlbumTitle by remember { mutableStateOf("") }
    var newAlbumReleaseDate by remember { mutableStateOf("2026") }
    var selectedAlbum by remember(albums) { mutableStateOf<Album?>(null) }
    var albumDropdownExpanded by remember { mutableStateOf(false) }

    var createNewPlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var selectedPlaylist by remember(featuredPlaylists) { mutableStateOf<FeaturedPlaylist?>(null) }
    var playlistDropdownExpanded by remember { mutableStateOf(false) }

    var genre by remember { mutableStateOf(selectedArtist?.genre?.ifBlank { "Original" } ?: "Original") }
    var language by remember { mutableStateOf("") }
    var sharedCoverUrl by remember { mutableStateOf("") }
    var publishLive by remember { mutableStateOf(true) }
    var downloadAllowed by remember { mutableStateOf(true) }

    var bulkMode by remember { mutableStateOf(false) }
    var bulkPasteText by remember { mutableStateOf("") }
    var singleRowPickTargetIdx by remember { mutableIntStateOf(-1) }

    val trackDrafts = remember {
        mutableStateListOf(
            BatchTrackDraft(title = "", driveInput = "")
        )
    }

    val multiAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            adminViewModel.inspectLocalAudioFiles(context, uris) { inspected ->
                if (trackDrafts.all { it.title.isBlank() && it.driveInput.isBlank() && it.localAudioUri == null }) {
                    trackDrafts.clear()
                }
                trackDrafts.addAll(inspected)
                bulkMode = false
            }
        }
    }

    val singleRowAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val idx = singleRowPickTargetIdx
        if (uri != null && idx in trackDrafts.indices) {
            adminViewModel.inspectLocalAudioFiles(context, listOf(uri)) { inspected ->
                val meta = inspected.firstOrNull() ?: return@inspectLocalAudioFiles
                if (idx in trackDrafts.indices) {
                    val existing = trackDrafts[idx]
                    trackDrafts[idx] = existing.copy(
                        title = existing.title.ifBlank { meta.title },
                        durationSeconds = meta.durationSeconds,
                        localAudioUri = meta.localAudioUri,
                        localFileName = meta.localFileName
                    )
                }
            }
        }
    }

    val isCoverUploading = coverUploadState is DriveUploadUiState.InProgress

    val validCount = trackDrafts.count { draft ->
        draft.title.isNotBlank() && (
            draft.localAudioUri != null ||
                DriveLinkParser.extractAndValidate(draft.driveInput) is DriveLinkParser.ParseResult.Valid
            )
    }
    val localFilesToUploadCount = trackDrafts.count { draft ->
        draft.title.isNotBlank() &&
            draft.localAudioUri != null &&
            DriveLinkParser.extractAndValidate(draft.driveInput) !is DriveLinkParser.ParseResult.Valid
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = neu.surface,
        contentColor = neu.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .testTag("batch_song_upload_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = neu.accent.copy(alpha = 0.16f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LibraryAdd,
                            contentDescription = null,
                            tint = neu.accent,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Upload Song Group",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = neu.textPrimary
                        )
                        Text(
                            text = "Batch publish tracks to an Artist, Album or Playlist",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = neu.textPrimary)
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp),
                color = neu.borderHighlight
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // SECTION 1: Group Target & Shared Metadata
                NeumorphicCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "1. Group Destination & Shared Art",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = neu.accent
                        )

                        // Artist Selector
                        ExposedDropdownMenuBox(
                            expanded = artistDropdownExpanded,
                            onExpandedChange = { if (artists.isNotEmpty()) artistDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedArtist?.name ?: "Create an Artist First",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Artist *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = artistDropdownExpanded) },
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
                                            if (genre == "Original" && artist.genre.isNotBlank()) {
                                                genre = artist.genre
                                            }
                                            artistDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Album Toggle: Existing vs New Album for this Group
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Create New Album for Group", style = MaterialTheme.typography.bodyMedium, color = neu.textPrimary)
                                Text(
                                    "Automatically creates an album & links all tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neu.textSecondary
                                )
                            }
                            Switch(checked = createNewAlbum, onCheckedChange = { createNewAlbum = it })
                        }

                        if (createNewAlbum) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newAlbumTitle,
                                    onValueChange = { newAlbumTitle = it },
                                    label = { Text("New Album Title *") },
                                    placeholder = { Text("e.g. Midnight Sessions") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .testTag("batch_new_album_title")
                                )
                                OutlinedTextField(
                                    value = newAlbumReleaseDate,
                                    onValueChange = { newAlbumReleaseDate = it },
                                    label = { Text("Year") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.7f)
                                )
                            }
                        } else {
                            ExposedDropdownMenuBox(
                                expanded = albumDropdownExpanded,
                                onExpandedChange = { albumDropdownExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedAlbum?.title ?: "Singles (No Album)",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Existing Album (Optional)") },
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
                                        text = { Text("Singles (No Album)") },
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
                        }

                        // Optional Featured Playlist Target (Existing or Inline Create New)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Create New Playlist for Group", style = MaterialTheme.typography.bodyMedium, color = neu.textPrimary)
                                Text(
                                    "Bundle these tracks into a new Featured Playlist",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neu.textSecondary
                                )
                            }
                            Switch(checked = createNewPlaylist, onCheckedChange = { createNewPlaylist = it })
                        }

                        if (createNewPlaylist) {
                            OutlinedTextField(
                                value = newPlaylistName,
                                onValueChange = { newPlaylistName = it },
                                label = { Text("New Playlist Name *") },
                                placeholder = { Text("e.g. Kannada Melodies Mix") },
                                leadingIcon = { Icon(Icons.Filled.PlaylistAdd, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("batch_new_playlist_name")
                            )
                        } else if (featuredPlaylists.isNotEmpty()) {
                            ExposedDropdownMenuBox(
                                expanded = playlistDropdownExpanded,
                                onExpandedChange = { playlistDropdownExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedPlaylist?.name ?: "Do Not Add to Featured Playlist",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Also Add Group to Featured Playlist") },
                                    leadingIcon = { Icon(Icons.Filled.PlaylistAdd, contentDescription = null) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = playlistDropdownExpanded) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = playlistDropdownExpanded,
                                    onDismissRequest = { playlistDropdownExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("None") },
                                        onClick = {
                                            selectedPlaylist = null
                                            playlistDropdownExpanded = false
                                        }
                                    )
                                    featuredPlaylists.forEach { fp ->
                                        DropdownMenuItem(
                                            text = { Text("${fp.name} (${fp.songIds.size} tracks)") },
                                            onClick = {
                                                selectedPlaylist = fp
                                                playlistDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Shared Cover Art (Interactive Crop + Auto-Compressed & Stored in Google Drive)
                        DriveCoverArtPickerRow(
                            currentUrl = sharedCoverUrl,
                            fallbackPreviewUrl = selectedAlbum?.coverImageUrl.orEmpty(),
                            buttonLabelEmpty = "Choose, Crop & Upload Cover",
                            buttonLabelFilled = "Replace & Crop Cover",
                            urlFieldLabel = "Or Public Cover Image / Drive URL",
                            uploadState = coverUploadState,
                            onUrlChange = { sharedCoverUrl = it },
                            onCompressedImageReady = { compressed ->
                                adminViewModel.uploadPreCompressedCoverToDrive(
                                    context = context,
                                    compressed = compressed,
                                    labelPrefix = newAlbumTitle.ifBlank { selectedAlbum?.title ?: "group_cover" }
                                ) { uploaded ->
                                    sharedCoverUrl = uploaded.publicImageUrl
                                }
                            }
                        )

                        // Genre Chips
                        Text("Genre", style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BATCH_QUICK_GENRES.forEach { preset ->
                                NeumorphicChip(
                                    label = preset,
                                    selected = genre.equals(preset, ignoreCase = true),
                                    onClick = { genre = preset }
                                )
                            }
                        }

                        // Language Chips + Editable Input
                        Text("Song Language", style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BATCH_QUICK_LANGUAGES.forEach { lang ->
                                NeumorphicChip(
                                    label = lang,
                                    selected = language.equals(lang, ignoreCase = true),
                                    onClick = { language = if (language.equals(lang, ignoreCase = true)) "" else lang }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = language,
                            onValueChange = { language = it },
                            label = { Text("Language (Optional)") },
                            placeholder = { Text("e.g. Kannada, Hindi, English, Tamil...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_language_input")
                        )

                        // Live & Offline switches
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Publish Immediately", style = MaterialTheme.typography.bodyMedium, color = neu.textPrimary)
                            Switch(checked = publishLive, onCheckedChange = { publishLive = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Allow Offline Downloads", style = MaterialTheme.typography.bodyMedium, color = neu.textPrimary)
                            Switch(checked = downloadAllowed, onCheckedChange = { downloadAllowed = it })
                        }
                    }
                }

                // SECTION 2: Direct Multi-File Upload from Device + Mode Switch
                NeumorphicButton(
                    onClick = { multiAudioPicker.launch(arrayOf("audio/*")) },
                    enabled = !isSaving,
                    isAccent = true,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_pick_audio_files_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Pick Audio Files from Device (Direct to Drive)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeumorphicChip(
                        label = "Track Queue (${trackDrafts.size})",
                        selected = !bulkMode,
                        onClick = { bulkMode = false },
                        modifier = Modifier.weight(1f)
                    )
                    NeumorphicChip(
                        label = "Bulk Paste Links",
                        selected = bulkMode,
                        onClick = { bulkMode = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Bulk Paste Mode
                AnimatedVisibility(visible = bulkMode) {
                    NeumorphicCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Paste One Song Per Line",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = neu.accent
                                )
                                TextButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                        if (clipText.isNotBlank()) {
                                            bulkPasteText = if (bulkPasteText.isBlank()) clipText else "$bulkPasteText\n$clipText"
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Paste")
                                }
                            }
                            Text(
                                text = "Format: Song Title | Google Drive Link (or just paste one Drive link per line)",
                                style = MaterialTheme.typography.bodySmall,
                                color = neu.textSecondary
                            )
                            OutlinedTextField(
                                value = bulkPasteText,
                                onValueChange = { bulkPasteText = it },
                                minLines = 5,
                                maxLines = 10,
                                placeholder = {
                                    Text("Neon Horizon | https://drive.google.com/file/d/...\nStarlight Drift | https://drive.google.com/file/d/...")
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("batch_bulk_paste_input")
                            )
                            NeumorphicButton(
                                onClick = {
                                    val parsed = parseBulkTrackLines(bulkPasteText, startIndex = trackDrafts.size + 1)
                                    if (parsed.isNotEmpty()) {
                                        if (trackDrafts.all { it.title.isBlank() && it.driveInput.isBlank() }) {
                                            trackDrafts.clear()
                                        }
                                        trackDrafts.addAll(parsed)
                                        bulkPasteText = ""
                                        bulkMode = false
                                    }
                                },
                                enabled = bulkPasteText.isNotBlank(),
                                isAccent = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("batch_parse_links_button")
                            ) {
                                Text("Parse & Add to Track Queue", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Interactive Track Rows
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tracks Ready: $validCount / ${trackDrafts.size}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (validCount > 0) EmeraldSuccess else neu.textSecondary
                        )
                        TextButton(
                            onClick = { trackDrafts.add(BatchTrackDraft()) },
                            modifier = Modifier.testTag("batch_add_row_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Track Row")
                        }
                    }

                    trackDrafts.forEachIndexed { idx, draft ->
                        val parsed = remember(draft.driveInput) { DriveLinkParser.extractAndValidate(draft.driveInput) }
                        val hasLocalAudio = draft.localAudioUri != null
                        val isRowReady = draft.title.isNotBlank() && (hasLocalAudio || parsed is DriveLinkParser.ParseResult.Valid)
                        NeumorphicCard(
                            cornerRadius = 16.dp,
                            accentBorder = if (isRowReady) {
                                EmeraldSuccess.copy(alpha = 0.45f)
                            } else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Track #${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = neu.accent
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                singleRowPickTargetIdx = idx
                                                singleRowAudioPicker.launch(arrayOf("audio/*"))
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                Icons.Filled.UploadFile,
                                                contentDescription = "Pick audio file from device",
                                                tint = neu.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty().trim()
                                                if (clipText.isNotBlank()) {
                                                    trackDrafts[idx] = draft.copy(driveInput = clipText, localAudioUri = null, localFileName = null)
                                                }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.ContentPaste, contentDescription = "Paste Drive link", tint = neu.accentCyan, modifier = Modifier.size(18.dp))
                                        }
                                        if (trackDrafts.size > 1) {
                                            IconButton(
                                                onClick = { trackDrafts.removeAt(idx) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove row", tint = RoseFavourite, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = draft.title,
                                    onValueChange = { trackDrafts[idx] = draft.copy(title = it) },
                                    label = { Text("Song Title *") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (hasLocalAudio && parsed !is DriveLinkParser.ParseResult.Valid) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = CyanAccent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Filled.AudioFile, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = draft.localFileName ?: "Device Audio Selected",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = neu.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Will auto-upload to Google Drive • ${draft.durationSeconds}s",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CyanAccent
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    trackDrafts[idx] = draft.copy(localAudioUri = null, localFileName = null)
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = "Clear file", tint = neu.textSecondary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = draft.driveInput,
                                        onValueChange = { trackDrafts[idx] = draft.copy(driveInput = it) },
                                        label = { Text("Google Drive Share Link or File ID *") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        when (parsed) {
                                            is DriveLinkParser.ParseResult.Valid -> {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(14.dp))
                                                Text(
                                                    text = "Valid Drive ID: ${parsed.fileId}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldSuccess,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            is DriveLinkParser.ParseResult.Invalid -> {
                                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(14.dp))
                                                Text(
                                                    text = "Tap the file icon to upload from device, or paste a Drive link",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AmberWarning,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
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

            HorizontalDivider(color = neu.borderHighlight)

            // Progress & Sticky Upload CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(neu.surface)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!batchProgress.isNullOrBlank()) {
                    Text(
                        text = batchProgress,
                        style = MaterialTheme.typography.labelMedium,
                        color = neu.accentCyan
                    )
                    if (batchFraction != null) {
                        LinearProgressIndicator(
                            progress = { batchFraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = neu.accentCyan
                        )
                    }
                }
                val canSubmit = !isSaving &&
                    !isCoverUploading &&
                    selectedArtist != null &&
                    validCount > 0 &&
                    !DriveLinkParser.isLocalDeviceUri(sharedCoverUrl) &&
                    (!createNewAlbum || newAlbumTitle.isNotBlank()) &&
                    (!createNewPlaylist || newPlaylistName.isNotBlank())

                NeumorphicButton(
                    onClick = {
                        selectedArtist?.let { artist ->
                            adminViewModel.saveSongGroup(
                                context = context,
                                drafts = trackDrafts.toList(),
                                artist = artist,
                                existingAlbum = if (createNewAlbum) null else selectedAlbum,
                                newAlbumTitle = if (createNewAlbum) newAlbumTitle else null,
                                newAlbumReleaseDate = newAlbumReleaseDate,
                                targetPlaylist = if (createNewPlaylist) null else selectedPlaylist,
                                newPlaylistName = if (createNewPlaylist) newPlaylistName else null,
                                genre = genre,
                                language = language,
                                sharedCoverUrl = sharedCoverUrl,
                                isPublished = publishLive,
                                downloadAllowed = downloadAllowed,
                                onCompleted = onDismiss
                            )
                        }
                    },
                    enabled = canSubmit,
                    isAccent = true,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_upload_submit_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Uploading to Drive & Publishing...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Filled.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                localFilesToUploadCount > 0 && publishLive -> "Upload to Drive & Publish $validCount Track(s)"
                                localFilesToUploadCount > 0 -> "Upload to Drive & Save $validCount Draft(s)"
                                publishLive -> "Publish $validCount Track(s) as Group"
                                else -> "Save $validCount Draft(s)"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
