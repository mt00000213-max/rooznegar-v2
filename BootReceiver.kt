package com.rooznegar.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rooznegar.app.data.TaskRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val repo = TaskRepository(context)
            NotificationScheduler.rescheduleAll(context, repo.tasks.value, repo.settings.value)
        }
    }
}
