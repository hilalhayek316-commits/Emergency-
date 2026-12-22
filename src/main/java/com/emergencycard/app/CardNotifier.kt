package com.emergencycard.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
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

object CardNotifier {
    private const val CHANNEL = "card_v2"
    private const val NOTIFICATION_ID = 1

    val FIELDS = listOf(
        "name" to "Full name",
        "blood" to "Blood type",
        "allergies" to "Allergies",
        "meds" to "Medications",
        "conditions" to "Medical conditions",
        "contact" to "Emergency contact",
        "phone" to "Contact phone",
        "notes" to "Other notes"
    )

    fun prefs(c: Context) = c.getSharedPreferences("card", Context.MODE_PRIVATE)

    @SuppressLint("MissingPermission")
    fun show(c: Context) {
        val p = prefs(c)
        if (!p.getBoolean("enabled", true)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = c.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel("card")
        val channel = NotificationChannel(CHANNEL, "Emergency card", NotificationManager.IMPORTANCE_DEFAULT)
        channel.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        channel.setSound(null, null)
        channel.enableVibration(false)
        manager.createNotificationChannel(channel)

        val lines = FIELDS.mapNotNull { (key, label) ->
            p.getString(key, "")?.trim()?.takeIf { it.isNotEmpty() }?.let { "$label: $it" }
        }
        if (lines.isEmpty()) return

        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("EMERGENCY INFO")
            .setContentText(lines.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(c).notify(NOTIFICATION_ID, notification)
    }

    fun hide(c: Context) {
        NotificationManagerCompat.from(c).cancel(NOTIFICATION_ID)
    }
}
