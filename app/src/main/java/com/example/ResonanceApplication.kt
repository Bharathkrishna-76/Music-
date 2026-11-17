package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

class ResonanceApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_cover_cache"))
                    .maxSizeBytes(100L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val releasesChannel = NotificationChannel(
                CHANNEL_NEW_RELEASES,
                "New Releases & Curated Playlists",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications when new original compositions or featured playlists are published."
            }
            val downloadsChannel = NotificationChannel(
                CHANNEL_DOWNLOADS,
                "Offline Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows download progress for offline music tracks."
            }
            manager.createNotificationChannel(releasesChannel)
            manager.createNotificationChannel(downloadsChannel)
        }
    }

    companion object {
        const val CHANNEL_NEW_RELEASES = "resonance_new_releases"
        const val CHANNEL_DOWNLOADS = "resonance_downloads"
    }
}
