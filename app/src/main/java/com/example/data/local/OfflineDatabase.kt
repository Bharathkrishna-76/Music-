package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class DownloadStatus(val raw: String) {
    QUEUED("QUEUED"),
    DOWNLOADING("DOWNLOADING"),
    PAUSED("PAUSED"),
    COMPLETED("COMPLETED"),
    FAILED("FAILED");

    companion object {
        fun fromRaw(raw: String?): DownloadStatus =
            entries.firstOrNull { it.raw == raw } ?: FAILED
    }
}

@Entity(tableName = "downloaded_songs")
data class DownloadedSongEntity(
    @PrimaryKey val songId: String,
    val title: String,
    val artistName: String,
    val albumTitle: String?,
    val genre: String,
    val language: String = "",
    val coverImageUrl: String,
    val localFilePath: String,
    val durationMs: Long,
    val audioQuality: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val status: String,
    val lyrics: String,
    val downloadedAtMs: Long
)

@Entity(tableName = "cached_songs")
data class CachedSongEntity(
    @PrimaryKey val songId: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val albumId: String?,
    val albumTitle: String?,
    val genre: String,
    val language: String = "",
    val coverImageUrl: String,
    val durationMs: Long,
    val lyrics: String,
    val isFeatured: Boolean,
    val downloadAllowed: Boolean,
    val playbackMode: String,
    val publicTestFileId: String?,
    val playCount: Long,
    val cachedAtMs: Long
)

@Entity(tableName = "local_favourites")
data class LocalFavouriteEntity(
    @PrimaryKey val songId: String,
    val addedAtMs: Long
)

@Entity(tableName = "local_playlists")
data class LocalPlaylistEntity(
    @PrimaryKey val playlistId: String,
    val name: String,
    val coverImageUrl: String,
    val songIdsCsv: String,
    val createdAtMs: Long
)

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloaded_songs ORDER BY downloadedAtMs DESC")
    fun observeDownloads(): Flow<List<DownloadedSongEntity>>

    @Query("SELECT * FROM downloaded_songs WHERE songId = :songId LIMIT 1")
    suspend fun getById(songId: String): DownloadedSongEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadedSongEntity)

    @Query("DELETE FROM downloaded_songs WHERE songId = :songId")
    suspend fun deleteById(songId: String)

    @Query("DELETE FROM downloaded_songs")
    suspend fun deleteAll()
}

@Dao
interface CachedCatalogDao {
    @Query("SELECT * FROM cached_songs ORDER BY cachedAtMs DESC")
    fun observeCachedSongs(): Flow<List<CachedSongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(songs: List<CachedSongEntity>)
}

@Dao
interface FavouriteDao {
    @Query("SELECT songId FROM local_favourites")
    fun observeFavouriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LocalFavouriteEntity)

    @Query("DELETE FROM local_favourites WHERE songId = :songId")
    suspend fun delete(songId: String)
}

@Dao
interface LocalPlaylistDao {
    @Query("SELECT * FROM local_playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<LocalPlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LocalPlaylistEntity)

    @Query("DELETE FROM local_playlists WHERE playlistId = :playlistId")
    suspend fun delete(playlistId: String)
}

@Database(
    entities = [
        DownloadedSongEntity::class,
        CachedSongEntity::class,
        LocalFavouriteEntity::class,
        LocalPlaylistEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class OfflineDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun cachedCatalogDao(): CachedCatalogDao
    abstract fun favouriteDao(): FavouriteDao
    abstract fun localPlaylistDao(): LocalPlaylistDao

    companion object {
        @Volatile
        private var instance: OfflineDatabase? = null

        fun getInstance(context: Context): OfflineDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OfflineDatabase::class.java,
                    "resonance_offline.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}
