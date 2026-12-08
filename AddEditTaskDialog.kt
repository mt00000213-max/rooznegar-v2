package com.rooznegar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.rooznegar.app.model.RepeatType
import com.rooznegar.app.model.TaskItem
import com.rooznegar.app.model.TaskLabel

@Composable
fun AddEditTaskDialog(
    initialDate: CalendarDate,
    existingTask: TaskItem?,
    labels: List<TaskLabel>,
    onCreateLabel: (String, Long) -> TaskLabel,
    onDismiss: () -> Unit,
    onSave: (TaskItem) -> Unit
) {
    var title by remember { mutableStateOf(existingTask?.title ?: "") }
    var note by remember { mutableStateOf(existingTask?.note ?: "") }
    var selectedLabelId by remember { mutableStateOf(existingTask?.labelId) } // Optional (null = بدون لیبل)
    var repeatType by remember { mutableStateOf(existingTask?.repeatType ?: RepeatType.NONE) }
    var selectedDays by remember {
        mutableStateOf(
            existingTask?.repeatDaysOfWeek?.takeIf { it.isNotEmpty() }
                ?: setOf(TripleCalendar.getTripleInfo(initialDate).dayOfWeekIndex)
        )
    }
    var reminderEnabled by remember { mutableStateOf(existingTask?.reminderEnabled ?: false) }
    var reminderHour by remember { mutableIntStateOf(existingTask?.reminderHour ?: 9) }
    var reminderMinute by remember { mutableIntStateOf(existingTask?.reminderMinute ?: 0) }

    var showNewLabelBox by remember { mutableStateOf(false) }
    var newLabelName by remember { mutableStateOf("") }
    val palette = listOf(0xFF2563EB, 0xFF16A34A, 0xFFDB2777, 0xFFD97706, 0xFF7C3AED, 0xFF0D9488)
    var newLabelColor by remember { mutableLongStateOf(palette[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingTask == null) "افزودن وظیفه جدید" else "ویرایش وظیفه",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "تاریخ شروع: ${TripleCalendar.formatJalaliFull(initialDate)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان کار") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("توضیحات (اختیاری)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("لیبل (اختیاری):", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    TextButton(onClick = { showNewLabelBox = !showNewLabelBox }) {
                        Text(if (showNewLabelBox) "بستن" else "+ لیبل جدید", fontSize = 12.sp)
                    }
                }

                if (showNewLabelBox) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newLabelName,
                            onValueChange = { newLabelName = it },
                            label = { Text("نام لیبل جدید") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            palette.forEach { c ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(c))
                                        .border(
                                            width = if (newLabelColor == c) 2.5.dp else 0.dp,
                                            color = Color.Black,
                                            shape = CircleShape
                                        )
                                        .clickable { newLabelColor = c }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (newLabelName.isNotBlank()) {
                                    val created = onCreateLabel(newLabelName, newLabelColor)
                                    selectedLabelId = created.id
                                    newLabelName = ""
                                    showNewLabelBox = false
                                }
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("ثبت لیبل")
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedLabelId == null,
                        onClick = { selectedLabelId = null },
                        label = { Text("بدون لیبل", fontSize = 12.sp) }
                    )
                    labels.forEach { lbl ->
                        FilterChip(
                            selected = selectedLabelId == lbl.id,
                            onClick = { selectedLabelId = lbl.id },
                            label = { Text(lbl.name, fontSize = 12.sp) },
                            leadingIcon = {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(lbl.colorHex)))
                            }
                        )
                    }
                }

                Text("تکرار (روتین):", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RepeatType.entries.forEach { rt ->
                        FilterChip(
                            selected = repeatType == rt,
                            onClick = { repeatType = rt },
                            label = { Text(rt.labelFa, fontSize = 12.sp) }
                        )
                    }
                }

                if (repeatType == RepeatType.WEEKLY) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TripleCalendar.weekDaysShort.forEachIndexed { idx, label ->
                            val isSel = selectedDays.contains(idx)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        selectedDays = if (isSel && selectedDays.size > 1) selectedDays - idx else selectedDays + idx
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("یادآور نوتیفیکیشن (اختیاری)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }

                if (reminderEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ساعت:", fontSize = 13.sp)
                        OutlinedButton(onClick = { reminderHour = (reminderHour + 1) % 24 }) {
                            Text(TripleCalendar.toPersianDigits("%02d".format(reminderHour)))
                        }
                        Text(":", fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { reminderMinute = (reminderMinute + 15) % 60 }) {
                            Text(TripleCalendar.toPersianDigits("%02d".format(reminderMinute)))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val item = (existingTask ?: TaskItem(
                            title = title.trim(),
                            labelId = selectedLabelId,
                            startDateKey = initialDate.toKey()
                        )).copy(
                            title = title.trim(),
                            note = note.trim(),
                            labelId = selectedLabelId,
                            repeatType = repeatType,
                            repeatDaysOfWeek = if (repeatType == RepeatType.WEEKLY) selectedDays else emptySet(),
                            reminderEnabled = reminderEnabled,
                            reminderHour = reminderHour,
                            reminderMinute = reminderMinute
                        )
                        onSave(item)
                    }
                }
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
