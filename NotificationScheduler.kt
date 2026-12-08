package com.rooznegar.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.rooznegar.app.calendar.CalendarDate
import com.rooznegar.app.calendar.TripleCalendar
import com.rooznegar.app.model.AppSettings
import com.rooznegar.app.model.RepeatType
import com.rooznegar.app.model.TaskItem
import java.util.Calendar

object NotificationScheduler {
    const val CHANNEL_TASKS = "rooznegar_tasks"
    const val CHANNEL_MOTIVATIONAL = "rooznegar_motivational"

    const val EXTRA_TYPE = "extra_type"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val TYPE_TASK = "type_task"
    const val TYPE_MOTIVATIONAL = "type_motivational"

    private const val MOTIVATIONAL_REQ_CODE = 900001

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val taskChannel = NotificationChannel(
                CHANNEL_TASKS,
                "یادآور وظایف",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "اعلان‌های یادآوری وظایف و روتین‌ها"
            }
            val motChannel = NotificationChannel(
                CHANNEL_MOTIVATIONAL,
                "جملات انگیزشی روزانه",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "پیام‌های انگیزشی روزانه"
            }
            nm.createNotificationChannel(taskChannel)
            nm.createNotificationChannel(motChannel)
        }
    }

    fun rescheduleAll(context: Context, tasks: List<TaskItem>, settings: AppSettings) {
        ensureChannels(context)
        if (settings.taskNotificationsEnabled) {
            tasks.forEach { task ->
                if (task.reminderEnabled) {
                    scheduleNextTaskAlarm(context, task)
                } else {
                    cancelTaskAlarm(context, task.id)
                }
            }
        } else {
            tasks.forEach { cancelTaskAlarm(context, it.id) }
        }

        if (settings.motivationalEnabled) {
            scheduleMotivationalAlarm(context, settings.motivationalHour, settings.motivationalMinute)
        } else {
            cancelMotivationalAlarm(context)
        }
    }

    fun scheduleNextTaskAlarm(context: Context, task: TaskItem) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerMillis = computeNextTriggerMillis(task) ?: return

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_TASK)
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TASK_TITLE, task.title)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            task.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setSafeAlarm(alarmManager, triggerMillis, pi)
    }

    fun cancelTaskAlarm(context: Context, taskId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    fun scheduleMotivationalAlarm(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_MOTIVATIONAL)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            MOTIVATIONAL_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setSafeAlarm(alarmManager, cal.timeInMillis, pi)
    }

    fun cancelMotivationalAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            MOTIVATIONAL_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    private fun setSafeAlarm(alarmManager: AlarmManager, triggerAtMillis: Long, pi: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun computeNextTriggerMillis(task: TaskItem): Long? {
        val now = Calendar.getInstance()
        val today = TripleCalendar.todayJalali()
        var jdn = TripleCalendar.jalaliToJdn(today.year, today.month, today.day)

        val start = CalendarDate.fromKey(task.startDateKey) ?: return null
        val startJdn = TripleCalendar.jalaliToJdn(start.year, start.month, start.day)
        if (jdn < startJdn) jdn = startJdn

        for (offset in 0..60) {
            val candidateDate = TripleCalendar.jdnToJalali(jdn + offset)
            if (task.isDueOn(candidateDate)) {
                val greg = TripleCalendar.jdnToGregorian(jdn + offset)
                val cal = Calendar.getInstance().apply {
                    set(greg.year, greg.month - 1, greg.day, task.reminderHour, task.reminderMinute, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (cal.timeInMillis > now.timeInMillis) {
                    return cal.timeInMillis
                }
                if (task.repeatType == RepeatType.NONE) return null
            }
        }
        return null
    }
}
