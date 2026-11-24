package com.example.service

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ResonanceApplication
import java.util.concurrent.atomic.AtomicInteger

object ReleaseNotificationHelper {

    private val nextNotificationId = AtomicInteger(2100)

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun notifyNewRelease(
        context: Context,
        title: String,
        body: String,
        songId: String? = null,
        notificationId: Int = nextNotificationId.incrementAndGet()
    ) {
        if (!hasNotificationPermission(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!songId.isNullOrBlank()) {
                action = Intent.ACTION_VIEW
                data = Uri.parse("resonance://song/$songId")
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, ResonanceApplication.CHANNEL_NEW_REASES_SAFE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun notifyGroupUpload(
        context: Context,
        groupLabel: String,
        trackCount: Int
    ) {
        if (trackCount <= 0) return
        val plural = if (trackCount == 1) "track" else "tracks"
        notifyNewRelease(
            context = context,
            title = "New Collection Dropped",
            body = "$trackCount new $plural added to $groupLabel — tap to listen now."
        )
    }

    fun notifyDownloadCompleted(
        context: Context,
        songTitle: String,
        artistName: String
    ) {
        if (!hasNotificationPermission(context)) return
        val id = nextNotificationId.incrementAndGet()
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, ResonanceApplication.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Saved for Offline Listening")
            .setContentText("$songTitle • $artistName")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }

    fun sendTestNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        notifyNewRelease(
            context = context,
            title = "Resonance Release Alerts Active",
            body = "You'll receive instant notifications whenever new original tracks, albums, or collections drop."
        )
        return true
    }

    private val ResonanceApplication.Companion.CHANNEL_NEW_REASES_SAFE: String
        get() = CHANNEL_NEW_RELEASES
}
