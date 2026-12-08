package com.rooznegar.app.data

import android.content.Context
import com.rooznegar.app.calendar.CalendarDate
import com.rooznegar.app.calendar.TripleCalendar
import com.rooznegar.app.model.*
import com.rooznegar.app.notifications.NotificationScheduler
import com.rooznegar.app.widget.RoozNegarWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class TaskRepository(private val context: Context) {

    private val dataFile = File(context.filesDir, "rooznegar_data.json")

    private val defaultLabels = listOf(
        TaskLabel("lbl_learning", "یادگیری", 0xFF2563EB),
        TaskLabel("lbl_health", "سلامت", 0xFF16A34A),
        TaskLabel("lbl_family", "خانواده", 0xFFDB2777),
        TaskLabel("lbl_work", "کار", 0xFFD97706),
        TaskLabel("lbl_personal", "شخصی", 0xFF7C3AED)
    )

    val builtInQuotes = listOf(
        "هر روز یک قدم کوچک، تو را به هدف‌های بزرگ می‌رساند.",
        "انضباط یعنی انجام کار درست، حتی وقتی حوصله نداری.",
        "امروز بهترین فرصت برای ساختن فردایی است که می‌خواهی.",
        "پیشرفت آهسته هم پیشرفت است؛ ادامه بده!",
        "کارهای کوچکِ منظم، نتایج بزرگ می‌سازند.",
        "تمرکز امروزت، آرامش فردایت را می‌سازد.",
        "شروع کردن سخت‌ترین بخش است؛ تو همین الان در مسیری.",
        "به خودت افتخار کن که برای رشدت وقت می‌گذاری.",
        "هر تیکِ امروز، یک پیروزی کوچک است.",
        "موفقیت حاصل عادت‌های روزانه است، نه تصمیم‌های ناگهانی."
    )

    private val _tasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val tasks: StateFlow<List<TaskItem>> = _tasks.asStateFlow()

    private val _labels = MutableStateFlow<List<TaskLabel>>(defaultLabels)
    val labels: StateFlow<List<TaskLabel>> = _labels.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    // dateKey -> (PrayerType -> PrayerEntry)
    private val _prayers = MutableStateFlow<Map<String, Map<PrayerType, PrayerEntry>>>(emptyMap())
    val prayers: StateFlow<Map<String, Map<PrayerType, PrayerEntry>>> = _prayers.asStateFlow()

    // Manual extra Qaza backlog per PrayerType
    private val _manualQaza = MutableStateFlow<Map<PrayerType, Int>>(emptyMap())
    val manualQaza: StateFlow<Map<PrayerType, Int>> = _manualQaza.asStateFlow()

    init {
        load()
    }

    fun allQuotes(): List<String> = (_settings.value.customQuotes + builtInQuotes).distinct()

    fun addOrUpdateTask(task: TaskItem) {
        val current = _tasks.value.toMutableList()
        val idx = current.indexOfFirst { it.id == task.id }
        if (idx >= 0) current[idx] = task else current.add(0, task)
        _tasks.value = current
        save()
        NotificationScheduler.rescheduleAll(context, current, _settings.value)
        RoozNegarWidgetProvider.refreshAll(context)
    }

    fun deleteTask(taskId: String) {
        _tasks.value = _tasks.value.filterNot { it.id == taskId }
        save()
        NotificationScheduler.cancelTaskAlarm(context, taskId)
        RoozNegarWidgetProvider.refreshAll(context)
    }

    fun setTaskStatus(taskId: String, dateKey: String, status: TaskStatus) {
        val current = _tasks.value.map { task ->
            if (task.id == taskId) {
                val updated = task.statusByDate.toMutableMap()
                if (status == TaskStatus.NONE) updated.remove(dateKey) else updated[dateKey] = status
                task.copy(statusByDate = updated)
            } else task
        }
        _tasks.value = current
        save()
        RoozNegarWidgetProvider.refreshAll(context)
    }

    fun toggleTaskDone(taskId: String, dateKey: String) {
        val task = _tasks.value.find { it.id == taskId } ?: return
        val next = if (task.statusOn(dateKey) == TaskStatus.DONE) TaskStatus.NONE else TaskStatus.DONE
        setTaskStatus(taskId, dateKey, next)
    }

    fun toggleTaskPartial(taskId: String, dateKey: String) {
        val task = _tasks.value.find { it.id == taskId } ?: return
        val next = if (task.statusOn(dateKey) == TaskStatus.PARTIAL) TaskStatus.NONE else TaskStatus.PARTIAL
        setTaskStatus(taskId, dateKey, next)
    }

    fun updatePrayer(dateKey: String, type: PrayerType, entry: PrayerEntry) {
        val all = _prayers.value.toMutableMap()
        val dayMap = (all[dateKey] ?: emptyMap()).toMutableMap()
        dayMap[type] = entry
        all[dateKey] = dayMap
        _prayers.value = all
        save()
    }

    fun adjustManualQaza(type: PrayerType, delta: Int) {
        val current = _manualQaza.value.toMutableMap()
        val updated = ((current[type] ?: 0) + delta).coerceAtLeast(0)
        current[type] = updated
        _manualQaza.value = current
        save()
    }

    fun totalQazaCount(type: PrayerType): Int {
        val fromDays = _prayers.value.values.count { day -> day[type]?.status == PrayerStatus.QAZA }
        return fromDays + (_manualQaza.value[type] ?: 0)
    }

    fun addLabel(name: String, colorHex: Long): TaskLabel {
        val newLabel = TaskLabel(name = name.trim(), colorHex = colorHex)
        _labels.value = _labels.value + newLabel
        save()
        return newLabel
    }

    fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
        save()
        NotificationScheduler.rescheduleAll(context, _tasks.value, newSettings)
    }

    fun addCustomQuote(quote: String) {
        val clean = quote.trim()
        if (clean.isEmpty()) return
        val s = _settings.value
        updateSettings(s.copy(customQuotes = listOf(clean) + s.customQuotes))
    }

    fun removeCustomQuote(quote: String) {
        val s = _settings.value
        updateSettings(s.copy(customQuotes = s.customQuotes.filterNot { it == quote }))
    }

    fun computeRoutineStreak(task: TaskItem, today: CalendarDate): Int {
        if (task.repeatType == RepeatType.NONE) return 0
        var streak = 0
        var jdn = TripleCalendar.jalaliToJdn(today.year, today.month, today.day)
        val start = CalendarDate.fromKey(task.startDateKey) ?: return 0
        val startJdn = TripleCalendar.jalaliToJdn(start.year, start.month, start.day)

        val todayDate = TripleCalendar.jdnToJalali(jdn)
        if (task.isDueOn(todayDate) && task.statusOn(todayDate.toKey()) != TaskStatus.DONE) {
            jdn -= 1
        }

        var guard = 0
        while (jdn >= startJdn && guard < 365) {
            val d = TripleCalendar.jdnToJalali(jdn)
            if (task.isDueOn(d)) {
                if (task.statusOn(d.toKey()) == TaskStatus.DONE) streak++ else break
            }
            jdn--
            guard++
        }
        return streak
    }

    private fun save() {
        try {
            val root = JSONObject()

            val labelsArr = JSONArray()
            for (lbl in _labels.value) {
                labelsArr.put(JSONObject().apply {
                    put("id", lbl.id)
                    put("name", lbl.name)
                    put("colorHex", lbl.colorHex)
                })
            }
            root.put("labels", labelsArr)

            val tasksArr = JSONArray()
            for (t in _tasks.value) {
                tasksArr.put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("note", t.note)
                    put("labelId", t.labelId ?: JSONObject.NULL)
                    put("startDateKey", t.startDateKey)
                    put("repeatType", t.repeatType.name)
                    put("repeatDaysOfWeek", JSONArray(t.repeatDaysOfWeek.toList()))
                    put("reminderEnabled", t.reminderEnabled)
                    put("reminderHour", t.reminderHour)
                    put("reminderMinute", t.reminderMinute)
                    val stObj = JSONObject()
                    t.statusByDate.forEach { (k, v) -> stObj.put(k, v.name) }
                    put("statusByDate", stObj)
                })
            }
            root.put("tasks", tasksArr)

            val prayersObj = JSONObject()
            _prayers.value.forEach { (dateKey, map) ->
                val dayObj = JSONObject()
                map.forEach { (pType, entry) ->
                    dayObj.put(pType.name, JSONObject().apply {
                        put("status", entry.status.name)
                        put("onTime", entry.onTime)
                        put("withPresence", entry.withPresence)
                    })
                }
                prayersObj.put(dateKey, dayObj)
            }
            root.put("prayers", prayersObj)

            val qazaObj = JSONObject()
            _manualQaza.value.forEach { (pType, count) -> qazaObj.put(pType.name, count) }
            root.put("manualQaza", qazaObj)

            val s = _settings.value
            root.put("settings", JSONObject().apply {
                put("taskNotificationsEnabled", s.taskNotificationsEnabled)
                put("motivationalEnabled", s.motivationalEnabled)
                put("motivationalHour", s.motivationalHour)
                put("motivationalMinute", s.motivationalMinute)
                put("hijriOffsetDays", s.hijriOffsetDays)
                put("customQuotes", JSONArray(s.customQuotes))
                put("themePalette", s.themePalette.name)
                put("darkMode", s.darkMode)
            })

            dataFile.writeText(root.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    private fun load() {
        if (!dataFile.exists()) return
        try {
            val root = JSONObject(dataFile.readText(Charsets.UTF_8))

            root.optJSONArray("labels")?.let { arr ->
                val list = mutableListOf<TaskLabel>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(TaskLabel(o.getString("id"), o.getString("name"), o.getLong("colorHex")))
                }
                if (list.isNotEmpty()) _labels.value = list
            }

            root.optJSONArray("tasks")?.let { arr ->
                val list = mutableListOf<TaskItem>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dowArr = o.optJSONArray("repeatDaysOfWeek")
                    val dowSet = mutableSetOf<Int>()
                    if (dowArr != null) {
                        for (j in 0 until dowArr.length()) dowSet.add(dowArr.getInt(j))
                    }
                    val stMap = mutableMapOf<String, TaskStatus>()
                    o.optJSONObject("statusByDate")?.let { stObj ->
                        val keys = stObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            try { stMap[k] = TaskStatus.valueOf(stObj.getString(k)) } catch (_: Exception) {}
                        }
                    }
                    // Backward compatibility with v1 completedDateKeys
                    o.optJSONArray("completedDateKeys")?.let { compArr ->
                        for (j in 0 until compArr.length()) stMap[compArr.getString(j)] = TaskStatus.DONE
                    }
                    val rep = try { RepeatType.valueOf(o.optString("repeatType", "NONE")) } catch (_: Exception) { RepeatType.NONE }
                    val lblId = if (o.isNull("labelId")) null else o.optString("labelId", "").takeIf { it.isNotBlank() }

                    list.add(
                        TaskItem(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            note = o.optString("note", ""),
                            labelId = lblId,
                            startDateKey = o.getString("startDateKey"),
                            repeatType = rep,
                            repeatDaysOfWeek = dowSet,
                            reminderEnabled = o.optBoolean("reminderEnabled", false),
                            reminderHour = o.optInt("reminderHour", 9),
                            reminderMinute = o.optInt("reminderMinute", 0),
                            statusByDate = stMap
                        )
                    )
                }
                _tasks.value = list
            }

            root.optJSONObject("prayers")?.let { pObj ->
                val all = mutableMapOf<String, Map<PrayerType, PrayerEntry>>()
                val dKeys = pObj.keys()
                while (dKeys.hasNext()) {
                    val dk = dKeys.next()
                    val dayObj = pObj.getJSONObject(dk)
                    val dayMap = mutableMapOf<PrayerType, PrayerEntry>()
                    PrayerType.entries.forEach { pt ->
                        dayObj.optJSONObject(pt.name)?.let { eo ->
                            val st = try { PrayerStatus.valueOf(eo.optString("status", "NONE")) } catch (_: Exception) { PrayerStatus.NONE }
                            dayMap[pt] = PrayerEntry(
                                status = st,
                                onTime = eo.optBoolean("onTime", false),
                                withPresence = eo.optBoolean("withPresence", false)
                            )
                        }
                    }
                    all[dk] = dayMap
                }
                _prayers.value = all
            }

            root.optJSONObject("manualQaza")?.let { qObj ->
                val qMap = mutableMapOf<PrayerType, Int>()
                PrayerType.entries.forEach { pt -> qMap[pt] = qObj.optInt(pt.name, 0) }
                _manualQaza.value = qMap
            }

            root.optJSONObject("settings")?.let { s ->
                val qArr = s.optJSONArray("customQuotes")
                val quotes = mutableListOf<String>()
                if (qArr != null) {
                    for (i in 0 until qArr.length()) quotes.add(qArr.getString(i))
                }
                val pal = try {
                    AppThemePalette.valueOf(s.optString("themePalette", "EMERALD"))
                } catch (_: Exception) { AppThemePalette.EMERALD }

                _settings.value = AppSettings(
                    taskNotificationsEnabled = s.optBoolean("taskNotificationsEnabled", true),
                    motivationalEnabled = s.optBoolean("motivationalEnabled", false),
                    motivationalHour = s.optInt("motivationalHour", 8),
                    motivationalMinute = s.optInt("motivationalMinute", 0),
                    hijriOffsetDays = s.optInt("hijriOffsetDays", 0),
                    customQuotes = quotes,
                    themePalette = pal,
                    darkMode = s.optBoolean("darkMode", false)
                )
            }
        } catch (_: Exception) {
        }
    }
}
