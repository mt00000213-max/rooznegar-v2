package com.rooznegar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Settings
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
import com.rooznegar.app.model.*
import com.rooznegar.app.ui.components.LabelFilterRow
import com.rooznegar.app.ui.components.TaskCard

@Composable
fun TodayScreen(
    today: CalendarDate,
    hijriOffsetDays: Int,
    tasks: List<TaskItem>,
    labels: List<TaskLabel>,
    todayPrayers: Map<PrayerType, PrayerEntry>,
    onUpdatePrayer: (PrayerType, PrayerEntry) -> Unit,
    onToggleDone: (String, String) -> Unit,
    onTogglePartial: (String, String) -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedLabelId by remember { mutableStateOf<String?>(null) }
    var prayersExpanded by remember { mutableStateOf(true) }

    val todayKey = today.toKey()
    val triple = TripleCalendar.getTripleInfo(today, hijriOffsetDays)

    val dueToday = tasks.filter { it.isDueOn(today) }
    val filtered = if (selectedLabelId == null) dueToday else dueToday.filter { it.labelId == selectedLabelId }
    val sorted = filtered.sortedBy { it.statusOn(todayKey) == TaskStatus.DONE }

    val completedCount = dueToday.count { it.statusOn(todayKey) == TaskStatus.DONE }
    val totalCount = dueToday.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp)
    ) {
        // Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${TripleCalendar.weekDaysFull[triple.dayOfWeekIndex]}، ${TripleCalendar.formatJalaliFull(triple.jalali)}",
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${TripleCalendar.formatGregorianFull(triple.gregorian)}  •  ${TripleCalendar.formatHijriFull(triple.hijri)}",
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "تنظیمات", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${TripleCalendar.toPersianDigits(completedCount)} از ${TripleCalendar.toPersianDigits(totalCount)} کار امروز انجام شده",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Daily 5 Prayers Card
        item {
            val performedCount = PrayerType.entries.count { todayPrayers[it]?.status == PrayerStatus.PERFORMED }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { prayersExpanded = !prayersExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("نمازهای پنج‌گانه امروز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${TripleCalendar.toPersianDigits(performedCount)} از ۵ نماز ثبت شده",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (prayersExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }

                    if (prayersExpanded) {
                        Spacer(modifier = Modifier.height(10.dp))
                        PrayerType.entries.forEach { pt ->
                            val entry = todayPrayers[pt] ?: PrayerEntry()
                            PrayerRow(
                                prayerType = pt,
                                entry = entry,
                                onUpdate = { onUpdatePrayer(pt, it) }
                            )
                            if (pt != PrayerType.ISHA) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }

        // Label filter
        item {
            LabelFilterRow(labels = labels, selectedLabelId = selectedLabelId, onSelect = { selectedLabelId = it })
        }

        if (sorted.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("برای امروز کاری ثبت نشده است", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            items(sorted, key = { it.id }) { task ->
                val lbl = task.labelId?.let { id -> labels.find { it.id == id } }
                TaskCard(
                    task = task,
                    label = lbl,
                    dateKey = todayKey,
                    onToggleDone = { onToggleDone(task.id, todayKey) },
                    onTogglePartial = { onTogglePartial(task.id, todayKey) },
                    onEdit = { onEditTask(task) },
                    onDelete = { onDeleteTask(task.id) }
                )
            }
        }
    }
}

@Composable
private fun PrayerRow(
    prayerType: PrayerType,
    entry: PrayerEntry,
    onUpdate: (PrayerEntry) -> Unit
) {
    val isPerformed = entry.status == PrayerStatus.PERFORMED
    val isQaza = entry.status == PrayerStatus.QAZA

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(prayerType.labelFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = isPerformed,
                    onClick = {
                        val next = if (isPerformed) PrayerStatus.NONE else PrayerStatus.PERFORMED
                        onUpdate(entry.copy(status = next))
                    },
                    label = { Text("خوانده شد", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = isQaza,
                    onClick = {
                        val next = if (isQaza) PrayerStatus.NONE else PrayerStatus.QAZA
                        onUpdate(entry.copy(status = next, onTime = false, withPresence = false))
                    },
                    label = { Text("قضا", fontSize = 11.sp) }
                )
            }
        }

        if (isPerformed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = entry.onTime,
                    onClick = { onUpdate(entry.copy(onTime = !entry.onTime)) },
                    label = { Text("اول وقت", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = entry.withPresence,
                    onClick = { onUpdate(entry.copy(withPresence = !entry.withPresence)) },
                    label = { Text("با حضور قلب", fontSize = 11.sp) }
                )
            }
        }
    }
}
