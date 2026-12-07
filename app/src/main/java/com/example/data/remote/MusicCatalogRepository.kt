package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.domain.model.Album
import com.example.domain.model.AppReleaseConfig
import com.example.domain.model.Artist
import com.example.domain.model.FeaturedPlaylist
import com.example.domain.model.PlayEvent
import com.example.domain.model.Song
import com.example.domain.model.SongSource
import com.example.domain.model.UserListeningStats
import com.example.domain.model.UserProfile
import com.example.domain.model.VideoPlaylist
import com.example.domain.model.VideoSong
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MusicCatalogRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    /**
     * Public listener stream: Strictly filters `isPublished == true` to align with
     * Firestore security rules (`rules are not filters`).
     */
    fun observePublishedSongs(limitCount: Long = 100L): Flow<List<Song>> {
        val path = "songs"
        return db.collection(path)
            .whereEqualTo("isPublished", true)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Song::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    /**
     * Paginated fetch for large libraries using cursor snapshot.
     */
    suspend fun fetchPublishedSongsPage(
        pageSize: Long = 25L,
        lastSnapshot: DocumentSnapshot? = null
    ): Pair<List<Song>, DocumentSnapshot?> {
        val path = "songs"
        return try {
            var query: Query = db.collection(path)
                .whereEqualTo("isPublished", true)
                .limit(pageSize)
            if (lastSnapshot != null) {
                query = query.startAfter(lastSnapshot)
            }
            val result = query.get().await()
            val songs = result.toObjects(
                Song::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val nextCursor = result.documents.lastOrNull()
            songs to nextCursor
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            throw e
        }
    }

    fun observePublishedAlbums(): Flow<List<Album>> {
        val path = "albums"
        return db.collection(path)
            .whereEqualTo("isPublished", true)
            .limit(100L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Album::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observePublishedArtists(): Flow<List<Artist>> {
        val path = "artists"
        return db.collection(path)
            .whereEqualTo("isPublished", true)
            .limit(100L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Artist::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeFeaturedPlaylists(): Flow<List<FeaturedPlaylist>> {
        val path = "featuredPlaylists"
        return db.collection(path)
            .whereEqualTo("isPublished", true)
            .limit(100L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FeaturedPlaylist::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observePublishedVideoSongs(): Flow<List<VideoSong>> {
        val path = "videoSongs"
        return db.collection(path)
            .whereEqualTo("isPublished", true)
            .limit(100L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    VideoSong::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observePublishedVideoPlaylists(): Flow<List<VideoPlaylist>> {
        val path = "videoPlaylists"
        return db.collection(path)
            .whereEqualTo("isPublished", true)
            .limit(100L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    VideoPlaylist::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    // --- ADMIN CATALOG MANAGEMENT ---

    fun observeAllSongsAdmin(): Flow<List<Song>> {
        val path = "songs"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Song::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllAlbumsAdmin(): Flow<List<Album>> {
        val path = "albums"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Album::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllArtistsAdmin(): Flow<List<Artist>> {
        val path = "artists"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Artist::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllFeaturedPlaylistsAdmin(): Flow<List<FeaturedPlaylist>> {
        val path = "featuredPlaylists"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FeaturedPlaylist::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllVideoSongsAdmin(): Flow<List<VideoSong>> {
        val path = "videoSongs"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    VideoSong::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllVideoPlaylistsAdmin(): Flow<List<VideoPlaylist>> {
        val path = "videoPlaylists"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    VideoPlaylist::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun getRegisteredUsersCountAdmin(): Int {
        val path = "users"
        return try {
            db.collection(path).get().await().size()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            0
        }
    }

    fun observeRecentPlayEventsAdmin(limitCount: Long = 500L): Flow<List<PlayEvent>> {
        val path = "playEvents"
        return db.collection(path)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PlayEvent::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.playedAt?.seconds ?: 0L }
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllListeningStatsAdmin(): Flow<List<UserListeningStats>> {
        val path = "listeningStats"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserListeningStats::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> {
        val path = "users"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun getSongSourceAdmin(songId: String): SongSource? {
        val docRef = db.collection("songSources").document(songId)
        return try {
            docRef.get().await().toObject(
                SongSource::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            null
        }
    }

    suspend fun saveSongWithSource(song: Song, source: SongSource): String {
        requireUserId()
        val isCreate = song.id.isBlank()
        val songRef = if (isCreate) {
            db.collection("songs").document()
        } else {
            db.collection("songs").document(song.id)
        }
        val songId = songRef.id
        val sourceRef = db.collection("songSources").document(songId)

        val songPayload = buildMap<String, Any> {
            put("title", song.title.trim())
            put("artistId", song.artistId)
            put("artistName", song.artistName.trim())
            song.albumId?.takeIf { it.isNotBlank() }?.let { put("albumId", it) }
            song.albumTitle?.takeIf { it.isNotBlank() }?.let { put("albumTitle", it) }
            put("genre", song.genre.trim())
            put("language", song.language.trim().take(40))
            put("coverImageUrl", song.coverImageUrl.trim())
            put("durationMs", song.durationMs)
            put("lyrics", song.lyrics)
            put("isPublished", song.isPublished)
            put("isFeatured", song.isFeatured)
            put("downloadAllowed", song.downloadAllowed)
            put("playbackMode", song.playbackMode)
            song.publicTestFileId?.takeIf { it.isNotBlank() }?.let { put("publicTestFileId", it) }
            put("availableQualities", song.availableQualities)
            put("playCount", song.playCount)
            put("playsToday", song.playsToday)
            put("playsWeek", song.playsWeek)
            put("playsMonth", song.playsMonth)
            if (isCreate) {
                put("createdAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }

        val sourcePayload = buildMap<String, Any> {
            put("songId", songId)
            put("driveFileId", source.driveFileId.trim())
            source.lowQualityFileId?.takeIf { it.isNotBlank() }?.let { put("lowQualityFileId", it) }
            source.mediumQualityFileId?.takeIf { it.isNotBlank() }?.let { put("mediumQualityFileId", it) }
            source.highQualityFileId?.takeIf { it.isNotBlank() }?.let { put("highQualityFileId", it) }
            source.backendEndpointPath?.takeIf { it.isNotBlank() }?.let { put("backendEndpointPath", it) }
            put("updatedAt", FieldValue.serverTimestamp())
        }

        try {
            val batch = db.batch()
            if (isCreate) {
                batch.set(songRef, songPayload)
            } else {
                batch.update(songRef, songPayload)
            }
            batch.set(sourceRef, sourcePayload)
            batch.commit().await()
            return songId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, songRef.path)
            throw e
        }
    }

    suspend fun setSongPublished(song: Song, published: Boolean) {
        requireUserId()
        require(song.id.isNotBlank()) { "Song ID required" }
        val docRef = db.collection("songs").document(song.id)
        try {
            docRef.update(
                mapOf(
                    "isPublished" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteSong(songId: String) {
        requireUserId()
        val songRef = db.collection("songs").document(songId)
        val sourceRef = db.collection("songSources").document(songId)
        try {
            val batch = db.batch()
            batch.delete(songRef)
            batch.delete(sourceRef)
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, songRef.path)
            throw e
        }
    }

    suspend fun saveArtist(artist: Artist): String {
        requireUserId()
        val isCreate = artist.id.isBlank()
        val docRef = if (isCreate) db.collection("artists").document() else db.collection("artists").document(artist.id)
        return try {
            if (isCreate) {
                val payload = mapOf(
                    "name" to artist.name.trim(),
                    "biography" to artist.biography.trim(),
                    "photoUrl" to artist.photoUrl.trim(),
                    "genre" to artist.genre.trim(),
                    "isPublished" to artist.isPublished,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "name" to artist.name.trim(),
                    "biography" to artist.biography.trim(),
                    "photoUrl" to artist.photoUrl.trim(),
                    "genre" to artist.genre.trim(),
                    "isPublished" to artist.isPublished,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteArtist(artistId: String) {
        requireUserId()
        val docRef = db.collection("artists").document(artistId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun saveAlbum(album: Album): String {
        requireUserId()
        val isCreate = album.id.isBlank()
        val docRef = if (isCreate) db.collection("albums").document() else db.collection("albums").document(album.id)
        return try {
            if (isCreate) {
                val payload = mapOf(
                    "title" to album.title.trim(),
                    "artistId" to album.artistId,
                    "artistName" to album.artistName.trim(),
                    "coverImageUrl" to album.coverImageUrl.trim(),
                    "releaseDate" to album.releaseDate.trim(),
                    "genre" to album.genre.trim(),
                    "isPublished" to album.isPublished,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "title" to album.title.trim(),
                    "artistId" to album.artistId,
                    "artistName" to album.artistName.trim(),
                    "coverImageUrl" to album.coverImageUrl.trim(),
                    "releaseDate" to album.releaseDate.trim(),
                    "genre" to album.genre.trim(),
                    "isPublished" to album.isPublished,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteAlbum(albumId: String) {
        requireUserId()
        val docRef = db.collection("albums").document(albumId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun saveFeaturedPlaylist(playlist: FeaturedPlaylist): String {
        requireUserId()
        val isCreate = playlist.id.isBlank()
        val docRef = if (isCreate) {
            db.collection("featuredPlaylists").document()
        } else {
            db.collection("featuredPlaylists").document(playlist.id)
        }
        return try {
            if (isCreate) {
                val payload = mapOf(
                    "name" to playlist.name.trim(),
                    "description" to playlist.description.trim(),
                    "coverImageUrl" to playlist.coverImageUrl.trim(),
                    "songIds" to playlist.songIds,
                    "isPublished" to playlist.isPublished,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "name" to playlist.name.trim(),
                    "description" to playlist.description.trim(),
                    "coverImageUrl" to playlist.coverImageUrl.trim(),
                    "songIds" to playlist.songIds,
                    "isPublished" to playlist.isPublished,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteFeaturedPlaylist(playlistId: String) {
        requireUserId()
        val docRef = db.collection("featuredPlaylists").document(playlistId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun saveVideoSong(video: VideoSong): String {
        requireUserId()
        val isCreate = video.id.isBlank()
        val docRef = if (isCreate) {
            db.collection("videoSongs").document()
        } else {
            db.collection("videoSongs").document(video.id)
        }
        val payload = buildMap<String, Any> {
            put("title", video.title.trim().take(160))
            put("artistName", video.artistName.trim().take(120))
            put("youtubeUrl", video.youtubeUrl.trim())
            put("youtubeVideoId", video.youtubeVideoId.trim())
            put("thumbnailUrl", video.thumbnailUrl.trim())
            put("genre", video.genre.trim().ifBlank { "Music Video" }.take(60))
            put("language", video.language.trim().take(40))
            video.playlistId?.takeIf { it.isNotBlank() }?.let { put("playlistId", it) }
            video.playlistName?.takeIf { it.isNotBlank() }?.let { put("playlistName", it.take(120)) }
            put("isPublished", video.isPublished)
            if (isCreate) {
                put("createdAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return try {
            if (isCreate) {
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun setVideoSongPublished(video: VideoSong, published: Boolean) {
        requireUserId()
        require(video.id.isNotBlank()) { "Video ID required" }
        val docRef = db.collection("videoSongs").document(video.id)
        try {
            docRef.update(
                mapOf(
                    "isPublished" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteVideoSong(videoId: String) {
        requireUserId()
        val docRef = db.collection("videoSongs").document(videoId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun saveVideoPlaylist(playlist: VideoPlaylist): String {
        requireUserId()
        val isCreate = playlist.id.isBlank()
        val docRef = if (isCreate) {
            db.collection("videoPlaylists").document()
        } else {
            db.collection("videoPlaylists").document(playlist.id)
        }
        return try {
            if (isCreate) {
                val payload = mapOf(
                    "name" to playlist.name.trim().take(120),
                    "description" to playlist.description.trim().take(500),
                    "thumbnailUrl" to playlist.thumbnailUrl.trim(),
                    "videoIds" to playlist.videoIds.distinct().take(200),
                    "isPublished" to playlist.isPublished,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "name" to playlist.name.trim().take(120),
                    "description" to playlist.description.trim().take(500),
                    "thumbnailUrl" to playlist.thumbnailUrl.trim(),
                    "videoIds" to playlist.videoIds.distinct().take(200),
                    "isPublished" to playlist.isPublished,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteVideoPlaylist(playlistId: String) {
        requireUserId()
        val docRef = db.collection("videoPlaylists").document(playlistId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    fun observeAppReleaseConfig(): Flow<AppReleaseConfig?> =
        db.collection("appConfig")
            .document("release")
            .snapshots()
            .map { doc -> doc.toAppReleaseConfigOrNull() }
            .catch { error ->
                logFlowFirestoreError(error, OperationType.GET, "appConfig/release")
                emit(null)
            }

    /**
     * Explicitly queries Firestore from the server (with cache fallback if offline) so opening or
     * resuming the app always checks the latest published update configuration immediately.
     */
    suspend fun fetchLatestAppReleaseConfig(): AppReleaseConfig? {
        if (auth.currentUser == null) return null
        val docRef = db.collection("appConfig").document("release")
        return try {
            val serverSnap = runCatching { docRef.get(com.google.firebase.firestore.Source.SERVER).await() }
                .getOrNull()
            val snap = serverSnap ?: docRef.get().await()
            snap.toAppReleaseConfigOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFlowFirestoreError(e, OperationType.GET, "appConfig/release")
            null
        }
    }

    private fun DocumentSnapshot.toAppReleaseConfigOrNull(): AppReleaseConfig? {
        if (!exists()) return null
        val code = (getLong("latestVersionCode") ?: getLong("versionCode"))?.toInt() ?: 1
        val name = (getString("latestVersionName") ?: getString("versionName")).orEmpty().ifBlank { "1.0.0" }
        val url = getString("downloadUrl").orEmpty()
        val screenshot = getString("screenshotUrl").orEmpty()
        val notes = getString("releaseNotes").orEmpty()
        val mandatory = getBoolean("isMandatory") ?: getBoolean("mandatory") ?: false
        val active = getBoolean("isActive") ?: getBoolean("active") ?: false
        return AppReleaseConfig(
            id = id,
            latestVersionCode = code,
            latestVersionName = name,
            downloadUrl = url,
            screenshotUrl = screenshot,
            releaseNotes = notes,
            isMandatory = mandatory,
            isActive = active,
            updatedAt = getTimestamp("updatedAt")
        )
    }

    suspend fun saveAppReleaseConfig(config: AppReleaseConfig) {
        requireUserId()
        val docRef = db.collection("appConfig").document("release")
        try {
            val payload = mapOf(
                "latestVersionCode" to config.latestVersionCode.coerceIn(1, 1_000_000),
                "latestVersionName" to config.latestVersionName.trim().take(40),
                "downloadUrl" to config.downloadUrl.trim().take(1000),
                "screenshotUrl" to config.screenshotUrl.trim().take(1000),
                "releaseNotes" to config.releaseNotes.trim().take(2000),
                "isMandatory" to config.isMandatory,
                "isActive" to config.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    private fun logFlowFirestoreError(error: Throwable, operationType: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser != null) {
            handleFirestoreError(toLog, operationType, path)
        }
    }
}
