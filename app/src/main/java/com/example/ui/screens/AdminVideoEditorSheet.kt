package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.VideoPlaylist
import com.example.domain.model.VideoSong
import com.example.domain.youtube.YouTubeLinkParser
import com.example.ui.components.ResonanceArtwork
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseFavourite
import com.example.ui.viewmodel.AdminViewModel

private val VIDEO_GENRES = listOf(
    "Music Video", "Lyrical Video", "Live Performance", "Acoustic", "Devotional", "Cinematic", "Original"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoSongEditorSheet(
    existingVideo: VideoSong?,
    videoPlaylists: List<VideoPlaylist>,
    isSaving: Boolean,
    adminViewModel: AdminViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var youtubeInput by remember(existingVideo) { mutableStateOf(existingVideo?.youtubeUrl.orEmpty()) }
    var title by remember(existingVideo) { mutableStateOf(existingVideo?.title.orEmpty()) }
    var artistName by remember(existingVideo) { mutableStateOf(existingVideo?.artistName.orEmpty()) }
    var genre by remember(existingVideo) { mutableStateOf(existingVideo?.genre.orEmpty().ifBlank { "Music Video" }) }
    var language by remember(existingVideo) { mutableStateOf(existingVideo?.language.orEmpty()) }
    var selectedPlaylist by remember(existingVideo, videoPlaylists) {
        mutableStateOf(videoPlaylists.firstOrNull { it.id == existingVideo?.playlistId })
    }
    var playlistDropdownExpanded by remember { mutableStateOf(false) }
    var showQuickPlaylistDialog by remember { mutableStateOf(false) }

    var isFetchingMetadata by remember { mutableStateOf(false) }
    var fetchedThumbnailUrl by remember(existingVideo) { mutableStateOf(existingVideo?.thumbnailUrl.orEmpty()) }
    var lastAutoFetchedVideoId by remember(existingVideo) { mutableStateOf(existingVideo?.youtubeVideoId.orEmpty()) }

    val parsed = remember(youtubeInput) { YouTubeLinkParser.extractAndValidate(youtubeInput) }
    val validParsed = parsed as? YouTubeLinkParser.ParseResult.Valid

    // Automatically fetch YouTube thumbnail, title, and channel name when a valid YouTube link is pasted
    LaunchedEffect(validParsed?.videoId) {
        val valid = validParsed ?: return@LaunchedEffect
        if (valid.videoId != lastAutoFetchedVideoId) {
            fetchedThumbnailUrl = valid.thumbnailUrl
            isFetchingMetadata = true
            val meta = YouTubeLinkParser.fetchOEmbedMetadata(valid.canonicalUrl)
            isFetchingMetadata = false
            lastAutoFetchedVideoId = valid.videoId
            if (meta != null) {
                meta.thumbnailUrl?.takeIf { it.isNotBlank() }?.let {
                    fetchedThumbnailUrl = it
                }
                if (title.isBlank()) {
                    meta.title?.takeIf { it.isNotBlank() }?.let { title = it }
                }
                if (artistName.isBlank()) {
                    meta.authorName?.takeIf { it.isNotBlank() }?.let { artistName = it }
                }
            }
        }
    }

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
                        color = RoseFavourite.copy(alpha = 0.16f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OndemandVideo,
                            contentDescription = null,
                            tint = RoseFavourite,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (existingVideo == null) "Publish YouTube Video Song" else "Edit Video Song",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Paste YouTube link • Auto-fetches thumbnail & details",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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

            // Scrollable form body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // SECTION 1: YouTube URL + Auto Thumbnail Preview
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (validParsed != null) EmeraldSuccess.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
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
                                text = "1. YouTube Video Link",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = RoseFavourite
                            )
                            TextButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                    if (clipText.isNotBlank()) {
                                        youtubeInput = clipText.trim()
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_paste_youtube_link_button")
                            ) {
                                Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paste Link")
                            }
                        }

                        OutlinedTextField(
                            value = youtubeInput,
                            onValueChange = { youtubeInput = it },
                            label = { Text("YouTube URL or Video ID *") },
                            placeholder = { Text("https://youtu.be/... or youtube.com/watch?v=...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_youtube_url_input")
                        )

                        // Status & Test Launch Row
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
                                when {
                                    isFetchingMetadata -> {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp), color = CyanAccent)
                                        Text(
                                            text = "Fetching YouTube thumbnail & info...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanAccent
                                        )
                                    }
                                    validParsed != null -> {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Thumbnail ready • ID: ${validParsed.videoId}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldSuccess,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    parsed is YouTubeLinkParser.ParseResult.Invalid -> {
                                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = parsed.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberWarning,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                            if (validParsed != null) {
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(validParsed.canonicalUrl))
                                            )
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Open")
                                }
                            }
                        }

                        // Auto-fetched 16:9 YouTube Thumbnail Preview
                        val previewThumb = fetchedThumbnailUrl.ifBlank { validParsed?.thumbnailUrl.orEmpty() }
                        if (previewThumb.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                ResonanceArtwork(
                                    imageUrl = previewThumb,
                                    contentDescription = "Auto-fetched YouTube thumbnail",
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                                            )
                                        )
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = RoseFavourite.copy(alpha = 0.92f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = "Auto Thumbnail",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 2: Video Details, Language & Video Playlist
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
                            text = "2. Video Details & Playlist",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(160) },
                            label = { Text("Video Song Title *") },
                            placeholder = { Text("Auto-filled from YouTube or enter custom title") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_video_title_input")
                        )

                        OutlinedTextField(
                            value = artistName,
                            onValueChange = { artistName = it.take(120) },
                            label = { Text("Artist / Channel Name *") },
                            placeholder = { Text("Your YouTube Channel or Artist Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_video_artist_input")
                        )

                        // Video Playlist Selector + Inline Create Playlist
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ExposedDropdownMenuBox(
                                    expanded = playlistDropdownExpanded,
                                    onExpandedChange = { playlistDropdownExpanded = it }
                                ) {
                                    OutlinedTextField(
                                        value = selectedPlaylist?.name ?: "No Video Playlist (Standalone)",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Video Playlist (Shown in User Videos Tab)") },
                                        leadingIcon = { Icon(Icons.Filled.PlaylistPlay, contentDescription = null) },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = playlistDropdownExpanded)
                                        },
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
                                            text = { Text("No Video Playlist (Standalone)") },
                                            onClick = {
                                                selectedPlaylist = null
                                                playlistDropdownExpanded = false
                                            }
                                        )
                                        videoPlaylists.forEach { pl ->
                                            DropdownMenuItem(
                                                text = { Text("${pl.name} (${pl.videoIds.size} videos)") },
                                                onClick = {
                                                    selectedPlaylist = pl
                                                    playlistDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { showQuickPlaylistDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("admin_quick_new_video_playlist_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Create Video Playlist", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New")
                            }
                        }

                        // Genre Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VIDEO_GENRES.forEach { preset ->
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

                        // Language Chips
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            Text("Video Language", style = MaterialTheme.typography.labelLarge)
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
                            placeholder = { Text("e.g. Kannada, Hindi, English") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            // Sticky Bottom Bar
            val canSave = !isSaving && validParsed != null && title.isNotBlank()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = canSave,
                    onClick = {
                        adminViewModel.saveVideoSong(
                            context = context,
                            existingVideo = existingVideo,
                            youtubeInput = youtubeInput,
                            title = title,
                            artistName = artistName,
                            genre = genre,
                            language = language,
                            customThumbnailUrl = fetchedThumbnailUrl,
                            selectedPlaylist = selectedPlaylist,
                            allVideoPlaylists = videoPlaylists,
                            isPublished = false,
                            onSaved = onDismiss
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Save Draft")
                }

                Button(
                    enabled = canSave,
                    onClick = {
                        adminViewModel.saveVideoSong(
                            context = context,
                            existingVideo = existingVideo,
                            youtubeInput = youtubeInput,
                            title = title,
                            artistName = artistName,
                            genre = genre,
                            language = language,
                            customThumbnailUrl = fetchedThumbnailUrl,
                            selectedPlaylist = selectedPlaylist,
                            allVideoPlaylists = videoPlaylists,
                            isPublished = true,
                            onSaved = onDismiss
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoseFavourite,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("admin_publish_video_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(20.dp))
                    } else {
                        Text(
                            text = if (existingVideo?.isPublished == true) "Save Changes" else "Publish Video",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showQuickPlaylistDialog) {
        QuickVideoPlaylistCreateDialog(
            suggestedThumbnailUrl = fetchedThumbnailUrl.ifBlank { validParsed?.thumbnailUrl.orEmpty() },
            isSaving = isSaving,
            onDismiss = { showQuickPlaylistDialog = false },
            onCreate = { plName, plDesc ->
                adminViewModel.saveVideoPlaylist(
                    name = plName,
                    description = plDesc,
                    thumbnailUrl = fetchedThumbnailUrl.ifBlank { validParsed?.thumbnailUrl.orEmpty() },
                    videoIds = existingVideo?.id?.takeIf { it.isNotBlank() }?.let { listOf(it) }.orEmpty()
                ) { created ->
                    selectedPlaylist = created
                    showQuickPlaylistDialog = false
                }
            }
        )
    }
}

@Composable
private fun QuickVideoPlaylistCreateDialog(
    suggestedThumbnailUrl: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Video Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "This playlist will appear directly inside the User Videos tab.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (suggestedThumbnailUrl.isNotBlank()) {
                    ResonanceArtwork(
                        imageUrl = suggestedThumbnailUrl,
                        contentDescription = "Playlist cover preview",
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(120) },
                    label = { Text("Playlist Name *") },
                    placeholder = { Text("e.g. Official Music Videos, Kannada Hits") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_video_playlist_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text("Description (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving && name.isNotBlank(),
                onClick = { onCreate(name, description) },
                modifier = Modifier.testTag("quick_video_playlist_confirm_button")
            ) {
                Text("Create & Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPlaylistEditorSheet(
    existingPlaylist: VideoPlaylist?,
    allVideos: List<VideoSong>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, thumbnailUrl: String, videoIds: List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existingPlaylist) { mutableStateOf(existingPlaylist?.name.orEmpty()) }
    var description by remember(existingPlaylist) { mutableStateOf(existingPlaylist?.description.orEmpty()) }
    var search by remember { mutableStateOf("") }
    val selectedIds = remember(existingPlaylist) {
        mutableStateListOf<String>().apply {
            existingPlaylist?.videoIds?.let { addAll(it) }
        }
    }

    val filteredVideos = remember(allVideos, search) {
        if (search.isBlank()) allVideos
        else allVideos.filter {
            it.title.contains(search, ignoreCase = true) ||
                it.artistName.contains(search, ignoreCase = true)
        }
    }

    val autoThumb = remember(selectedIds.toList(), allVideos, existingPlaylist) {
        val firstSelectedThumb = allVideos.firstOrNull { selectedIds.contains(it.id) }?.thumbnailUrl
        firstSelectedThumb?.takeIf { it.isNotBlank() } ?: existingPlaylist?.thumbnailUrl.orEmpty()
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
                text = if (existingPlaylist == null) "Create Video Playlist" else "Edit Video Playlist",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(120) },
                label = { Text("Playlist Name *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(500) },
                label = { Text("Description") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Select Videos (${selectedIds.size} selected)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filter video songs...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            filteredVideos.forEach { v ->
                val checked = selectedIds.contains(v.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (checked) selectedIds.remove(v.id) else selectedIds.add(v.id)
                        }
                        .minimumInteractiveComponentSize()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { if (it) selectedIds.add(v.id) else selectedIds.remove(v.id) }
                    )
                    ResonanceArtwork(
                        imageUrl = v.thumbnailUrl,
                        contentDescription = v.title,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(width = 56.dp, height = 36.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            v.artistName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                    onClick = { onSave(name, description, autoThumb, selectedIds.toList()) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) {
                    Text(if (existingPlaylist == null) "Publish Playlist" else "Update Playlist")
                }
            }
        }
    }
}
