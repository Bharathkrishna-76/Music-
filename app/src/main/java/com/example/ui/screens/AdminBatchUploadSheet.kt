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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import com.example.ui.components.NeumorphicButton
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.NeumorphicChip
import com.example.ui.components.ResonanceArtwork
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.RoseFavourite
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.BatchTrackDraft

private val BATCH_QUICK_GENRES = listOf(
    "Original", "Electronic", "Ambient", "Lo-Fi", "Acoustic", "Pop", "Cinematic"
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
    adminViewModel: AdminViewModel,
    onDismiss: () -> Unit,
    onPickCover: (Uri) -> String?
) {
    val context = LocalContext.current
    val neu = LocalNeumorphicColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedArtist by remember(artists) { mutableStateOf(artists.firstOrNull()) }
    var artistDropdownExpanded by remember { mutableStateOf(false) }

    var createNewAlbum by remember { mutableStateOf(false) }
    var newAlbumTitle by remember { mutableStateOf("") }
    var selectedAlbum by remember(albums) { mutableStateOf<Album?>(null) }
    var albumDropdownExpanded by remember { mutableStateOf(false) }

    var selectedPlaylist by remember(featuredPlaylists) { mutableStateOf<FeaturedPlaylist?>(null) }
    var playlistDropdownExpanded by remember { mutableStateOf(false) }

    var genre by remember { mutableStateOf(selectedArtist?.genre?.ifBlank { "Original" } ?: "Original") }
    var sharedCoverUrl by remember { mutableStateOf("") }
    var publishLive by remember { mutableStateOf(true) }
    var downloadAllowed by remember { mutableStateOf(true) }

    var bulkMode by remember { mutableStateOf(false) }
    var bulkPasteText by remember { mutableStateOf("") }

    val trackDrafts = remember {
        mutableStateListOf(
            BatchTrackDraft(title = "", driveInput = ""),
            BatchTrackDraft(title = "", driveInput = "")
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickCover(uri)?.let { sharedCoverUrl = it }
        }
    }

    val validCount = trackDrafts.count {
        it.title.isNotBlank() && DriveLinkParser.extractAndValidate(it.driveInput) is DriveLinkParser.ParseResult.Valid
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
                            OutlinedTextField(
                                value = newAlbumTitle,
                                onValueChange = { newAlbumTitle = it },
                                label = { Text("New Album Title *") },
                                placeholder = { Text("e.g. Midnight Sessions Vol. 2") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("batch_new_album_title")
                            )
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

                        // Optional Featured Playlist Target
                        if (featuredPlaylists.isNotEmpty()) {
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

                        // Shared Cover Art
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ResonanceArtwork(
                                imageUrl = sharedCoverUrl.ifBlank { selectedAlbum?.coverImageUrl.orEmpty() },
                                contentDescription = "Shared cover preview",
                                modifier = Modifier.size(64.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (sharedCoverUrl.isBlank()) "Shared Cover Art" else "Replace Cover")
                                }
                                OutlinedTextField(
                                    value = sharedCoverUrl,
                                    onValueChange = { sharedCoverUrl = it },
                                    label = { Text("Or Cover Image URL") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Genre Chips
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

                // SECTION 2: Input Mode Toggle (Track Rows vs Bulk Paste)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeumorphicChip(
                        label = "Track Rows (${trackDrafts.size})",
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
                        NeumorphicCard(
                            cornerRadius = 16.dp,
                            accentBorder = if (parsed is DriveLinkParser.ParseResult.Valid && draft.title.isNotBlank()) {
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
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty().trim()
                                                if (clipText.isNotBlank()) {
                                                    trackDrafts[idx] = draft.copy(driveInput = clipText)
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
                                                text = parsed.reason,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberWarning,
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
                }
                val canSubmit = !isSaving &&
                    selectedArtist != null &&
                    validCount > 0 &&
                    (!createNewAlbum || newAlbumTitle.isNotBlank())

                NeumorphicButton(
                    onClick = {
                        selectedArtist?.let { artist ->
                            adminViewModel.saveSongGroup(
                                context = context,
                                drafts = trackDrafts.toList(),
                                artist = artist,
                                existingAlbum = if (createNewAlbum) null else selectedAlbum,
                                newAlbumTitle = if (createNewAlbum) newAlbumTitle else null,
                                targetPlaylist = selectedPlaylist,
                                genre = genre,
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
                        Text("Uploading Group...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Filled.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (publishLive) "Publish $validCount Track(s) as Group" else "Save $validCount Draft(s)",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
