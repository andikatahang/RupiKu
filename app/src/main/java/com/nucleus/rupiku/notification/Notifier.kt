package com.nucleus.rupiku.notification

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
import com.nucleus.rupiku.MainActivity
import com.nucleus.rupiku.R

enum class NotificationTopic(val channelId: String, val label: String) {
    BUDGET("budget", "Peringatan bajet"),
    REMINDER("reminder", "Pengingat streak"),
}

/** Sebelum Android 13 izin ini tidak ada, jadi hanya toggle notifikasi yang dicek. */
fun notificationsAllowed(context: Context): Boolean {
    val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    return permitted && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

fun interface Notifier {
    /** False jika HP tidak mengizinkan, supaya pemanggil tidak menandainya terkirim. */
    fun send(topic: NotificationTopic, key: String, title: String, text: String): Boolean
}

class SystemNotifier(private val context: Context) : Notifier {
    override fun send(topic: NotificationTopic, key: String, title: String, text: String): Boolean {
        if (!notificationsAllowed(context)) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(topic.channelId, topic.label, NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, topic.channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(key, 0, notification)
        return true
    }
}
