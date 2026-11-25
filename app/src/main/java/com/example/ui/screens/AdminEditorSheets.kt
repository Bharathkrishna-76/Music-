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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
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
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.QueueMusic
import com.example.data.remote.CompressedImageResult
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
import com.example.ui.theme.RoseFavourite
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.DriveUploadUiState

private val QUICK_GENRES = listOf(
    "Original", "Electronic", "Ambient", "Lo-Fi", "Acoustic", "Pop", "Cinematic"
)

internal val QUICK_LANGUAGES = listOf(
    "Kannada", "Hindi", "English", "Tamil", "Telugu", "Malayalam", "Punjabi", "Instrumental"
)

/**
 * Reusable cover/title image selector that automatically compresses picked images and uploads them
 * to Google Drive ("Resonance Studio/Covers") with public HTTPS URLs so artwork loads on all mobiles.
 */
@Composable
fun DriveCoverArtPickerRow(
    currentUrl: String,
    fallbackPreviewUrl: String = "",
    buttonLabelEmpty: String = "Choose, Crop & Upload",
    buttonLabelFilled: String = "Crop & Replace Art",
    urlFieldLabel: String = "Or Public Cover Image / Drive URL",
    isCircularCrop: Boolean = false,
    uploadState: DriveUploadUiState,
    onUrlChange: (String) -> Unit,
    onCompressedImageReady: (CompressedImageResult) -> Unit
) {
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri
        }
    }
    val isUploading = uploadState is DriveUploadUiState.InProgress
    val isLegacyLocal = DriveLinkParser.isLocalDeviceUri(currentUrl)

    pendingCropUri?.let { uri ->
        CoverImageCropDialog(
            imageUri = uri,
            isCircularGuide = isCircularCrop,
            onDismiss = { pendingCropUri = null },
            onCropped = { compressed ->
                pendingCropUri = null
                onCompressedImageReady(compressed)
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ResonanceArtwork(
                imageUrl = currentUrl.ifBlank { fallbackPreviewUrl },
                contentDescription = "Artwork preview",
                modifier = Modifier.size(72.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    enabled = !isUploading,
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("drive_cover_picker_button")
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Uploading to Drive...", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (currentUrl.isBlank()) buttonLabelEmpty else buttonLabelFilled,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedTextField(
                    value = currentUrl,
                    onValueChange = onUrlChange,
                    label = { Text(urlFieldLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        when (uploadState) {
            is DriveUploadUiState.InProgress -> {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = CyanAccent
                )
                Text(
                    text = uploadState.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent
                )
            }
            is DriveUploadUiState.Success -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(15.dp))
                    Text(
                        text = uploadState.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess
                    )
                }
            }
            is DriveUploadUiState.Error -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = RoseFavourite, modifier = Modifier.size(15.dp))
                    Text(
                        text = uploadState.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoseFavourite
                    )
                }
            }
            DriveUploadUiState.Idle -> Unit
        }

        if (isLegacyLocal) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberWarning.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                    Text(
                        text = "This uses a local phone path that won't display on other mobiles. Tap \"$buttonLabelFilled\" to auto-compress & store it on Google Drive.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberWarning
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongEditorSheet(
    existingSong: Song?,
    artists: List<Artist>,
    albums: List<Album>,
    featuredPlaylists: List<FeaturedPlaylist>,
    isSaving: Boolean,
    coverUploadState: DriveUploadUiState,
    audioUploadState: DriveUploadUiState,
    adminViewModel: AdminViewModel,
    onPreviewSong: (Song) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingSong) { mutableStateOf(existingSong?.title.orEmpty()) }
    var selectedArtist by remember(existingSong) {
        mutableStateOf(
            artists.firstOrNull { it.id == existingSong?.artistId } ?: artists.firstOrNull()
        )
    }
    var artistDropdownExpanded by remember { mutableStateOf(false) }
    var showQuickArtistDialog by remember { mutableStateOf(false) }

    var selectedAlbum by remember(existingSong) {
        mutableStateOf(albums.firstOrNull { it.id == existingSong?.albumId })
    }
    var albumDropdownExpanded by remember { mutableStateOf(false) }
    var showQuickAlbumDialog by remember { mutableStateOf(false) }

    val selectedPlaylistIds = remember(existingSong?.id) {
        mutableStateListOf<String>().apply {
            val songId = existingSong?.id
            if (!songId.isNullOrBlank()) {
                featuredPlaylists.filter { it.songIds.contains(songId) }.forEach { add(it.id) }
            }
        }
    }
    var showQuickPlaylistDialog by remember { mutableStateOf(false) }

    LaunchedEffect(artists) {
        if (selectedArtist == null) {
            selectedArtist = artists.firstOrNull { it.id == existingSong?.artistId } ?: artists.firstOrNull()
        }
    }
    LaunchedEffect(albums) {
        if (selectedAlbum == null && existingSong?.albumId != null) {
            selectedAlbum = albums.firstOrNull { it.id == existingSong.albumId }
        }
    }

    var genre by remember(existingSong) { mutableStateOf(existingSong?.genre.orEmpty().ifBlank { "Original" }) }
    var language by remember(existingSong) { mutableStateOf(existingSong?.language.orEmpty()) }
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

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            adminViewModel.uploadAudioFileToDrive(context, uri) { result ->
                driveInput = result.fileId
                if (title.isBlank()) {
                    title = result.suggestedTitle
                }
                if (result.durationSeconds > 0L) {
                    durationSecondsText = result.durationSeconds.toString()
                }
            }
        }
    }

    val isUploading = coverUploadState is DriveUploadUiState.InProgress ||
        audioUploadState is DriveUploadUiState.InProgress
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
                            text = "Upload audio & compressed art straight to Google Drive",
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
                // SECTION 1: Direct In-App Audio Upload + Optional Manual Drive Link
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
                                text = "1. Track Audio (Google Drive)",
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

                        // Primary In-App Direct Upload Button
                        val isAudioUploading = audioUploadState is DriveUploadUiState.InProgress
                        Button(
                            enabled = !isAudioUploading && !isSaving,
                            onClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_direct_audio_upload_button")
                        ) {
                            if (isAudioUploading) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Uploading to Google Drive...", fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (driveInput.isBlank()) "Upload Audio from Device" else "Replace Audio from Device",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        when (audioUploadState) {
                            is DriveUploadUiState.InProgress -> {
                                val pct = audioUploadState.progress
                                if (pct != null) {
                                    LinearProgressIndicator(
                                        progress = { pct.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = CyanAccent
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = CyanAccent
                                    )
                                }
                                Text(
                                    text = audioUploadState.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent
                                )
                            }
                            is DriveUploadUiState.Success -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = audioUploadState.message,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSuccess
                                    )
                                }
                            }
                            is DriveUploadUiState.Error -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = RoseFavourite, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = audioUploadState.message,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoseFavourite
                                    )
                                }
                            }
                            DriveUploadUiState.Idle -> Unit
                        }

                        OutlinedTextField(
                            value = driveInput,
                            onValueChange = { driveInput = it },
                            label = { Text("Drive File ID or Share Link *") },
                            placeholder = { Text("Auto-filled after upload, or paste Drive link") },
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

                        DriveCoverArtPickerRow(
                            currentUrl = coverImageUrl,
                            fallbackPreviewUrl = selectedAlbum?.coverImageUrl.orEmpty(),
                            buttonLabelEmpty = "Choose, Crop & Upload",
                            buttonLabelFilled = "Crop & Replace Cover",
                            urlFieldLabel = "Or Public Image / Drive URL",
                            uploadState = coverUploadState,
                            onUrlChange = { coverImageUrl = it },
                            onCompressedImageReady = { compressed ->
                                adminViewModel.uploadPreCompressedCoverToDrive(
                                    context = context,
                                    compressed = compressed,
                                    labelPrefix = title.ifBlank { "song_cover" }
                                ) { uploaded ->
                                    coverImageUrl = uploaded.publicImageUrl
                                }
                            }
                        )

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

                        // Optional Album Dropdown + Inline Custom Album Creation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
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
                            }
                            OutlinedButton(
                                enabled = selectedArtist != null,
                                onClick = { showQuickAlbumDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("admin_quick_new_album_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Create Custom Album", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New")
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

                        // Language Selection Chips + Custom Language Field
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.Language,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Song Language",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QUICK_LANGUAGES.forEach { presetLang ->
                                FilterChip(
                                    selected = language.equals(presetLang, ignoreCase = true),
                                    onClick = {
                                        language = if (language.equals(presetLang, ignoreCase = true)) "" else presetLang
                                    },
                                    label = { Text(presetLang) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                        selectedLabelColor = CyanAccent
                                    )
                                )
                            }
                        }
                        OutlinedTextField(
                            value = language,
                            onValueChange = { language = it.take(40) },
                            label = { Text("Language (Optional)") },
                            placeholder = { Text("e.g. Kannada, Hindi, English, Tamil") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_song_language_input")
                        )

                        // Featured Playlists Assignment + Inline Playlist Creation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.QueueMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Add to Playlists (${selectedPlaylistIds.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(
                                onClick = { showQuickPlaylistDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_quick_new_playlist_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Playlist")
                            }
                        }

                        if (featuredPlaylists.isEmpty()) {
                            Text(
                                text = "No playlists yet. Tap \"New Playlist\" to create one and attach this track.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                featuredPlaylists.forEach { pl ->
                                    val checked = selectedPlaylistIds.contains(pl.id)
                                    FilterChip(
                                        selected = checked,
                                        onClick = {
                                            if (checked) selectedPlaylistIds.remove(pl.id) else selectedPlaylistIds.add(pl.id)
                                        },
                                        label = { Text(pl.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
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
            val canPersistSong = !isSaving &&
                !isUploading &&
                !DriveLinkParser.isLocalDeviceUri(coverImageUrl) &&
                selectedArtist != null &&
                parsedResult is DriveLinkParser.ParseResult.Valid &&
                title.isNotBlank()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = canPersistSong,
                    onClick = {
                        selectedArtist?.let { artist ->
                            adminViewModel.saveSong(
                                context = context,
                                existingSong = existingSong,
                                title = title,
                                artist = artist,
                                album = selectedAlbum,
                                genre = genre,
                                language = language,
                                driveInput = driveInput,
                                coverImageUrl = coverImageUrl,
                                durationSeconds = durationSecondsText.toLongOrNull() ?: 180L,
                                lyrics = lyrics,
                                isPublished = false,
                                isFeatured = isFeatured,
                                downloadAllowed = downloadAllowed,
                                selectedPlaylistIds = selectedPlaylistIds.toSet(),
                                allFeaturedPlaylists = featuredPlaylists,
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
                    enabled = canPersistSong,
                    onClick = {
                        selectedArtist?.let { artist ->
                            adminViewModel.saveSong(
                                context = context,
                                existingSong = existingSong,
                                title = title,
                                artist = artist,
                                album = selectedAlbum,
                                genre = genre,
                                language = language,
                                driveInput = driveInput,
                                coverImageUrl = coverImageUrl,
                                durationSeconds = durationSecondsText.toLongOrNull() ?: 180L,
                                lyrics = lyrics,
                                isPublished = true,
                                isFeatured = isFeatured,
                                downloadAllowed = downloadAllowed,
                                selectedPlaylistIds = selectedPlaylistIds.toSet(),
                                allFeaturedPlaylists = featuredPlaylists,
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

    if (showQuickAlbumDialog && selectedArtist != null) {
        val activeArtist = selectedArtist!!
        QuickAlbumCreateDialog(
            artist = activeArtist,
            defaultGenre = genre,
            suggestedCoverUrl = coverImageUrl.takeUnless { DriveLinkParser.isLocalDeviceUri(it) }.orEmpty(),
            isSaving = isSaving,
            coverUploadState = coverUploadState,
            adminViewModel = adminViewModel,
            onDismiss = { showQuickAlbumDialog = false },
            onCreate = { albumTitle, releaseYear, albumGenre, albumCoverUrl ->
                adminViewModel.saveAlbum(
                    context = context,
                    title = albumTitle,
                    artist = activeArtist,
                    coverImageUrl = albumCoverUrl,
                    releaseDate = releaseYear,
                    genre = albumGenre
                ) { createdAlbum ->
                    selectedAlbum = createdAlbum
                    if (coverImageUrl.isBlank() && createdAlbum.coverImageUrl.isNotBlank()) {
                        coverImageUrl = createdAlbum.coverImageUrl
                    }
                    if (genre == "Original" && createdAlbum.genre.isNotBlank()) {
                        genre = createdAlbum.genre
                    }
                    showQuickAlbumDialog = false
                }
            }
        )
    }

    if (showQuickPlaylistDialog) {
        QuickPlaylistCreateDialog(
            suggestedCoverUrl = coverImageUrl.takeUnless { DriveLinkParser.isLocalDeviceUri(it) }.orEmpty(),
            isSaving = isSaving,
            coverUploadState = coverUploadState,
            adminViewModel = adminViewModel,
            onDismiss = { showQuickPlaylistDialog = false },
            onCreate = { playlistName, playlistDesc, playlistCover ->
                adminViewModel.saveFeaturedPlaylist(
                    context = context,
                    name = playlistName,
                    description = playlistDesc,
                    coverImageUrl = playlistCover,
                    songIds = existingSong?.id?.takeIf { it.isNotBlank() }?.let { listOf(it) }.orEmpty()
                ) { created ->
                    if (!selectedPlaylistIds.contains(created.id)) {
                        selectedPlaylistIds.add(created.id)
                    }
                    showQuickPlaylistDialog = false
                }
            }
        )
    }
}

@Composable
private fun QuickPlaylistCreateDialog(
    suggestedCoverUrl: String,
    isSaving: Boolean,
    coverUploadState: DriveUploadUiState,
    adminViewModel: AdminViewModel,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, coverUrl: String) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf(suggestedCoverUrl) }
    val isCoverUploading = coverUploadState is DriveUploadUiState.InProgress

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Featured Playlist") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name *") },
                    placeholder = { Text("e.g. Kannada Chill Hits") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_playlist_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DriveCoverArtPickerRow(
                    currentUrl = coverUrl,
                    buttonLabelEmpty = "Choose & Crop Cover",
                    buttonLabelFilled = "Replace Cover",
                    urlFieldLabel = "Or Playlist Cover URL",
                    uploadState = coverUploadState,
                    onUrlChange = { coverUrl = it },
                    onCompressedImageReady = { compressed ->
                        adminViewModel.uploadPreCompressedCoverToDrive(
                            context = context,
                            compressed = compressed,
                            labelPrefix = name.ifBlank { "playlist_cover" }
                        ) { uploaded ->
                            coverUrl = uploaded.publicImageUrl
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving &&
                    !isCoverUploading &&
                    !DriveLinkParser.isLocalDeviceUri(coverUrl) &&
                    name.isNotBlank(),
                onClick = { onCreate(name, description, coverUrl) },
                modifier = Modifier.testTag("quick_playlist_confirm_button")
            ) {
                Text("Create & Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun QuickAlbumCreateDialog(
    artist: Artist,
    defaultGenre: String,
    suggestedCoverUrl: String,
    isSaving: Boolean,
    coverUploadState: DriveUploadUiState,
    adminViewModel: AdminViewModel,
    onDismiss: () -> Unit,
    onCreate: (title: String, releaseYear: String, genre: String, coverUrl: String) -> Unit
) {
    val context = LocalContext.current
    var albumTitle by remember { mutableStateOf("") }
    var releaseYear by remember { mutableStateOf("2026") }
    var albumGenre by remember { mutableStateOf(defaultGenre.ifBlank { artist.genre }.ifBlank { "Original" }) }
    var albumCoverUrl by remember { mutableStateOf(suggestedCoverUrl) }
    val isCoverUploading = coverUploadState is DriveUploadUiState.InProgress

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Album") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Artist: ${artist.name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = albumTitle,
                    onValueChange = { albumTitle = it },
                    label = { Text("Album Title *") },
                    placeholder = { Text("e.g. Midnight Echoes EP") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_album_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = releaseYear,
                        onValueChange = { releaseYear = it },
                        label = { Text("Year") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = albumGenre,
                        onValueChange = { albumGenre = it },
                        label = { Text("Genre") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }
                DriveCoverArtPickerRow(
                    currentUrl = albumCoverUrl,
                    buttonLabelEmpty = "Choose & Crop Cover",
                    buttonLabelFilled = "Crop & Replace Cover",
                    urlFieldLabel = "Or Album Cover URL",
                    uploadState = coverUploadState,
                    onUrlChange = { albumCoverUrl = it },
                    onCompressedImageReady = { compressed ->
                        adminViewModel.uploadPreCompressedCoverToDrive(
                            context = context,
                            compressed = compressed,
                            labelPrefix = albumTitle.ifBlank { "album_cover" }
                        ) { uploaded ->
                            albumCoverUrl = uploaded.publicImageUrl
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving &&
                    !isCoverUploading &&
                    !DriveLinkParser.isLocalDeviceUri(albumCoverUrl) &&
                    albumTitle.isNotBlank(),
                onClick = { onCreate(albumTitle, releaseYear, albumGenre, albumCoverUrl) },
                modifier = Modifier.testTag("quick_album_confirm_button")
            ) {
                Text("Create & Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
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
    coverUploadState: DriveUploadUiState,
    adminViewModel: AdminViewModel,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existingArtist) { mutableStateOf(existingArtist?.name.orEmpty()) }
    var bio by remember(existingArtist) { mutableStateOf(existingArtist?.biography.orEmpty()) }
    var photoUrl by remember(existingArtist) { mutableStateOf(existingArtist?.photoUrl.orEmpty()) }
    var genre by remember(existingArtist) { mutableStateOf(existingArtist?.genre.orEmpty().ifBlank { "Ambient Electronic" }) }

    val isPhotoUploading = coverUploadState is DriveUploadUiState.InProgress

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

            DriveCoverArtPickerRow(
                currentUrl = photoUrl,
                buttonLabelEmpty = "Choose & Crop Photo",
                buttonLabelFilled = "Crop & Replace Photo",
                urlFieldLabel = "Or Public Photo / Drive URL",
                isCircularCrop = true,
                uploadState = coverUploadState,
                onUrlChange = { photoUrl = it },
                onCompressedImageReady = { compressed ->
                    adminViewModel.uploadPreCompressedCoverToDrive(
                        context = context,
                        compressed = compressed,
                        labelPrefix = name.ifBlank { "artist_photo" }
                    ) { uploaded ->
                        photoUrl = uploaded.publicImageUrl
                    }
                }
            )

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
                    enabled = !isSaving && !isPhotoUploading && !DriveLinkParser.isLocalDeviceUri(photoUrl) && name.isNotBlank(),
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
    coverUploadState: DriveUploadUiState,
    adminViewModel: AdminViewModel,
    onDismiss: () -> Unit,
    onSave: (String, Artist, String, String, String) -> Unit
) {
    val context = LocalContext.current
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

    val isCoverUploading = coverUploadState is DriveUploadUiState.InProgress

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

            DriveCoverArtPickerRow(
                currentUrl = coverUrl,
                buttonLabelEmpty = "Choose & Crop Cover",
                buttonLabelFilled = "Crop & Replace Cover",
                urlFieldLabel = "Or Public Cover / Drive URL",
                uploadState = coverUploadState,
                onUrlChange = { coverUrl = it },
                onCompressedImageReady = { compressed ->
                    adminViewModel.uploadPreCompressedCoverToDrive(
                        context = context,
                        compressed = compressed,
                        labelPrefix = title.ifBlank { "album_cover" }
                    ) { uploaded ->
                        coverUrl = uploaded.publicImageUrl
                    }
                }
            )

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
                    enabled = !isSaving && !isCoverUploading && !DriveLinkParser.isLocalDeviceUri(coverUrl) && selectedArtist != null && title.isNotBlank(),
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
    coverUploadState: DriveUploadUiState,
    adminViewModel: AdminViewModel,
    onDismiss: () -> Unit,
    onSave: (String, String, String, List<String>) -> Unit
) {
    val context = LocalContext.current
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

    val isCoverUploading = coverUploadState is DriveUploadUiState.InProgress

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

            DriveCoverArtPickerRow(
                currentUrl = coverUrl,
                buttonLabelEmpty = "Choose & Crop Cover",
                buttonLabelFilled = "Crop & Replace Cover",
                urlFieldLabel = "Or Public Cover / Drive URL",
                uploadState = coverUploadState,
                onUrlChange = { coverUrl = it },
                onCompressedImageReady = { compressed ->
                    adminViewModel.uploadPreCompressedCoverToDrive(
                        context = context,
                        compressed = compressed,
                        labelPrefix = name.ifBlank { "playlist_cover" }
                    ) { uploaded ->
                        coverUrl = uploaded.publicImageUrl
                    }
                }
            )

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
                    enabled = !isSaving && !isCoverUploading && !DriveLinkParser.isLocalDeviceUri(coverUrl) && name.isNotBlank(),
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
