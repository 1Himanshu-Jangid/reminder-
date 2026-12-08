package com.recallremind.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.recallremind.app.alarm.ExactAlarmScheduler
import com.recallremind.app.alarm.NotificationHelper
import com.recallremind.app.data.ItemType
import com.recallremind.app.data.ReminderItem
import com.recallremind.app.data.ReminderPreset
import com.recallremind.app.data.ReminderRepository
import com.recallremind.app.data.ReminderSettings
import kotlinx.coroutines.flow.StateFlow

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReminderRepository.getInstance(application)
    private val scheduler = ExactAlarmScheduler(application)
    private val notifications = NotificationHelper(application)

    val items: StateFlow<List<ReminderItem>> = repository.items
    val settings: StateFlow<ReminderSettings> = repository.settings

    init {
        notifications.ensureChannels()
        scheduler.scheduleMorningBriefing(repository.settings.value)
        notifications.syncPersistentNotification(repository)
    }

    fun refresh() {
        repository.refreshItems()
        notifications.syncPersistentNotification(repository)
    }

    fun addItem(
        title: String,
        notes: String,
        type: ItemType,
        preset: ReminderPreset,
        customTriggerAt: Long? = null
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        val currentSettings = repository.settings.value
        val offsets = preset.offsetsDays
        val firstTrigger = customTriggerAt ?: run {
            val firstOffset = offsets.firstOrNull() ?: 1
            ReminderRepository.computeTargetTimestamp(
                daysFromNow = firstOffset,
                hour = currentSettings.defaultReminderHour,
                minute = currentSettings.defaultReminderMinute
            )
        }

        val item = ReminderItem(
            title = cleanTitle,
            notes = notes.trim(),
            type = type,
            preset = preset,
            stageOffsets = offsets,
            currentStageIndex = 0,
            nextTriggerAt = firstTrigger
        )
        val saved = repository.insertItem(item)
        scheduler.scheduleItemReminder(saved)
        notifications.syncPersistentNotification(repository)
    }

    fun markDone(id: Long) {
        repository.completeItem(id)
        scheduler.cancelItemReminder(id)
        notifications.cancelItemNotification(id)
        notifications.syncPersistentNotification(repository)
    }

    fun topicGotIt(id: Long) {
        val updated = repository.advanceOrCompleteTopic(id)
        notifications.cancelItemNotification(id)
        if (updated != null) {
            scheduler.scheduleItemReminder(updated)
        }
        notifications.syncPersistentNotification(repository)
    }

    fun topicForgot(id: Long) {
        val updated = repository.rescheduleForDays(id, daysFromNow = 1)
        notifications.cancelItemNotification(id)
        if (updated != null) {
            scheduler.scheduleItemReminder(updated)
        }
        notifications.syncPersistentNotification(repository)
    }

    fun snoozeOneHour(id: Long) {
        val updated = repository.snoozeMinutes(id, minutes = 60)
        notifications.cancelItemNotification(id)
        if (updated != null) {
            scheduler.scheduleItemReminder(updated)
        }
        notifications.syncPersistentNotification(repository)
    }

    fun snoozeTomorrow(id: Long) {
        val updated = repository.rescheduleForDays(id, daysFromNow = 1)
        notifications.cancelItemNotification(id)
        if (updated != null) {
            scheduler.scheduleItemReminder(updated)
        }
        notifications.syncPersistentNotification(repository)
    }

    fun reactivate(id: Long) {
        val updated = repository.reactivateItem(id, daysFromNow = 1)
        if (updated != null) {
            scheduler.scheduleItemReminder(updated)
        }
        notifications.syncPersistentNotification(repository)
    }

    fun deleteItem(id: Long) {
        scheduler.cancelItemReminder(id)
        notifications.cancelItemNotification(id)
        repository.deleteItem(id)
        notifications.syncPersistentNotification(repository)
    }

    fun setMorningBriefingEnabled(enabled: Boolean) {
        val updated = repository.updateSettings { it.copy(morningBriefingEnabled = enabled) }
        scheduler.scheduleMorningBriefing(updated)
    }

    fun setMorningTime(hour: Int, minute: Int) {
        val updated = repository.updateSettings {
            it.copy(morningHour = hour, morningMinute = minute)
        }
        scheduler.scheduleMorningBriefing(updated)
    }

    fun setPersistentNotificationEnabled(enabled: Boolean) {
        repository.updateSettings { it.copy(persistentNotificationEnabled = enabled) }
        notifications.syncPersistentNotification(repository)
    }

    fun setDefaultReminderTime(hour: Int, minute: Int) {
        repository.updateSettings {
            it.copy(defaultReminderHour = hour, defaultReminderMinute = minute)
        }
    }

    fun testMorningBriefingAndPin() {
        notifications.showMorningBriefing(repository, forceWhenEmpty = true)
        notifications.syncPersistentNotification(repository)
    }
}
