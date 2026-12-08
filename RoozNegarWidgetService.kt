package com.rooznegar.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.rooznegar.app.R
import com.rooznegar.app.calendar.CalendarDate
import com.rooznegar.app.calendar.TripleCalendar
import com.rooznegar.app.data.TaskRepository
import com.rooznegar.app.model.TaskItem
import com.rooznegar.app.model.TaskStatus

class RoozNegarWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return RoozNegarRemoteViewsFactory(applicationContext)
    }
}

class RoozNegarRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var tasks: List<TaskItem> = emptyList()
    private var dateKey: String = TripleCalendar.todayJalali().toKey()

    override fun onCreate() {}

    override fun onDataSetChanged() {
        val prefs = context.getSharedPreferences(RoozNegarWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val today = TripleCalendar.todayJalali()
        dateKey = prefs.getString(RoozNegarWidgetProvider.KEY_SELECTED_DATE, today.toKey()) ?: today.toKey()
        val targetDate = CalendarDate.fromKey(dateKey) ?: today
        val repo = TaskRepository(context)
        tasks = repo.tasks.value
            .filter { it.isDueOn(targetDate) }
            .sortedBy { it.statusOn(dateKey) == TaskStatus.DONE }
    }

    override fun onDestroy() {}
    override fun getCount(): Int = tasks.size

    override fun getViewAt(position: Int): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_task_item)
        if (position >= tasks.size) return rv
        val task = tasks[position]
        val status = task.statusOn(dateKey)
        val isDone = status == TaskStatus.DONE
        val isPartial = status == TaskStatus.PARTIAL

        rv.setTextViewText(R.id.widget_item_title, task.title)
        if (isDone) {
            rv.setInt(R.id.widget_item_title, "setPaintFlags", Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG)
            rv.setTextColor(R.id.widget_item_title, Color.parseColor("#94A3B8"))
            rv.setTextViewText(R.id.widget_item_check, "✓")
            rv.setTextColor(R.id.widget_item_check, Color.parseColor("#0F766E"))
        } else if (isPartial) {
            rv.setInt(R.id.widget_item_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
            rv.setTextColor(R.id.widget_item_title, Color.parseColor("#B45309"))
            rv.setTextViewText(R.id.widget_item_check, "◐")
            rv.setTextColor(R.id.widget_item_check, Color.parseColor("#D97706"))
        } else {
            rv.setInt(R.id.widget_item_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
            rv.setTextColor(R.id.widget_item_title, Color.parseColor("#0F172A"))
            rv.setTextViewText(R.id.widget_item_check, "○")
            rv.setTextColor(R.id.widget_item_check, Color.parseColor("#64748B"))
        }

        val fillIn = Intent().apply {
            putExtra(RoozNegarWidgetProvider.EXTRA_TASK_ID, task.id)
            putExtra(RoozNegarWidgetProvider.EXTRA_DATE_KEY, dateKey)
        }
        rv.setOnClickFillInIntent(R.id.widget_item_root, fillIn)
        return rv
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
}
