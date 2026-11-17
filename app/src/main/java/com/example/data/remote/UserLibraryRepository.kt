package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.domain.model.AudioQuality
import com.example.domain.model.FavouritesDoc
import com.example.domain.model.PlayHistoryEntry
import com.example.domain.model.Song
import com.example.domain.model.UserPlaylist
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserLibraryRepository(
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

    fun observeFavouriteSongIds(userId: String): Flow<List<String>> {
        val path = "favourites/$userId"
        return db.collection("favourites").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) emptyList()
                else snapshot.toObject(
                    FavouritesDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.songIds ?: emptyList()
            }
            .catch { error ->
                logFlowError(error, OperationType.GET, path, userId)
                throw error
            }
    }

    suspend fun toggleFavourite(songId: String, currentlyFavourite: Boolean) {
        val uid = requireUserId()
        val docRef = db.collection("favourites").document(uid)
        try {
            val snap = docRef.get().await()
            val currentList = if (snap.exists()) {
                snap.toObject(FavouritesDoc::class.java)?.songIds.orEmpty()
            } else emptyList()
            val updated = if (currentlyFavourite) {
                currentList.filterNot { it == songId }
            } else {
                (currentList + songId).distinct().take(1000)
            }
            val payload = mapOf(
                "userId" to uid,
                "songIds" to updated,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            throw e
        }
    }

    fun observeUserPlaylists(userId: String): Flow<List<UserPlaylist>> {
        val path = "playlists"
        return db.collection(path)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserPlaylist::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    suspend fun createPlaylist(name: String, coverImageUrl: String = ""): String {
        val uid = requireUserId()
        val docRef = db.collection("playlists").document()
        val payload = mapOf(
            "userId" to uid,
            "name" to name.trim().take(100),
            "coverImageUrl" to coverImageUrl.trim(),
            "songIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun addSongToPlaylist(playlist: UserPlaylist, songId: String) {
        requireUserId()
        require(playlist.id.isNotBlank())
        val docRef = db.collection("playlists").document(playlist.id)
        val updatedIds = (playlist.songIds + songId).distinct().take(500)
        try {
            docRef.update(
                mapOf(
                    "songIds" to updatedIds,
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

    suspend fun removeSongFromPlaylist(playlist: UserPlaylist, songId: String) {
        requireUserId()
        require(playlist.id.isNotBlank())
        val docRef = db.collection("playlists").document(playlist.id)
        val updatedIds = playlist.songIds.filterNot { it == songId }
        try {
            docRef.update(
                mapOf(
                    "songIds" to updatedIds,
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

    suspend fun deletePlaylist(playlistId: String) {
        requireUserId()
        val docRef = db.collection("playlists").document(playlistId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    fun observePlayHistory(userId: String): Flow<List<PlayHistoryEntry>> {
        val path = "playHistory"
        return db.collection(path)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PlayHistoryEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.lastPlayedAt?.seconds ?: 0L }
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    suspend fun recordPlayHistory(song: Song, positionMs: Long) {
        val uid = requireUserId()
        val docId = "${uid}_${song.id}".take(128)
        val docRef = db.collection("playHistory").document(docId)
        val payload = mapOf(
            "userId" to uid,
            "songId" to song.id,
            "songTitle" to song.title.take(150),
            "artistName" to song.artistName.take(120),
            "coverImageUrl" to song.coverImageUrl.take(1000),
            "lastPlayedAt" to FieldValue.serverTimestamp(),
            "lastPositionMs" to positionMs.coerceAtLeast(0L)
        )
        try {
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
        }
    }

    suspend fun clearPlayHistory(userId: String) {
        requireUserId()
        val path = "playHistory"
        try {
            val snap = db.collection(path)
                .whereEqualTo("userId", userId)
                .get()
                .await()
            if (snap.isEmpty) return
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    /**
     * Records an append-only playEvent in Firestore. Trusted backend Cloud Functions
     * process this event to update songs.playCount / trending windows safely.
     */
    suspend fun recordPlayEvent(songId: String) {
        val uid = requireUserId()
        val docRef = db.collection("playEvents").document()
        val payload = mapOf(
            "userId" to uid,
            "songId" to songId,
            "playedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
        }
    }

    suspend fun updateUserPreferences(
        notificationsEnabled: Boolean? = null,
        preferredAudioQuality: AudioQuality? = null
    ) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        val updates = buildMap<String, Any> {
            notificationsEnabled?.let { put("notificationsEnabled", it) }
            preferredAudioQuality?.let { put("preferredAudioQuality", it.raw) }
            put("updatedAt", FieldValue.serverTimestamp())
        }
        try {
            docRef.update(updates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    private fun logFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, operationType, path)
        }
    }
}
