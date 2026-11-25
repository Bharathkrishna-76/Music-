package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.Song
import com.example.domain.model.SongSortOption
import com.example.domain.model.UiState
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.MediaArtworkCard
import com.example.ui.components.NeumorphicButton
import com.example.ui.components.NeumorphicChip
import com.example.ui.components.NeumorphicIconButton
import com.example.ui.components.ShimmerCatalogPlaceholder
import com.example.ui.components.SongRowItem
import com.example.ui.components.neumorphicInset
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.viewmodel.CatalogDashboardData

@Composable
fun ExploreScreen(
    dashboardState: UiState<CatalogDashboardData>,
    searchQuery: String,
    sortOption: SongSortOption,
    selectedGenre: String?,
    selectedLanguage: String? = null,
    filteredSongs: List<Song>,
    currentSongId: String?,
    isPlaying: Boolean,
    favouriteIds: Set<String>,
    downloadedIds: Set<String>,
    hasMorePages: Boolean,
    isLoadingMore: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSortChange: (SongSortOption) -> Unit,
    onGenreSelect: (String?) -> Unit,
    onLanguageSelect: (String?) -> Unit = {},
    onPlaySong: (Song, List<Song>) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onLoadMore: () -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val horizPad = responsive.horizontalPadding
    var sortMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("explore_screen"),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = horizPad, vertical = 12.dp)) {
                Text(
                    text = "Explore",
                    style = MaterialTheme.typography.headlineLarge,
                    color = neu.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .neumorphicInset(cornerRadius = 18.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    text = "Search songs, albums, artists, genres…",
                                    color = neu.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = neu.textSecondary) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = neu.textSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = neu.accent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = neu.textPrimary,
                                unfocusedTextColor = neu.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("explore_search_input")
                        )
                    }
                    Column {
                        NeumorphicIconButton(
                            onClick = { sortMenuExpanded = true },
                            size = 48.dp,
                            modifier = Modifier.testTag("explore_sort_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort tracks", tint = neu.accent)
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            SongSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            color = if (option == sortOption) neu.accent else neu.textPrimary
                                        )
                                    },
                                    onClick = {
                                        onSortChange(option)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        when (dashboardState) {
            is UiState.Loading -> {
                item { ShimmerCatalogPlaceholder() }
            }
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        title = "Catalog Unavailable",
                        subtitle = dashboardState.message
                    )
                }
            }
            is UiState.Success -> {
                val data = dashboardState.data

                if (data.genres.isNotEmpty()) {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizPad),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                NeumorphicChip(
                                    label = "All Genres",
                                    selected = selectedGenre == null,
                                    onClick = { onGenreSelect(null) },
                                    modifier = Modifier.testTag("genre_chip_all")
                                )
                            }
                            items(data.genres) { genre ->
                                NeumorphicChip(
                                    label = genre,
                                    selected = selectedGenre == genre,
                                    onClick = { onGenreSelect(if (selectedGenre == genre) null else genre) },
                                    modifier = Modifier.testTag("genre_chip_$genre")
                                )
                            }
                        }
                    }
                }

                if (data.languages.isNotEmpty()) {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizPad),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                NeumorphicChip(
                                    label = "All Languages",
                                    selected = selectedLanguage == null,
                                    onClick = { onLanguageSelect(null) },
                                    modifier = Modifier.testTag("language_chip_all")
                                )
                            }
                            items(data.languages) { lang ->
                                NeumorphicChip(
                                    label = lang,
                                    selected = selectedLanguage.equals(lang, ignoreCase = true),
                                    onClick = {
                                        onLanguageSelect(
                                            if (selectedLanguage.equals(lang, ignoreCase = true)) null else lang
                                        )
                                    },
                                    modifier = Modifier.testTag("language_chip_$lang")
                                )
                            }
                        }
                    }
                }

                if (data.artists.isNotEmpty() && searchQuery.isBlank()) {
                    item {
                        SectionHeader("Artists", "Original composers")
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizPad),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(data.artists, key = { it.id }) { artist ->
                                MediaArtworkCard(
                                    title = artist.name,
                                    subtitle = artist.genre,
                                    imageUrl = artist.photoUrl,
                                    onClick = { onArtistClick(artist) },
                                    testTag = "explore_artist_card_${artist.id}"
                                )
                            }
                        }
                    }
                }

                if (data.albums.isNotEmpty() && searchQuery.isBlank()) {
                    item {
                        SectionHeader("Albums")
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizPad),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(data.albums, key = { it.id }) { album ->
                                MediaArtworkCard(
                                    title = album.title,
                                    subtitle = album.artistName,
                                    imageUrl = album.coverImageUrl,
                                    onClick = { onAlbumClick(album) },
                                    testTag = "explore_album_card_${album.id}"
                                )
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = if (searchQuery.isBlank()) "All Compositions" else "Search Results",
                        subtitle = "${filteredSongs.size} tracks • Sorted by ${sortOption.label}"
                    )
                }

                if (filteredSongs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Matching Tracks",
                            subtitle = "Try clearing your search query or selecting another genre."
                        )
                    }
                } else {
                    items(filteredSongs, key = { it.id }) { song ->
                        SongRowItem(
                            song = song,
                            isCurrentSong = currentSongId == song.id,
                            isPlaying = isPlaying,
                            isFavourite = favouriteIds.contains(song.id),
                            isDownloaded = downloadedIds.contains(song.id),
                            onPlayClick = { onPlaySong(song, filteredSongs) },
                            onFavouriteClick = { onToggleFavourite(song.id) },
                            onMoreClick = { onSongMoreClick(song) },
                            modifier = Modifier.padding(horizontal = horizPad)
                        )
                    }

                    if (hasMorePages && searchQuery.isBlank()) {
                        item {
                            NeumorphicButton(
                                onClick = onLoadMore,
                                enabled = !isLoadingMore,
                                isAccent = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = horizPad)
                                    .testTag("explore_load_more")
                            ) {
                                if (isLoadingMore) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = neu.accent)
                                } else {
                                    Text("Load More Compositions", fontWeight = FontWeight.SemiBold, color = neu.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
