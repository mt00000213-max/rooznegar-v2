package com.rooznegar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rooznegar.app.calendar.CalendarDate
import com.rooznegar.app.calendar.TripleCalendar
import com.rooznegar.app.model.TaskItem
import com.rooznegar.app.model.TaskLabel
import com.rooznegar.app.model.TaskStatus
import com.rooznegar.app.ui.components.TaskCard

@Composable
fun CalendarScreen(
    today: CalendarDate,
    selectedDate: CalendarDate,
    hijriOffsetDays: Int,
    tasks: List<TaskItem>,
    labels: List<TaskLabel>,
    onSelectDate: (CalendarDate) -> Unit,
    onToggleDone: (String, String) -> Unit,
    onTogglePartial: (String, String) -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var displayYear by remember(selectedDate) { mutableIntStateOf(selectedDate.year) }
    var displayMonth by remember(selectedDate) { mutableIntStateOf(selectedDate.month) }

    val daysInMonth = TripleCalendar.jalaliMonthLength(displayYear, displayMonth)
    val firstDayDow = TripleCalendar.getTripleInfo(CalendarDate(displayYear, displayMonth, 1), hijriOffsetDays).dayOfWeekIndex
    val selectedTriple = TripleCalendar.getTripleInfo(selectedDate, hijriOffsetDays)
    val selectedKey = selectedDate.toKey()
    val dayTasks = tasks.filter { it.isDueOn(selectedDate) }.sortedBy { it.statusOn(selectedKey) == TaskStatus.DONE }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (displayMonth == 1) { displayMonth = 12; displayYear -= 1 } else displayMonth -= 1
            }) { Icon(Icons.Default.ChevronRight, contentDescription = "ماه قبل") }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${TripleCalendar.jalaliMonths[displayMonth - 1]} ${TripleCalendar.toPersianDigits(displayYear)}",
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(
                    onClick = {
                        displayYear = today.year
                        displayMonth = today.month
                        onSelectDate(today)
                    },
                    contentPadding = PaddingValues(0.dp)
                ) { Text("برو به امروز", style = MaterialTheme.typography.labelMedium) }
            }

            IconButton(onClick = {
                if (displayMonth == 12) { displayMonth = 1; displayYear += 1 } else displayMonth += 1
            }) { Icon(Icons.Default.ChevronLeft, contentDescription = "ماه بعد") }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            TripleCalendar.weekDaysShort.forEach { w ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(w, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        val totalCells = firstDayDow + daysInMonth
        val rows = (totalCells + 6) / 7

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - firstDayDow + 1
                        if (dayNum in 1..daysInMonth) {
                            val cellDate = CalendarDate(displayYear, displayMonth, dayNum)
                            val cellTriple = TripleCalendar.getTripleInfo(cellDate, hijriOffsetDays)
                            val isSelected = cellDate == selectedDate
                            val isToday = cellDate == today
                            val hasTasks = tasks.any { it.isDueOn(cellDate) }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                    )
                                    .border(
                                        width = if (isToday && !isSelected) 1.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectDate(cellDate) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = TripleCalendar.toPersianDigits(dayNum),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${cellTriple.gregorian.day}/${TripleCalendar.toPersianDigits(cellTriple.hijri.day)}",
                                        fontSize = 8.sp,
                                        color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (hasTasks) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(50.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = "${TripleCalendar.weekDaysFull[selectedTriple.dayOfWeekIndex]}، ${TripleCalendar.formatJalaliFull(selectedTriple.jalali)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "میلادی: ${TripleCalendar.formatGregorianFull(selectedTriple.gregorian)}   |   قمری: ${TripleCalendar.formatHijriFull(selectedTriple.hijri)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (dayTasks.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("وظیفه‌ای برای این روز ثبت نشده است", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(dayTasks, key = { it.id }) { task ->
                    val lbl = task.labelId?.let { id -> labels.find { it.id == id } }
                    TaskCard(
                        task = task,
                        label = lbl,
                        dateKey = selectedKey,
                        onToggleDone = { onToggleDone(task.id, selectedKey) },
                        onTogglePartial = { onTogglePartial(task.id, selectedKey) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }
        }
    }
}
