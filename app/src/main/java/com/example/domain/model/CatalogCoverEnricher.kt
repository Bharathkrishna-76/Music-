package com.example.domain.model

import com.example.domain.drive.DriveLinkParser

data class EnrichedCatalogResult(
    val songs: List<Song>,
    val albums: List<Album>,
    val artists: List<Artist>,
    val featuredPlaylists: List<FeaturedPlaylist>
)

/**
 * Cross-enriches cover artwork across songs, albums, artists, and featured playlists so
 * missing or device-local URIs seamlessly resolve from related catalog items across every screen.
 */
object CatalogCoverEnricher {

    fun isPublicCoverUrl(url: String?): Boolean {
        val normalized = DriveLinkParser.normalizeImageUrl(url) ?: return false
        return !DriveLinkParser.isLocalDeviceUri(normalized)
    }

    fun enrich(
        songs: List<Song>,
        albums: List<Album>,
        artists: List<Artist>,
        featuredPlaylists: List<FeaturedPlaylist>
    ): EnrichedCatalogResult {
        val artistPhotoById = artists.associate { it.id to it.photoUrl }

        // Index initial public song covers by albumId and normalized albumTitle
        val songCoverByAlbumId = songs
            .filter { !it.albumId.isNullOrBlank() && isPublicCoverUrl(it.coverImageUrl) }
            .groupBy { it.albumId!! }
            .mapValues { (_, list) -> list.first().coverImageUrl }

        val songCoverByAlbumTitle = songs
            .filter { !it.albumTitle.isNullOrBlank() && isPublicCoverUrl(it.coverImageUrl) }
            .groupBy { it.albumTitle!!.trim().lowercase() }
            .mapValues { (_, list) -> list.first().coverImageUrl }

        val songCoverByArtistId = songs
            .filter { it.artistId.isNotBlank() && isPublicCoverUrl(it.coverImageUrl) }
            .groupBy { it.artistId }
            .mapValues { (_, list) -> list.first().coverImageUrl }

        // 1. Enrich albums (own cover -> album track cover -> artist photo)
        val enrichedAlbums = albums.map { album ->
            val resolvedCover = when {
                isPublicCoverUrl(album.coverImageUrl) -> album.coverImageUrl
                !songCoverByAlbumId[album.id].isNullOrBlank() -> songCoverByAlbumId[album.id].orEmpty()
                !songCoverByAlbumTitle[album.title.trim().lowercase()].isNullOrBlank() ->
                    songCoverByAlbumTitle[album.title.trim().lowercase()].orEmpty()
                isPublicCoverUrl(artistPhotoById[album.artistId]) ->
                    artistPhotoById[album.artistId].orEmpty()
                else -> album.coverImageUrl
            }
            if (resolvedCover != album.coverImageUrl) album.copy(coverImageUrl = resolvedCover) else album
        }
        val albumCoverById = enrichedAlbums.associate { it.id to it.coverImageUrl }
        val albumCoverByTitle = enrichedAlbums
            .filter { isPublicCoverUrl(it.coverImageUrl) }
            .associate { it.title.trim().lowercase() to it.coverImageUrl }

        // Index featured playlist covers by songId as an additional fallback source
        val playlistCoverBySongId = buildMap<String, String> {
            featuredPlaylists.forEach { pl ->
                if (isPublicCoverUrl(pl.coverImageUrl)) {
                    pl.songIds.forEach { songId ->
                        putIfAbsent(songId, pl.coverImageUrl)
                    }
                }
            }
        }

        // 2. Enrich songs (own cover -> album by ID -> album by title -> artist photo -> artist song -> playlist)
        val enrichedSongs = songs.map { song ->
            val titleKey = song.albumTitle?.trim()?.lowercase().orEmpty()
            val resolvedCover = when {
                isPublicCoverUrl(song.coverImageUrl) -> song.coverImageUrl
                !song.albumId.isNullOrBlank() && isPublicCoverUrl(albumCoverById[song.albumId]) ->
                    albumCoverById[song.albumId].orEmpty()
                titleKey.isNotEmpty() && isPublicCoverUrl(albumCoverByTitle[titleKey]) ->
                    albumCoverByTitle[titleKey].orEmpty()
                isPublicCoverUrl(artistPhotoById[song.artistId]) ->
                    artistPhotoById[song.artistId].orEmpty()
                !songCoverByArtistId[song.artistId].isNullOrBlank() ->
                    songCoverByArtistId[song.artistId].orEmpty()
                !playlistCoverBySongId[song.id].isNullOrBlank() ->
                    playlistCoverBySongId[song.id].orEmpty()
                else -> song.coverImageUrl
            }
            if (resolvedCover != song.coverImageUrl) song.copy(coverImageUrl = resolvedCover) else song
        }

        val songById = enrichedSongs.associateBy { it.id }

        // 3. Enrich artists (own photo -> album cover -> song cover)
        val enrichedArtists = artists.map { artist ->
            val resolvedPhoto = when {
                isPublicCoverUrl(artist.photoUrl) -> artist.photoUrl
                else -> {
                    val albumFallback = enrichedAlbums.firstOrNull {
                        it.artistId == artist.id && isPublicCoverUrl(it.coverImageUrl)
                    }?.coverImageUrl
                    val songFallback = enrichedSongs.firstOrNull {
                        it.artistId == artist.id && isPublicCoverUrl(it.coverImageUrl)
                    }?.coverImageUrl
                    albumFallback ?: songFallback ?: artist.photoUrl
                }
            }
            if (resolvedPhoto != artist.photoUrl) artist.copy(photoUrl = resolvedPhoto) else artist
        }

        // 4. Enrich featured playlists (own cover -> any contained song cover)
        val enrichedFeaturedPlaylists = featuredPlaylists.map { pl ->
            val resolvedCover = when {
                isPublicCoverUrl(pl.coverImageUrl) -> pl.coverImageUrl
                else -> pl.songIds.firstNotNullOfOrNull { id ->
                    songById[id]?.coverImageUrl?.takeIf { isPublicCoverUrl(it) }
                } ?: pl.coverImageUrl.ifBlank {
                    pl.songIds.firstNotNullOfOrNull { id ->
                        songById[id]?.coverImageUrl?.takeIf { it.isNotBlank() }
                    }.orEmpty()
                }
            }
            if (resolvedCover != pl.coverImageUrl) pl.copy(coverImageUrl = resolvedCover) else pl
        }

        return EnrichedCatalogResult(
            songs = enrichedSongs,
            albums = enrichedAlbums,
            artists = enrichedArtists,
            featuredPlaylists = enrichedFeaturedPlaylists
        )
    }

    fun enrichSongsOnly(songs: List<Song>): List<Song> {
        val coverByAlbumId = songs
            .filter { !it.albumId.isNullOrBlank() && isPublicCoverUrl(it.coverImageUrl) }
            .groupBy { it.albumId!! }
            .mapValues { (_, list) -> list.first().coverImageUrl }
        val coverByArtistId = songs
            .filter { it.artistId.isNotBlank() && isPublicCoverUrl(it.coverImageUrl) }
            .groupBy { it.artistId }
            .mapValues { (_, list) -> list.first().coverImageUrl }

        return songs.map { song ->
            if (isPublicCoverUrl(song.coverImageUrl)) {
                song
            } else {
                val fallback = song.albumId?.let { coverByAlbumId[it] } ?: coverByArtistId[song.artistId]
                if (!fallback.isNullOrBlank()) song.copy(coverImageUrl = fallback) else song
            }
        }
    }
}
