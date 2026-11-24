package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.UserPlaylist
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.NeumorphicButton
import com.example.ui.components.NeumorphicCard
import com.example.ui.components.NeumorphicIconButton
import com.example.ui.components.ResonanceArtwork
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.RoseFavourite

@Composable
fun PlaylistsScreen(
    personalPlaylists: List<UserPlaylist>,
    featuredPlaylists: List<FeaturedPlaylist>,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onOpenPersonalPlaylist: (UserPlaylist) -> Unit,
    onOpenFeaturedPlaylist: (FeaturedPlaylist) -> Unit,
    onRenamePlaylist: (UserPlaylist, String) -> Unit = { _, _ -> },
    onQuickPlayPersonal: (UserPlaylist) -> Unit = {},
    onQuickPlayFeatured: (FeaturedPlaylist) -> Unit = {}
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val horizontalPad = responsive.horizontalPadding
    val artworkSize = if (responsive.isSmallWidth) 48.dp else 58.dp
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var renamingPlaylist by remember { mutableStateOf<UserPlaylist?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deletingPlaylist by remember { mutableStateOf<UserPlaylist?>(null) }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_playlist_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylist(newPlaylistName)
                            newPlaylistName = ""
                            showCreateDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_playlist_button")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    renamingPlaylist?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingPlaylist = null },
            title = { Text("Rename Playlist") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("New playlist name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_playlist_input")
                )
            },
            confirmButton = {
                Button(
                    enabled = renameText.isNotBlank(),
                    onClick = {
                        onRenamePlaylist(target, renameText)
                        renamingPlaylist = null
                    },
                    modifier = Modifier.testTag("confirm_rename_playlist_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingPlaylist = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    deletingPlaylist?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingPlaylist = null },
            title = { Text("Delete \"${target.name}\"?") },
            text = { Text("This removes the playlist from your library. Songs remain in the catalog.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = RoseFavourite, contentColor = Color.White),
                    onClick = {
                        onDeletePlaylist(target.id)
                        deletingPlaylist = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPlaylist = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("playlists_screen"),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Playlists",
                        style = MaterialTheme.typography.headlineLarge,
                        color = neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Personal collections & curated mixes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                NeumorphicButton(
                    onClick = { showCreateDialog = true },
                    isAccent = true,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(horizontal = if (responsive.isSmallWidth) 12.dp else 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("new_playlist_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        item {
            SectionHeader("My Playlists", "${personalPlaylists.size} personal playlists")
        }

        if (personalPlaylists.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Personal Playlists",
                    subtitle = "Create a playlist to organize your favourite original compositions.",
                    actionLabel = "Create Playlist",
                    onAction = { showCreateDialog = true }
                )
            }
        } else {
            items(personalPlaylists, key = { "personal_${it.id}" }) { pl ->
                NeumorphicCard(
                    onClick = { onOpenPersonalPlaylist(pl) },
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad)
                        .testTag("personal_playlist_${pl.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (responsive.isSmallWidth) 10.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ResonanceArtwork(
                            imageUrl = pl.coverImageUrl,
                            contentDescription = pl.name,
                            modifier = Modifier.size(artworkSize)
                        )
                        Spacer(modifier = Modifier.width(if (responsive.isSmallWidth) 10.dp else 12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = neu.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pl.songIds.size} ${if (pl.songIds.size == 1) "track" else "tracks"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = neu.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (pl.songIds.isNotEmpty()) {
                            NeumorphicIconButton(
                                onClick = { onQuickPlayPersonal(pl) },
                                size = if (responsive.isSmallWidth) 34.dp else 38.dp,
                                isAccent = true
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${pl.name}", modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                        IconButton(
                            onClick = {
                                renameText = pl.name
                                renamingPlaylist = pl
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Rename ${pl.name}", tint = neu.accent)
                        }
                        IconButton(
                            onClick = { deletingPlaylist = pl },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${pl.name}", tint = RoseFavourite)
                        }
                    }
                }
            }
        }

        if (featuredPlaylists.isNotEmpty()) {
            item {
                SectionHeader("Curated Studio Playlists", "Recommended by the composer")
            }
            items(featuredPlaylists, key = { "featured_${it.id}" }) { fp ->
                NeumorphicCard(
                    onClick = { onOpenFeaturedPlaylist(fp) },
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad)
                        .testTag("curated_playlist_${fp.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (responsive.isSmallWidth) 10.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ResonanceArtwork(
                            imageUrl = fp.coverImageUrl,
                            contentDescription = fp.name,
                            modifier = Modifier.size(artworkSize)
                        )
                        Spacer(modifier = Modifier.width(if (responsive.isSmallWidth) 10.dp else 12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fp.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = neu.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = fp.description.ifBlank { "${fp.songIds.size} curated tracks" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = neu.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        if (fp.songIds.isNotEmpty()) {
                            NeumorphicIconButton(
                                onClick = { onQuickPlayFeatured(fp) },
                                size = if (responsive.isSmallWidth) 36.dp else 40.dp,
                                isAccent = true
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${fp.name}", modifier = Modifier.size(20.dp))
                            }
                        } else {
                            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = neu.accentCyan)
                        }
                    }
                }
            }
        }
    }
}
