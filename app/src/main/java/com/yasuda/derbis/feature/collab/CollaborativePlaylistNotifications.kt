package com.yasuda.derbis.feature.collab

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.yasuda.derbis.MainActivity
import com.yasuda.derbis.R

object CollaborativePlaylistNotifications {
    private const val CHANNEL_ID = "derbis_collab_playlists"
    private const val CHANNEL_NAME = "Collaborative Playlists"
    private const val BASE_NOTIFICATION_ID = 48_200

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when collaborators add tracks or play songs on shared playlists"
            setShowBadge(true)
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun notifyEvent(context: Context, event: CollabActivityEvent) {
        if (!canPostNotifications(context)) return
        createChannel(context)
        val title = when (event.type) {
            CollabActivityType.TrackAdded -> "Added to ${event.playlistName}"
            CollabActivityType.PlaybackStarted -> "Now playing · ${event.playlistName}"
            CollabActivityType.MemberJoined -> "New collaborator · ${event.playlistName}"
            CollabActivityType.MemberRemoved -> event.playlistName
        }
        val body = event.summaryText()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            event.playlistId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setContentIntent(pendingIntent)
            .build()
        val notificationId = BASE_NOTIFICATION_ID + (event.id.hashCode() and 0x7FFF)
        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notification) }
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
