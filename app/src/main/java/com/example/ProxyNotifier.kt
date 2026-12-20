package com.example

import android.Manifest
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

object ProxyNotifier {
  const val CHANNEL_ID = "proxy_status_channel"
  private const val CHANNEL_NAME = "Proxy Status"
  private const val CHANNEL_DESC = "Notifications when a proxy connects, fails, or rotates"
  private const val NOTIFICATION_ID_STATUS = 4101

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          CHANNEL_NAME,
          NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
          description = CHANNEL_DESC
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun notifyConnected(context: Context, endpoint: String, rotated: Boolean = false) {
    val title = if (rotated) "Proxy Rotated" else "Proxy Connected"
    val body = "Connected to $endpoint"
    postNotification(context, title, body)
  }

  fun notifyFailed(context: Context, endpoint: String, reason: String) {
    val cleanEndpoint = endpoint.ifBlank { "Proxy" }
    val cleanReason = reason.ifBlank { "Connection failed" }
    postNotification(context, "Proxy Failed", "$cleanEndpoint • $cleanReason")
  }

  fun notifyFallbackToDevice(context: Context, reason: String) {
    postNotification(
      context,
      "Using Phone Network",
      reason.ifBlank { "Proxy disabled • Switched to device connection" }
    )
  }

  private fun postNotification(context: Context, title: String, message: String) {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return

    try {
      val launchIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      val pendingIntent = PendingIntent.getActivity(context, 0, launchIntent, pendingFlags)

      val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_STATUS, notification)
    } catch (_: Throwable) {
      // Ignore notification delivery errors on restricted environments
    }
  }
}
