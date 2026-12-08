package com.rooznegar.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rooznegar.app.calendar.TripleCalendar
import com.rooznegar.app.model.RepeatType
import com.rooznegar.app.model.TaskItem
import com.rooznegar.app.model.TaskLabel
import com.rooznegar.app.model.TaskStatus

@Composable
fun TaskCard(
    task: TaskItem,
    label: TaskLabel?,
    dateKey: String,
    onToggleDone: () -> Unit,
    onTogglePartial: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val status = task.statusOn(dateKey)
    val isDone = status == TaskStatus.DONE
    val isPartial = status == TaskStatus.PARTIAL
    val labelColor = Color(label?.colorHex ?: 0xFF64748B)

    val checkBg by animateColorAsState(
        targetValue = when (status) {
            TaskStatus.DONE -> MaterialTheme.colorScheme.primary
            TaskStatus.PARTIAL -> Color(0xFFD97706)
            TaskStatus.NONE -> Color.Transparent
        },
        label = "checkBg"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleDone() },
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(checkBg)
                    .border(
                        width = if (status == TaskStatus.NONE) 1.5.dp else 0.dp,
                        color = if (status == TaskStatus.NONE) MaterialTheme.colorScheme.onSurfaceVariant else Color.Transparent,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                } else if (isPartial) {
                    Icon(Icons.Default.HorizontalRule, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (task.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = task.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isPartial) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFD97706).copy(alpha = 0.14f))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "انجام ناقص",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD97706),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (label != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(labelColor.copy(alpha = 0.12f))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = label.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = labelColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (task.repeatType != RepeatType.NONE) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(task.repeatType.labelFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    if (task.reminderEnabled) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsNone, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            val timeStr = "%02d:%02d".format(task.reminderHour, task.reminderMinute)
                            Text(TripleCalendar.toPersianDigits(timeStr), style = MaterialTheme.typography.labelSmall, color = Color(0xFFD97706))
                        }
                    }
                }
            }

            // Quick Partial Button
            TextButton(
                onClick = onTogglePartial,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Text(
                    text = if (isPartial) "کامل؟" else "ناقص",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD97706)
                )
            }

            IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = Color(0xFFEF4444).copy(alpha = 0.8f), modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
fun LabelFilterRow(
    labels: List<TaskLabel>,
    selectedLabelId: String?,
    onSelect: (String?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedLabelId == null,
            onClick = { onSelect(null) },
            shape = RoundedCornerShape(20.dp),
            label = { Text("همه", style = MaterialTheme.typography.labelMedium) }
        )
        labels.forEach { lbl ->
            FilterChip(
                selected = selectedLabelId == lbl.id,
                onClick = { onSelect(if (selectedLabelId == lbl.id) null else lbl.id) },
                shape = RoundedCornerShape(20.dp),
                label = { Text(lbl.name, style = MaterialTheme.typography.labelMedium) },
                leadingIcon = {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(lbl.colorHex)))
                }
            )
        }
    }
}
