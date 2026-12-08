package com.rooznegar.app.model

import com.rooznegar.app.calendar.CalendarDate
import com.rooznegar.app.calendar.TripleCalendar
import java.util.UUID

enum class RepeatType(val labelFa: String) {
    NONE("بدون تکرار"),
    DAILY("هر روز"),
    WEEKLY("روزهای هفته"),
    MONTHLY("ماهانه")
}

enum class TaskStatus(val labelFa: String) {
    NONE("انجام نشده"),
    PARTIAL("انجام ناقص"),
    DONE("انجام کامل")
}

enum class PrayerType(val labelFa: String) {
    FAJR("صبح"),
    DHUHR("ظهر"),
    ASR("عصر"),
    MAGHRIB("مغرب"),
    ISHA("عشا")
}

enum class PrayerStatus(val labelFa: String) {
    NONE("ثبت نشده"),
    PERFORMED("خوانده شد"),
    QAZA("قضا")
}

data class PrayerEntry(
    val status: PrayerStatus = PrayerStatus.NONE,
    val onTime: Boolean = false,
    val withPresence: Boolean = false
)

enum class AppThemePalette(val labelFa: String, val primaryHex: Long, val accentHex: Long) {
    EMERALD("زمردی", 0xFF0F766E, 0xFF14B8A6),
    INDIGO("نیلی شب", 0xFF4338CA, 0xFF6366F1),
    ROSE("رز مرجانی", 0xFFBE123C, 0xFFF43F5E),
    AMBER("کهربایی", 0xFFB45309, 0xFFF59E0B),
    SLATE("ذغالی مینیمال", 0xFF1E293B, 0xFF475569)
}

data class TaskLabel(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: Long
)

data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val note: String = "",
    val labelId: String? = null, // Optional label
    val startDateKey: String,
    val repeatType: RepeatType = RepeatType.NONE,
    val repeatDaysOfWeek: Set<Int> = emptySet(),
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val statusByDate: Map<String, TaskStatus> = emptyMap()
) {
    fun isDueOn(date: CalendarDate): Boolean {
        val key = date.toKey()
        val start = CalendarDate.fromKey(startDateKey) ?: return false
        val targetJdn = TripleCalendar.jalaliToJdn(date.year, date.month, date.day)
        val startJdn = TripleCalendar.jalaliToJdn(start.year, start.month, start.day)
        if (targetJdn < startJdn) return false

        return when (repeatType) {
            RepeatType.NONE -> key == startDateKey
            RepeatType.DAILY -> true
            RepeatType.WEEKLY -> {
                val dow = TripleCalendar.getTripleInfo(date).dayOfWeekIndex
                repeatDaysOfWeek.contains(dow)
            }
            RepeatType.MONTHLY -> date.day == start.day
        }
    }

    fun statusOn(dateKey: String): TaskStatus = statusByDate[dateKey] ?: TaskStatus.NONE
    fun isCompletedOn(dateKey: String): Boolean = statusOn(dateKey) == TaskStatus.DONE
}

data class AppSettings(
    val taskNotificationsEnabled: Boolean = true,
    val motivationalEnabled: Boolean = false,
    val motivationalHour: Int = 8,
    val motivationalMinute: Int = 0,
    val hijriOffsetDays: Int = 0,
    val customQuotes: List<String> = emptyList(),
    val themePalette: AppThemePalette = AppThemePalette.EMERALD,
    val darkMode: Boolean = false
)
