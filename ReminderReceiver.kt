package com.rooznegar.app.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.rooznegar.app.MainActivity
import com.rooznegar.app.R
import com.rooznegar.app.data.TaskRepository

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationScheduler.ensureChannels(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val type = intent.getStringExtra(NotificationScheduler.EXTRA_TYPE) ?: return
        val repo = TaskRepository(context)
        val settings = repo.settings.value

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context, 0, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nm = NotificationManagerCompat.from(context)

        if (type == NotificationScheduler.TYPE_TASK && settings.taskNotificationsEnabled) {
            val taskId = intent.getStringExtra(NotificationScheduler.EXTRA_TASK_ID) ?: return
            val title = intent.getStringExtra(NotificationScheduler.EXTRA_TASK_TITLE) ?: "یادآور وظیفه"

            val notification = NotificationCompat.Builder(context, NotificationScheduler.CHANNEL_TASKS)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("یادآور روزنگار")
                .setContentText(title)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPi)
                .build()

            nm.notify(taskId.hashCode(), notification)

            repo.tasks.value.find { it.id == taskId }?.let {
                if (it.reminderEnabled) NotificationScheduler.scheduleNextTaskAlarm(context, it)
            }
        } else if (type == NotificationScheduler.TYPE_MOTIVATIONAL && settings.motivationalEnabled) {
            val quotes = repo.allQuotes()
            val quote = if (quotes.isNotEmpty()) quotes.random() else "امروز روز توست!"

            val notification = NotificationCompat.Builder(context, NotificationScheduler.CHANNEL_MOTIVATIONAL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("انگیزه امروز")
                .setContentText(quote)
                .setStyle(NotificationCompat.BigTextStyle().bigText(quote))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(contentPi)
                .build()

            nm.notify(888111, notification)
            NotificationScheduler.scheduleMotivationalAlarm(
                context, settings.motivationalHour, settings.motivationalMinute
            )
        }
    }
}
