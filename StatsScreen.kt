package com.rooznegar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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

@Composable
fun StatsScreen(
    today: CalendarDate,
    tasks: List<TaskItem>,
    labels: List<TaskLabel>,
    prayers: Map<String, Map<PrayerType, PrayerEntry>>,
    totalQazaForType: (PrayerType) -> Int,
    onAdjustManualQaza: (PrayerType, Int) -> Unit,
    computeStreak: (TaskItem) -> Int
) {
    val todayJdn = TripleCalendar.jalaliToJdn(today.year, today.month, today.day)

    fun periodStats(days: Int): Triple<Int, Int, Int> {
        var total = 0
        var done = 0
        var partial = 0
        for (i in 0 until days) {
            val d = TripleCalendar.jdnToJalali(todayJdn - i)
            val key = d.toKey()
            val due = tasks.filter { it.isDueOn(d) }
            total += due.size
            done += due.count { it.statusOn(key) == TaskStatus.DONE }
            partial += due.count { it.statusOn(key) == TaskStatus.PARTIAL }
        }
        return Triple(done, partial, total)
    }

    val (todayDone, todayPartial, todayTotal) = periodStats(1)
    val (weekDone, weekPartial, weekTotal) = periodStats(7)
    val (monthDone, monthPartial, monthTotal) = periodStats(30)

    // Prayer stats (30 days)
    var totalPerformed = 0
    var totalOnTime = 0
    var totalWithPresence = 0
    for (i in 0 until 30) {
        val key = TripleCalendar.jdnToJalali(todayJdn - i).toKey()
        val dayMap = prayers[key] ?: continue
        dayMap.values.forEach { e ->
            if (e.status == PrayerStatus.PERFORMED) {
                totalPerformed++
                if (e.onTime) totalOnTime++
                if (e.withPresence) totalWithPresence++
            }
        }
    }

    val routines = tasks.filter { it.repeatType != RepeatType.NONE }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 28.dp)
    ) {
        item { Text("آمار پیشرفت", style = MaterialTheme.typography.headlineMedium) }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatSummaryCard("امروز", todayDone, todayPartial, todayTotal, Modifier.weight(1f))
                StatSummaryCard("۷ روز", weekDone, weekPartial, weekTotal, Modifier.weight(1f))
                StatSummaryCard("۳۰ روز", monthDone, monthPartial, monthTotal, Modifier.weight(1f))
            }
        }

        // Prayer Stats & Qaza Section
        item {
            Text("آمار نماز و قضا (۳۰ روز اخیر)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val onTimePct = if (totalPerformed == 0) 0 else (totalOnTime * 100) / totalPerformed
                    val presPct = if (totalPerformed == 0) 0 else (totalWithPresence * 100) / totalPerformed
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("نمازهای خوانده‌شده: ${TripleCalendar.toPersianDigits(totalPerformed)}", style = MaterialTheme.typography.bodyMedium)
                        Text("اول وقت: ${TripleCalendar.toPersianDigits(onTimePct)}٪", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Text("حضور قلب: ${TripleCalendar.toPersianDigits(presPct)}٪", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Text("تعداد و نوع نمازهای قضا:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                    PrayerType.entries.forEach { pt ->
                        val qCount = totalQazaForType(pt)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("نماز ${pt.labelFa}", style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onAdjustManualQaza(pt, -1) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(28.dp)
                                ) { Text("-") }
                                Text(
                                    text = "${TripleCalendar.toPersianDigits(qCount)} قضا",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (qCount > 0) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary
                                )
                                OutlinedButton(
                                    onClick = { onAdjustManualQaza(pt, 1) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(28.dp)
                                ) { Text("+") }
                            }
                        }
                    }
                }
            }
        }

        item { Text("پیشرفت بر اساس لیبل (۳۰ روز اخیر)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }

        items(labels) { lbl ->
            var lTotal = 0
            var lDone = 0
            for (i in 0 until 30) {
                val d = TripleCalendar.jdnToJalali(todayJdn - i)
                val key = d.toKey()
                val due = tasks.filter { it.labelId == lbl.id && it.isDueOn(d) }
                lTotal += due.size
                lDone += due.count { it.statusOn(key) == TaskStatus.DONE }
            }
            val pct = if (lTotal == 0) 0 else (lDone * 100) / lTotal
            val progress = if (lTotal == 0) 0f else lDone.toFloat() / lTotal

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(lbl.colorHex)))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(lbl.name, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "${TripleCalendar.toPersianDigits(pct)}٪ (${TripleCalendar.toPersianDigits(lDone)}/${TripleCalendar.toPersianDigits(lTotal)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        color = Color(lbl.colorHex),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        if (routines.isNotEmpty()) {
            item { Text("استمرار روتین‌ها (Streak)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(routines) { r ->
                val streak = computeStreak(r)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.title, style = MaterialTheme.typography.titleMedium)
                            Text(r.repeatType.labelFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${TripleCalendar.toPersianDigits(streak)} روز پیاپی",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSummaryCard(title: String, done: Int, partial: Int, total: Int, modifier: Modifier = Modifier) {
    val pct = if (total == 0) 0 else (done * 100) / total
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${TripleCalendar.toPersianDigits(pct)}٪",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${TripleCalendar.toPersianDigits(done)} کامل • ${TripleCalendar.toPersianDigits(partial)} ناقص",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
