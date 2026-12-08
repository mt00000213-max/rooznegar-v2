package com.rooznegar.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.rooznegar.app.calendar.CalendarDate
import com.rooznegar.app.calendar.TripleCalendar
import com.rooznegar.app.data.TaskRepository
import com.rooznegar.app.model.TaskItem
import com.rooznegar.app.notifications.NotificationScheduler
import com.rooznegar.app.ui.components.AddEditTaskDialog
import com.rooznegar.app.ui.components.SettingsDialog
import com.rooznegar.app.ui.screens.CalendarScreen
import com.rooznegar.app.ui.screens.StatsScreen
import com.rooznegar.app.ui.screens.TodayScreen
import com.rooznegar.app.ui.theme.RoozNegarTheme
import com.rooznegar.app.widget.RoozNegarWidgetProvider

class MainActivity : ComponentActivity() {
    private var widgetAddDateState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetAddDateState = intent?.getStringExtra(RoozNegarWidgetProvider.EXTRA_OPEN_ADD_DATE)

        val repository = TaskRepository(applicationContext)
        NotificationScheduler.rescheduleAll(
            applicationContext,
            repository.tasks.value,
            repository.settings.value
        )

        setContent {
            val settings by repository.settings.collectAsState()
            RoozNegarTheme(palette = settings.themePalette, darkMode = settings.darkMode) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    RoozNegarApp(
                        repository = repository,
                        widgetAddDateKey = widgetAddDateState,
                        onConsumeWidgetAdd = { widgetAddDateState = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        widgetAddDateState = intent.getStringExtra(RoozNegarWidgetProvider.EXTRA_OPEN_ADD_DATE)
    }
}

@Composable
fun RoozNegarApp(
    repository: TaskRepository,
    widgetAddDateKey: String?,
    onConsumeWidgetAdd: () -> Unit
) {
    val context = LocalContext.current
    val tasks by repository.tasks.collectAsState()
    val labels by repository.labels.collectAsState()
    val settings by repository.settings.collectAsState()
    val prayers by repository.prayers.collectAsState()

    val today = remember { TripleCalendar.todayJalali() }
    var currentTab by remember { mutableIntStateOf(0) }
    var selectedCalendarDate by remember { mutableStateOf(today) }

    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var dialogTargetDate by remember { mutableStateOf(today) }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(widgetAddDateKey) {
        if (widgetAddDateKey != null) {
            val d = CalendarDate.fromKey(widgetAddDateKey) ?: today
            editingTask = null
            dialogTargetDate = d
            showTaskDialog = true
            onConsumeWidgetAdd()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Scaffold(
        floatingActionButton = {
            if (currentTab == 0 || currentTab == 1) {
                FloatingActionButton(
                    onClick = {
                        editingTask = null
                        dialogTargetDate = if (currentTab == 0) today else selectedCalendarDate
                        showTaskDialog = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "افزودن کار")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.Today, contentDescription = null) },
                    label = { Text("امروز") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    label = { Text("تقویم") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    label = { Text("آمار") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                0 -> TodayScreen(
                    today = today,
                    hijriOffsetDays = settings.hijriOffsetDays,
                    tasks = tasks,
                    labels = labels,
                    todayPrayers = prayers[today.toKey()] ?: emptyMap(),
                    onUpdatePrayer = { pt, entry -> repository.updatePrayer(today.toKey(), pt, entry) },
                    onToggleDone = { id, key -> repository.toggleTaskDone(id, key) },
                    onTogglePartial = { id, key -> repository.toggleTaskPartial(id, key) },
                    onEditTask = { task ->
                        editingTask = task
                        dialogTargetDate = CalendarDate.fromKey(task.startDateKey) ?: today
                        showTaskDialog = true
                    },
                    onDeleteTask = { id -> repository.deleteTask(id) },
                    onOpenSettings = { showSettings = true }
                )
                1 -> CalendarScreen(
                    today = today,
                    selectedDate = selectedCalendarDate,
                    hijriOffsetDays = settings.hijriOffsetDays,
                    tasks = tasks,
                    labels = labels,
                    onSelectDate = { selectedCalendarDate = it },
                    onToggleDone = { id, key -> repository.toggleTaskDone(id, key) },
                    onTogglePartial = { id, key -> repository.toggleTaskPartial(id, key) },
                    onEditTask = { task ->
                        editingTask = task
                        dialogTargetDate = CalendarDate.fromKey(task.startDateKey) ?: selectedCalendarDate
                        showTaskDialog = true
                    },
                    onDeleteTask = { id -> repository.deleteTask(id) }
                )
                2 -> StatsScreen(
                    today = today,
                    tasks = tasks,
                    labels = labels,
                    prayers = prayers,
                    totalQazaForType = { pt -> repository.totalQazaCount(pt) },
                    onAdjustManualQaza = { pt, delta -> repository.adjustManualQaza(pt, delta) },
                    computeStreak = { task -> repository.computeRoutineStreak(task, today) }
                )
            }
        }
    }

    if (showTaskDialog) {
        AddEditTaskDialog(
            initialDate = dialogTargetDate,
            existingTask = editingTask,
            labels = labels,
            onCreateLabel = { name, color -> repository.addLabel(name, color) },
            onDismiss = { showTaskDialog = false },
            onSave = { task ->
                repository.addOrUpdateTask(task)
                showTaskDialog = false
            }
        )
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onUpdateSettings = { repository.updateSettings(it) },
            onAddQuote = { repository.addCustomQuote(it) },
            onRemoveQuote = { repository.removeCustomQuote(it) },
            onDismiss = { showSettings = false }
        )
    }
}
