package com.recallremind.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import kotlinx.coroutines.launch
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
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val items by viewModel.items.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val pagerState = rememberPagerState(pageCount = { AppTab.entries.size })
    val selectedTab = AppTab.entries[pagerState.currentPage]
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ReminderItem?>(null) }
    var reliability by remember { mutableStateOf(VivoReliabilityHelper.getStatus(context)) }

    val endOfToday = remember(items) { endOfDayMillis(0) }
    val dueCount = remember(items, endOfToday) {
        items.count { it.status == ItemStatus.ACTIVE && it.nextTriggerAt <= endOfToday }
    }

    fun showUndoSnackbar(message: String, snapshot: ReminderItem) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.restoreItem(snapshot)
            }
        }
    }

    fun jumpToTab(tab: AppTab) {
        scope.launch {
            pagerState.animateScrollToPage(
                page = tab.ordinal,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                    AnimatedVisibility(
                        visible = !reliability.allCorePermissionsReady,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut()
                    ) {
                        AssistChip(
                            onClick = { jumpToTab(AppTab.SETTINGS) },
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
                    onClick = { jumpToTab(AppTab.TODAY) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (dueCount > 0) {
                                    Badge { Text(dueCount.toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Today, contentDescription = null)
                        }
                    },
                    label = { Text(AppTab.TODAY.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.UPCOMING,
                    onClick = { jumpToTab(AppTab.UPCOMING) },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    label = { Text(AppTab.UPCOMING.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.LIBRARY,
                    onClick = { jumpToTab(AppTab.LIBRARY) },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    label = { Text(AppTab.LIBRARY.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.SETTINGS,
                    onClick = { jumpToTab(AppTab.SETTINGS) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(AppTab.SETTINGS.label) }
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = selectedTab != AppTab.SETTINGS,
                enter = scaleIn(spring(stiffness = Spring.StiffnessMedium)) + fadeIn(),
                exit = scaleOut(spring(stiffness = Spring.StiffnessMedium)) + fadeOut()
            ) {
                FloatingActionButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        editingItem = null
                        showEditorSheet = true
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add topic or work")
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { page ->
            when (AppTab.entries[page]) {
                AppTab.TODAY -> TodayScreen(
                    items = items,
                    settings = settings,
                    reliability = reliability,
                    onOpenSetup = { jumpToTab(AppTab.SETTINGS) },
                    onAddClick = {
                        editingItem = null
                        showEditorSheet = true
                    },
                    onEdit = { item ->
                        editingItem = item
                        showEditorSheet = true
                    },
                    onTopicGotIt = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.topicGotIt(item.id)
                        showUndoSnackbar(
                            if (item.hasNextStage) "Scheduled next review for \"${item.title}\""
                            else "Mastered \"${item.title}\"",
                            item
                        )
                    },
                    onTopicForgot = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.topicForgot(item.id)
                        showUndoSnackbar("Reset \"${item.title}\" for tomorrow (+1d)", item)
                    },
                    onMarkDone = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.markDone(item.id)
                        showUndoSnackbar("Completed \"${item.title}\"", item)
                    },
                    onSnooze1h = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.snoozeOneHour(item.id)
                        showUndoSnackbar("Snoozed \"${item.title}\" by 1 hour", item)
                    },
                    onSnoozeTomorrow = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.snoozeTomorrow(item.id)
                        showUndoSnackbar("Moved \"${item.title}\" to tomorrow", item)
                    },
                    onDelete = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.deleteItem(item.id)
                        showUndoSnackbar("Deleted \"${item.title}\"", item)
                    }
                )

                AppTab.UPCOMING -> UpcomingScreen(
                    items = items,
                    onEdit = { item ->
                        editingItem = item
                        showEditorSheet = true
                    },
                    onTopicGotIt = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.topicGotIt(item.id)
                        showUndoSnackbar("Updated \"${item.title}\"", item)
                    },
                    onTopicForgot = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.topicForgot(item.id)
                        showUndoSnackbar("Reset \"${item.title}\" for tomorrow (+1d)", item)
                    },
                    onMarkDone = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.markDone(item.id)
                        showUndoSnackbar("Completed \"${item.title}\"", item)
                    },
                    onSnooze1h = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.snoozeOneHour(item.id)
                        showUndoSnackbar("Snoozed \"${item.title}\" by 1 hour", item)
                    },
                    onSnoozeTomorrow = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.snoozeTomorrow(item.id)
                        showUndoSnackbar("Moved \"${item.title}\" to tomorrow", item)
                    },
                    onDelete = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.deleteItem(item.id)
                        showUndoSnackbar("Deleted \"${item.title}\"", item)
                    }
                )

                AppTab.LIBRARY -> LibraryScreen(
                    items = items,
                    onEdit = { item ->
                        editingItem = item
                        showEditorSheet = true
                    },
                    onTopicGotIt = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.topicGotIt(item.id)
                        showUndoSnackbar("Updated \"${item.title}\"", item)
                    },
                    onTopicForgot = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.topicForgot(item.id)
                        showUndoSnackbar("Reset \"${item.title}\" for tomorrow (+1d)", item)
                    },
                    onMarkDone = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.markDone(item.id)
                        showUndoSnackbar("Completed \"${item.title}\"", item)
                    },
                    onSnooze1h = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.snoozeOneHour(item.id)
                        showUndoSnackbar("Snoozed \"${item.title}\" by 1 hour", item)
                    },
                    onSnoozeTomorrow = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.snoozeTomorrow(item.id)
                        showUndoSnackbar("Moved \"${item.title}\" to tomorrow", item)
                    },
                    onReactivate = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.reactivate(item.id)
                        showUndoSnackbar("Scheduled \"${item.title}\" for tomorrow", item)
                    },
                    onDelete = { item ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.deleteItem(item.id)
                        showUndoSnackbar("Deleted \"${item.title}\"", item)
                    }
                )

                AppTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    reliability = reliability,
                    onToggleMorning = viewModel::setMorningBriefingEnabled,
                    onUpdateMorningTime = viewModel::setMorningTime,
                    onTogglePersistent = viewModel::setPersistentNotificationEnabled,
                    onUpdateDefaultReminderTime = viewModel::setDefaultReminderTime,
                    onTestBriefing = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.testMorningBriefingAndPin()
                    },
                    onRequestNotificationPermission = onRequestNotificationPermission
                )
            }
        }
    }

    if (showEditorSheet) {
        ReminderEditorSheet(
            existingItem = editingItem,
            defaultHour = settings.defaultReminderHour,
            defaultMinute = settings.defaultReminderMinute,
            onDismiss = {
                showEditorSheet = false
                editingItem = null
            },
            onSave = { title, notes, type, preset, customAt ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val target = editingItem
                if (target == null) {
                    viewModel.addItem(title, notes, type, preset, customAt)
                } else {
                    viewModel.editItem(target, title, notes, type, preset, customAt)
                }
                showEditorSheet = false
                editingItem = null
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
    onEdit: (ReminderItem) -> Unit,
    onTopicGotIt: (ReminderItem) -> Unit,
    onTopicForgot: (ReminderItem) -> Unit,
    onMarkDone: (ReminderItem) -> Unit,
    onSnooze1h: (ReminderItem) -> Unit,
    onSnoozeTomorrow: (ReminderItem) -> Unit,
    onDelete: (ReminderItem) -> Unit
) {
    val endOfToday = remember(items) { endOfDayMillis(0) }
    val active = remember(items) { items.filter { it.status == ItemStatus.ACTIVE } }
    val dueToday = remember(active, endOfToday) {
        active.filter { it.nextTriggerAt <= endOfToday }.sortedBy { it.nextTriggerAt }
    }
    val upcomingCount = active.size - dueToday.size
    val completedCount = remember(items) { items.count { it.status == ItemStatus.COMPLETED } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!reliability.allCorePermissionsReady) {
            item(key = "vivo_guard_banner", contentType = "banner") {
                Card(
                    modifier = Modifier.animateItem(),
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

        item(key = "briefing_card", contentType = "briefing") {
            Card(
                modifier = Modifier.animateItem(),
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
                                    append(
                                        if (settings.morningBriefingEnabled) {
                                            "Daily at ${formatTime(settings.morningHour, settings.morningMinute)}"
                                        } else {
                                            "Morning Briefing Off"
                                        }
                                    )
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
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        StatPill(dueToday.size, "Due Today")
                        StatPill(upcomingCount, "Tomorrow & Week")
                        StatPill(completedCount, "Completed")
                    }
                }
            }
        }

        if (dueToday.isEmpty()) {
            item(key = "empty_today", contentType = "empty") {
                Card(
                    modifier = Modifier.animateItem(),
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
            item(key = "header_due_today", contentType = "header") {
                Text(
                    text = "Due Today (${dueToday.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.animateItem()
                )
            }
            items(dueToday, key = { it.id }, contentType = { "card" }) { item ->
                ReminderCard(
                    item = item,
                    modifier = Modifier.animateItem(),
                    onEdit = { onEdit(item) },
                    onTopicGotIt = { onTopicGotIt(item) },
                    onTopicForgot = { onTopicForgot(item) },
                    onMarkDone = { onMarkDone(item) },
                    onSnooze1h = { onSnooze1h(item) },
                    onSnoozeTomorrow = { onSnoozeTomorrow(item) },
                    onReactivate = null,
                    onDelete = { onDelete(item) }
                )
            }
        }

        item(key = "bottom_spacer_today", contentType = "spacer") { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun UpcomingScreen(
    items: List<ReminderItem>,
    onEdit: (ReminderItem) -> Unit,
    onTopicGotIt: (ReminderItem) -> Unit,
    onTopicForgot: (ReminderItem) -> Unit,
    onMarkDone: (ReminderItem) -> Unit,
    onSnooze1h: (ReminderItem) -> Unit,
    onSnoozeTomorrow: (ReminderItem) -> Unit,
    onDelete: (ReminderItem) -> Unit
) {
    val endOfToday = remember(items) { endOfDayMillis(0) }
    val endOfTomorrow = remember(items) { endOfDayMillis(1) }
    val endOfWeek = remember(items) { endOfDayMillis(7) }

    val active = remember(items) {
        items.filter { it.status == ItemStatus.ACTIVE }.sortedBy { it.nextTriggerAt }
    }
    val tomorrow = remember(active, endOfToday, endOfTomorrow) {
        active.filter { it.nextTriggerAt in (endOfToday + 1)..endOfTomorrow }
    }
    val thisWeek = remember(active, endOfTomorrow, endOfWeek) {
        active.filter { it.nextTriggerAt in (endOfTomorrow + 1)..endOfWeek }
    }
    val later = remember(active, endOfWeek) {
        active.filter { it.nextTriggerAt > endOfWeek }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (tomorrow.isEmpty() && thisWeek.isEmpty() && later.isEmpty()) {
            item(key = "empty_upcoming", contentType = "empty") {
                EmptyStateCard(
                    title = "No upcoming reminders yet",
                    subtitle = "Add any study topic or task with +1d & +7d preset to see your future schedule here.",
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (tomorrow.isNotEmpty()) {
            item(key = "hdr_tomorrow", contentType = "header") {
                SectionHeader("Tomorrow (Next Day)", tomorrow.size, Modifier.animateItem())
            }
            items(tomorrow, key = { it.id }, contentType = { "card" }) { item ->
                ReminderCard(
                    item = item,
                    modifier = Modifier.animateItem(),
                    onEdit = { onEdit(item) },
                    onTopicGotIt = { onTopicGotIt(item) },
                    onTopicForgot = { onTopicForgot(item) },
                    onMarkDone = { onMarkDone(item) },
                    onSnooze1h = { onSnooze1h(item) },
                    onSnoozeTomorrow = { onSnoozeTomorrow(item) },
                    onReactivate = null,
                    onDelete = { onDelete(item) }
                )
            }
        }

        if (thisWeek.isNotEmpty()) {
            item(key = "hdr_week", contentType = "header") {
                SectionHeader("Within 7 Days (Next Week)", thisWeek.size, Modifier.animateItem())
            }
            items(thisWeek, key = { it.id }, contentType = { "card" }) { item ->
                ReminderCard(
                    item = item,
                    modifier = Modifier.animateItem(),
                    onEdit = { onEdit(item) },
                    onTopicGotIt = { onTopicGotIt(item) },
                    onTopicForgot = { onTopicForgot(item) },
                    onMarkDone = { onMarkDone(item) },
                    onSnooze1h = { onSnooze1h(item) },
                    onSnoozeTomorrow = { onSnoozeTomorrow(item) },
                    onReactivate = null,
                    onDelete = { onDelete(item) }
                )
            }
        }

        if (later.isNotEmpty()) {
            item(key = "hdr_later", contentType = "header") {
                SectionHeader("Later", later.size, Modifier.animateItem())
            }
            items(later, key = { it.id }, contentType = { "card" }) { item ->
                ReminderCard(
                    item = item,
                    modifier = Modifier.animateItem(),
                    onEdit = { onEdit(item) },
                    onTopicGotIt = { onTopicGotIt(item) },
                    onTopicForgot = { onTopicForgot(item) },
                    onMarkDone = { onMarkDone(item) },
                    onSnooze1h = { onSnooze1h(item) },
                    onSnoozeTomorrow = { onSnoozeTomorrow(item) },
                    onReactivate = null,
                    onDelete = { onDelete(item) }
                )
            }
        }

        item(key = "bottom_spacer_upcoming", contentType = "spacer") { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryScreen(
    items: List<ReminderItem>,
    onEdit: (ReminderItem) -> Unit,
    onTopicGotIt: (ReminderItem) -> Unit,
    onTopicForgot: (ReminderItem) -> Unit,
    onMarkDone: (ReminderItem) -> Unit,
    onSnooze1h: (ReminderItem) -> Unit,
    onSnoozeTomorrow: (ReminderItem) -> Unit,
    onReactivate: (ReminderItem) -> Unit,
    onDelete: (ReminderItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterIndex by remember { mutableIntStateOf(0) }
    val filters = remember { listOf("All", "Topics", "Work", "Done") }

    val filtered = remember(items, query, filterIndex) {
        items.filter { item ->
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
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "search_bar", contentType = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search topics or work...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }
        item(key = "filter_chips", contentType = "filters") {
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
            item(key = "empty_library", contentType = "empty") {
                EmptyStateCard(
                    title = "No matching items",
                    subtitle = "Try another filter or tap + to add a new topic or work item.",
                    modifier = Modifier.animateItem()
                )
            }
        } else {
            items(filtered, key = { it.id }, contentType = { "card" }) { item ->
                ReminderCard(
                    item = item,
                    modifier = Modifier.animateItem(),
                    onEdit = { onEdit(item) },
                    onTopicGotIt = { onTopicGotIt(item) },
                    onTopicForgot = { onTopicForgot(item) },
                    onMarkDone = { onMarkDone(item) },
                    onSnooze1h = { onSnooze1h(item) },
                    onSnoozeTomorrow = { onSnoozeTomorrow(item) },
                    onReactivate = if (item.status == ItemStatus.COMPLETED) {
                        { onReactivate(item) }
                    } else null,
                    onDelete = { onDelete(item) }
                )
            }
        }

        item(key = "bottom_spacer_library", contentType = "spacer") { Spacer(Modifier.height(72.dp)) }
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
        item(key = "hdr_settings_top") {
            Text(
                text = "Morning Briefing & Persistent Bar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item(key = "card_briefing_settings") {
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

        item(key = "hdr_vivo_guard") {
            Text(
                text = "Vivo / Android Reliability Guard (${reliability.manufacturerName})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item(key = "card_vivo_guard") {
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

        item(key = "bottom_spacer_settings") { Spacer(Modifier.height(32.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderCard(
    item: ReminderItem,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    onTopicGotIt: () -> Unit,
    onTopicForgot: () -> Unit,
    onMarkDone: () -> Unit,
    onSnooze1h: () -> Unit,
    onSnoozeTomorrow: () -> Unit,
    onReactivate: (() -> Unit)?,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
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
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .clickable { expanded = !expanded },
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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.status == ItemStatus.ACTIVE) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit",
                                modifier = Modifier.size(17.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (expanded) 10 else 2,
                overflow = TextOverflow.Ellipsis
            )

            if (item.notes.isNotBlank()) {
                Text(
                    text = item.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) 20 else 2,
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReminderEditorSheet(
    existingItem: ReminderItem?,
    defaultHour: Int,
    defaultMinute: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, ItemType, ReminderPreset, Long?) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titleFocus = remember { FocusRequester() }

    var title by remember(existingItem) { mutableStateOf(existingItem?.title ?: "") }
    var notes by remember(existingItem) { mutableStateOf(existingItem?.notes ?: "") }
    var type by remember(existingItem) { mutableStateOf(existingItem?.type ?: ItemType.TOPIC) }
    var preset by remember(existingItem) {
        mutableStateOf(existingItem?.preset ?: ReminderPreset.NEXT_DAY_AND_WEEK)
    }
    var customTimestamp by remember(existingItem) {
        mutableLongStateOf(existingItem?.nextTriggerAt ?: (System.currentTimeMillis() + 3_600_000L))
    }

    LaunchedEffect(Unit) {
        if (existingItem == null) {
            titleFocus.requestFocus()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingItem == null) "New Reminder" else "Edit Reminder",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Topic or Work Title") },
                placeholder = { Text("e.g. Revise OS Deadlocks") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocus)
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Quick Note / Key Point (optional)") },
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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

            AnimatedVisibility(visible = preset == ReminderPreset.CUSTOM) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = { customTimestamp = System.currentTimeMillis() + 2 * 3_600_000L },
                            label = { Text("In 2 hours") }
                        )
                        AssistChip(
                            onClick = { customTimestamp = tonightEightPmMillis() },
                            label = { Text("Tonight 8 PM") }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            pickDateTime(context, customTimestamp) { chosen ->
                                customTimestamp = chosen
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pick Date & Time: ${formatDateTime(customTimestamp)}")
                    }
                }
            }

            if (preset != ReminderPreset.CUSTOM) {
                Text(
                    text = "${preset.label} • Alerts at ${formatTime(defaultHour, defaultMinute)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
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
                    enabled = title.trim().isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (existingItem == null) "Save" else "Update")
                }
            }
        }
    }
}

@Composable
private fun StatPill(value: Int, label: String) {
    Column {
        AnimatedContent(
            targetState = value,
            label = "stat_$label"
        ) { target ->
            Text(
                text = target.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, modifier: Modifier = Modifier) {
    Text(
        text = "$title ($count)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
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

private fun tonightEightPmMillis(): Long {
    return Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 20)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) {
            add(Calendar.DAY_OF_YEAR, 1)
        }
    }.timeInMillis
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
