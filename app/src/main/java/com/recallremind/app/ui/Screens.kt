package com.recallremind.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.recallremind.app.data.ItemStatus
import com.recallremind.app.data.ItemType
import com.recallremind.app.data.ReminderItem
import com.recallremind.app.data.ReminderPreset
import com.recallremind.app.data.ReminderSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class AppTab(val label: String) {
    TODAY("Today"),
    UPCOMING("Schedule"),
    LIBRARY("All"),
    SETTINGS("Vivo & Setup")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecallRemindApp(
    viewModel: MainViewModel,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val items by viewModel.items.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var selectedTab by remember { mutableStateOf(AppTab.TODAY) }
    var showAddDialog by remember { mutableStateOf(false) }
    var reliability by remember { mutableStateOf(VivoReliabilityHelper.getStatus(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reliability = VivoReliabilityHelper.getStatus(context)
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "RecallRemind",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Next-Day & Next-Week Retention",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (!reliability.allCorePermissionsReady) {
                        AssistChip(
                            onClick = { selectedTab = AppTab.SETTINGS },
                            label = { Text("Setup") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == AppTab.TODAY,
                    onClick = { selectedTab = AppTab.TODAY },
                    icon = { Icon(Icons.Default.Today, contentDescription = null) },
                    label = { Text(AppTab.TODAY.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.UPCOMING,
                    onClick = { selectedTab = AppTab.UPCOMING },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    label = { Text(AppTab.UPCOMING.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.LIBRARY,
                    onClick = { selectedTab = AppTab.LIBRARY },
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    label = { Text(AppTab.LIBRARY.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.SETTINGS,
                    onClick = { selectedTab = AppTab.SETTINGS },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(AppTab.SETTINGS.label) }
                )
            }
        },
        floatingActionButton = {
            if (selectedTab != AppTab.SETTINGS) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add topic or work")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                AppTab.TODAY -> TodayScreen(
                    items = items,
                    settings = settings,
                    reliability = reliability,
                    onOpenSetup = { selectedTab = AppTab.SETTINGS },
                    onAddClick = { showAddDialog = true },
                    onTopicGotIt = viewModel::topicGotIt,
                    onTopicForgot = viewModel::topicForgot,
                    onMarkDone = viewModel::markDone,
                    onSnooze1h = viewModel::snoozeOneHour,
                    onSnoozeTomorrow = viewModel::snoozeTomorrow,
                    onDelete = viewModel::deleteItem
                )

                AppTab.UPCOMING -> UpcomingScreen(
                    items = items,
                    onTopicGotIt = viewModel::topicGotIt,
                    onTopicForgot = viewModel::topicForgot,
                    onMarkDone = viewModel::markDone,
                    onSnooze1h = viewModel::snoozeOneHour,
                    onSnoozeTomorrow = viewModel::snoozeTomorrow,
                    onDelete = viewModel::deleteItem
                )

                AppTab.LIBRARY -> LibraryScreen(
                    items = items,
                    onTopicGotIt = viewModel::topicGotIt,
                    onTopicForgot = viewModel::topicForgot,
                    onMarkDone = viewModel::markDone,
                    onSnooze1h = viewModel::snoozeOneHour,
                    onSnoozeTomorrow = viewModel::snoozeTomorrow,
                    onReactivate = viewModel::reactivate,
                    onDelete = viewModel::deleteItem
                )

                AppTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    reliability = reliability,
                    onToggleMorning = viewModel::setMorningBriefingEnabled,
                    onUpdateMorningTime = viewModel::setMorningTime,
                    onTogglePersistent = viewModel::setPersistentNotificationEnabled,
                    onUpdateDefaultReminderTime = viewModel::setDefaultReminderTime,
                    onTestBriefing = viewModel::testMorningBriefingAndPin,
                    onRequestNotificationPermission = onRequestNotificationPermission
                )
            }
        }
    }

    if (showAddDialog) {
        AddReminderDialog(
            defaultHour = settings.defaultReminderHour,
            defaultMinute = settings.defaultReminderMinute,
            onDismiss = { showAddDialog = false },
            onSave = { title, notes, type, preset, customAt ->
                viewModel.addItem(title, notes, type, preset, customAt)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun TodayScreen(
    items: List<ReminderItem>,
    settings: ReminderSettings,
    reliability: ReliabilityStatus,
    onOpenSetup: () -> Unit,
    onAddClick: () -> Unit,
    onTopicGotIt: (Long) -> Unit,
    onTopicForgot: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onSnooze1h: (Long) -> Unit,
    onSnoozeTomorrow: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val endOfToday = remember(items) { endOfDayMillis(0) }
    val active = items.filter { it.status == ItemStatus.ACTIVE }
    val dueToday = active.filter { it.nextTriggerAt <= endOfToday }.sortedBy { it.nextTriggerAt }
    val upcomingCount = active.size - dueToday.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!reliability.allCorePermissionsReady) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (reliability.isVivoOrIqoo) {
                                "Vivo Background Guard Recommended"
                            } else {
                                "Finish Alarm & Battery Setup"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Enable notifications, exact alarms, and unrestricted battery so your phone never misses a morning briefing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onOpenSetup) {
                            Text("Open Vivo Setup")
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Today's Briefing",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = buildString {
                                    append(if (settings.morningBriefingEnabled) "Daily at ${formatTime(settings.morningHour, settings.morningMinute)}" else "Morning Briefing Off")
                                    append(" • ")
                                    append(if (settings.persistentNotificationEnabled) "Pinned Bar On" else "Pinned Bar Off")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        StatPill("${dueToday.size}", "Due Today")
                        StatPill("$upcomingCount", "Tomorrow & Week")
                        StatPill("${items.count { it.status == ItemStatus.COMPLETED }}", "Completed")
                    }
                }
            }
        }

        if (dueToday.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Nothing due right now",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap + to save a topic or work item. We'll remind you tomorrow (+1d) and next week (+7d).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onAddClick) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Topic or Work")
                        }
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "Due Today (${dueToday.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(dueToday, key = { it.id }) { item ->
                ReminderCard(
                    item = item,
                    onTopicGotIt = { onTopicGotIt(item.id) },
                    onTopicForgot = { onTopicForgot(item.id) },
                    onMarkDone = { onMarkDone(item.id) },
                    onSnooze1h = { onSnooze1h(item.id) },
                    onSnoozeTomorrow = { onSnoozeTomorrow(item.id) },
                    onReactivate = null,
                    onDelete = { onDelete(item.id) }
                )
            }
        }

        item { Spacer(Modifier.height(64.dp)) }
    }
}

@Composable
private fun UpcomingScreen(
    items: List<ReminderItem>,
    onTopicGotIt: (Long) -> Unit,
    onTopicForgot: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onSnooze1h: (Long) -> Unit,
    onSnoozeTomorrow: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val endOfToday = endOfDayMillis(0)
    val endOfTomorrow = endOfDayMillis(1)
    val endOfWeek = endOfDayMillis(7)

    val active = items.filter { it.status == ItemStatus.ACTIVE }.sortedBy { it.nextTriggerAt }
    val tomorrow = active.filter { it.nextTriggerAt in (endOfToday + 1)..endOfTomorrow }
    val thisWeek = active.filter { it.nextTriggerAt in (endOfTomorrow + 1)..endOfWeek }
    val later = active.filter { it.nextTriggerAt > endOfWeek }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (tomorrow.isEmpty() && thisWeek.isEmpty() && later.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No upcoming reminders yet",
                    subtitle = "Add any study topic or task with +1d & +7d preset to see your future schedule here."
                )
            }
        }

        if (tomorrow.isNotEmpty()) {
            item { SectionHeader("Tomorrow (Next Day)", tomorrow.size) }
            items(tomorrow, key = { it.id }) { item ->
                ReminderCard(
                    item = item,
                    onTopicGotIt = { onTopicGotIt(item.id) },
                    onTopicForgot = { onTopicForgot(item.id) },
                    onMarkDone = { onMarkDone(item.id) },
                    onSnooze1h = { onSnooze1h(item.id) },
                    onSnoozeTomorrow = { onSnoozeTomorrow(item.id) },
                    onReactivate = null,
                    onDelete = { onDelete(item.id) }
                )
            }
        }

        if (thisWeek.isNotEmpty()) {
            item { SectionHeader("Within 7 Days (Next Week)", thisWeek.size) }
            items(thisWeek, key = { it.id }) { item ->
                ReminderCard(
                    item = item,
                    onTopicGotIt = { onTopicGotIt(item.id) },
                    onTopicForgot = { onTopicForgot(item.id) },
                    onMarkDone = { onMarkDone(item.id) },
                    onSnooze1h = { onSnooze1h(item.id) },
                    onSnoozeTomorrow = { onSnoozeTomorrow(item.id) },
                    onReactivate = null,
                    onDelete = { onDelete(item.id) }
                )
            }
        }

        if (later.isNotEmpty()) {
            item { SectionHeader("Later", later.size) }
            items(later, key = { it.id }) { item ->
                ReminderCard(
                    item = item,
                    onTopicGotIt = { onTopicGotIt(item.id) },
                    onTopicForgot = { onTopicForgot(item.id) },
                    onMarkDone = { onMarkDone(item.id) },
                    onSnooze1h = { onSnooze1h(item.id) },
                    onSnoozeTomorrow = { onSnoozeTomorrow(item.id) },
                    onReactivate = null,
                    onDelete = { onDelete(item.id) }
                )
            }
        }

        item { Spacer(Modifier.height(64.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryScreen(
    items: List<ReminderItem>,
    onTopicGotIt: (Long) -> Unit,
    onTopicForgot: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onSnooze1h: (Long) -> Unit,
    onSnoozeTomorrow: (Long) -> Unit,
    onReactivate: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterIndex by remember { mutableIntStateOf(0) }
    val filters = listOf("All", "Topics", "Work", "Done")

    val filtered = items.filter { item ->
        val matchesQuery = query.isBlank() ||
            item.title.contains(query, ignoreCase = true) ||
            item.notes.contains(query, ignoreCase = true)
        val matchesFilter = when (filterIndex) {
            1 -> item.type == ItemType.TOPIC && item.status == ItemStatus.ACTIVE
            2 -> item.type == ItemType.WORK && item.status == ItemStatus.ACTIVE
            3 -> item.status == ItemStatus.COMPLETED
            else -> true
        }
        matchesQuery && matchesFilter
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search topics or work...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = filterIndex == idx,
                        onClick = { filterIndex = idx },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching items",
                    subtitle = "Try another filter or tap + to add a new topic or work item."
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                ReminderCard(
                    item = item,
                    onTopicGotIt = { onTopicGotIt(item.id) },
                    onTopicForgot = { onTopicForgot(item.id) },
                    onMarkDone = { onMarkDone(item.id) },
                    onSnooze1h = { onSnooze1h(item.id) },
                    onSnoozeTomorrow = { onSnoozeTomorrow(item.id) },
                    onReactivate = if (item.status == ItemStatus.COMPLETED) {
                        { onReactivate(item.id) }
                    } else null,
                    onDelete = { onDelete(item.id) }
                )
            }
        }

        item { Spacer(Modifier.height(64.dp)) }
    }
}

@Composable
private fun SettingsScreen(
    settings: ReminderSettings,
    reliability: ReliabilityStatus,
    onToggleMorning: (Boolean) -> Unit,
    onUpdateMorningTime: (Int, Int) -> Unit,
    onTogglePersistent: (Boolean) -> Unit,
    onUpdateDefaultReminderTime: (Int, Int) -> Unit,
    onTestBriefing: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Morning Briefing & Persistent Bar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Morning Briefing", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Summary notification of today's due topics & work",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.morningBriefingEnabled,
                            onCheckedChange = onToggleMorning
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Morning Briefing Time")
                        OutlinedButton(onClick = {
                            showTimePicker(context, settings.morningHour, settings.morningMinute, onUpdateMorningTime)
                        }) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(formatTime(settings.morningHour, settings.morningMinute))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Persistent Notification", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Keeps due items pinned in your notification shade until finished",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.persistentNotificationEnabled,
                            onCheckedChange = onTogglePersistent
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Default Item Reminder Time")
                        OutlinedButton(onClick = {
                            showTimePicker(
                                context,
                                settings.defaultReminderHour,
                                settings.defaultReminderMinute,
                                onUpdateDefaultReminderTime
                            )
                        }) {
                            Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(formatTime(settings.defaultReminderHour, settings.defaultReminderMinute))
                        }
                    }

                    Button(
                        onClick = onTestBriefing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Test Briefing & Pinned Notification Now")
                    }
                }
            }
        }

        item {
            Text(
                text = "Vivo / Android Reliability Guard (${reliability.manufacturerName})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Card {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PermissionRow(
                        title = "1. Notifications Permission",
                        subtitle = "Required so alerts & morning briefing appear on your screen.",
                        granted = reliability.notificationsGranted,
                        actionLabel = "Allow",
                        onAction = {
                            onRequestNotificationPermission()
                            VivoReliabilityHelper.openNotificationSettings(context)
                        }
                    )
                    PermissionRow(
                        title = "2. Exact Alarms Permission",
                        subtitle = "Fires next-day and next-week reminders on the exact minute.",
                        granted = reliability.exactAlarmsGranted,
                        actionLabel = "Grant",
                        onAction = { VivoReliabilityHelper.openExactAlarmSettings(context) }
                    )
                    PermissionRow(
                        title = "3. Unrestricted Battery",
                        subtitle = "Prevents Android / Vivo Doze mode from delaying reminders.",
                        granted = reliability.batteryUnrestricted,
                        actionLabel = "Unrestrict",
                        onAction = { VivoReliabilityHelper.requestIgnoreBatteryOptimizations(context) }
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Vivo Funtouch / OriginOS Extra Step", fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                "In Vivo phones, tap 'Open App Settings' below, then enable:\n• Battery -> High background power usage (Allow)\n• Permissions -> Autostart (On)\n• Notifications -> Lock screen & Floating notifications",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(onClick = { VivoReliabilityHelper.openAppDetails(context) }) {
                                Text("Open Vivo App Info Settings")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderCard(
    item: ReminderItem,
    onTopicGotIt: () -> Unit,
    onTopicForgot: () -> Unit,
    onMarkDone: () -> Unit,
    onSnooze1h: () -> Unit,
    onSnoozeTomorrow: () -> Unit,
    onReactivate: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val isOverdue = item.status == ItemStatus.ACTIVE && item.nextTriggerAt < System.currentTimeMillis()
    val badgeColor = if (item.type == ItemType.TOPIC) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeTextColor = if (item.type == ItemType.TOPIC) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = badgeColor, shape = RoundedCornerShape(6.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                if (item.type == ItemType.TOPIC) Icons.Default.Book else Icons.Default.Work,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = badgeTextColor
                            )
                            Text(
                                text = item.type.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeTextColor
                            )
                        }
                    }

                    Surface(
                        color = if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = item.currentStageLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOverdue) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (item.notes.isNotBlank()) {
                Text(
                    text = item.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = if (item.status == ItemStatus.COMPLETED) {
                    "Completed • Reviewed ${item.reviewCount}x"
                } else {
                    "Reminder: ${formatDateTime(item.nextTriggerAt)}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (item.status == ItemStatus.ACTIVE) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.type == ItemType.TOPIC) {
                        Button(
                            onClick = onTopicGotIt,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                if (item.hasNextStage) {
                                    val nextDay = item.stageOffsets.getOrElse(item.currentStageIndex + 1) { 7 }
                                    "Got It (+${nextDay}d)"
                                } else {
                                    "Mastered"
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = onTopicForgot,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Forgot (+1d)")
                        }
                        if (item.hasNextStage) {
                            TextButton(onClick = onMarkDone) { Text("Done") }
                        }
                    } else {
                        Button(
                            onClick = onMarkDone,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Mark Done")
                        }
                        OutlinedButton(
                            onClick = onSnooze1h,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Snooze 1h")
                        }
                        TextButton(onClick = onSnoozeTomorrow) { Text("Tomorrow") }
                    }
                }
            } else if (onReactivate != null) {
                OutlinedButton(onClick = onReactivate) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Remind Again Tomorrow")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddReminderDialog(
    defaultHour: Int,
    defaultMinute: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, ItemType, ReminderPreset, Long?) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ItemType.TOPIC) }
    var preset by remember { mutableStateOf(ReminderPreset.NEXT_DAY_AND_WEEK) }
    var customTimestamp by remember {
        mutableLongStateOf(System.currentTimeMillis() + 3_600_000L)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Topic or Work Title") },
                    placeholder = { Text("e.g. Revise OS Deadlocks") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Quick Note / Key Point (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == ItemType.TOPIC,
                        onClick = { type = ItemType.TOPIC },
                        label = { Text("Study Topic") },
                        leadingIcon = { Icon(Icons.Default.Book, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = type == ItemType.WORK,
                        onClick = { type = ItemType.WORK },
                        label = { Text("Work Task") },
                        leadingIcon = { Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                Text("When to remind:", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReminderPreset.entries.forEach { option ->
                        FilterChip(
                            selected = preset == option,
                            onClick = { preset = option },
                            label = { Text(option.shortLabel) }
                        )
                    }
                }

                if (preset == ReminderPreset.CUSTOM) {
                    OutlinedButton(
                        onClick = {
                            pickDateTime(context, customTimestamp) { chosen ->
                                customTimestamp = chosen
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pick: ${formatDateTime(customTimestamp)}")
                    }
                } else {
                    Text(
                        text = "${preset.label} • Alerts at ${formatTime(defaultHour, defaultMinute)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        notes,
                        type,
                        preset,
                        if (preset == ReminderPreset.CUSTOM) customTimestamp else null
                    )
                },
                enabled = title.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun StatPill(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun SectionHeader(title: String, count: Int) {
    Text(
        text = "$title ($count)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (granted) {
            Text(
                text = "Ready",
                color = Color(0xFF15803D),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )
        } else {
            OutlinedButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

private fun showTimePicker(
    context: Context,
    initialHour: Int,
    initialMinute: Int,
    onPicked: (Int, Int) -> Unit
) {
    TimePickerDialog(
        context,
        { _, hourOfDay, minute -> onPicked(hourOfDay, minute) },
        initialHour,
        initialMinute,
        false
    ).show()
}

private fun pickDateTime(
    context: Context,
    initialMillis: Long,
    onPicked: (Long) -> Unit
) {
    val cal = Calendar.getInstance().apply { timeInMillis = initialMillis }
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    val chosen = Calendar.getInstance().apply {
                        set(year, month, dayOfMonth, hour, minute, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onPicked(chosen.timeInMillis)
                },
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                false
            ).show()
        },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    ).show()
}

private fun endOfDayMillis(daysAhead: Int): Long {
    return Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, daysAhead)
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

private fun formatTime(hour: Int, minute: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
}

private fun formatDateTime(millis: Long): String {
    return SimpleDateFormat("EEE, d MMM • h:mm a", Locale.getDefault()).format(Date(millis))
}
