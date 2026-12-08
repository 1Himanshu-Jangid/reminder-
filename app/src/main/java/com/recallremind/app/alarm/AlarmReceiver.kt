package com.recallremind.app.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.recallremind.app.data.ReminderRepository

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val repository = ReminderRepository.getInstance(context)
        val scheduler = ExactAlarmScheduler(context)
        val notifications = NotificationHelper(context)
        val itemId = intent.getLongExtra(EXTRA_ITEM_ID, -1L)

        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                scheduler.rescheduleAll(repository)
                notifications.syncPersistentNotification(repository)
            }

            ACTION_MORNING_BRIEFING -> {
                notifications.showMorningBriefing(repository)
                notifications.syncPersistentNotification(repository)
                scheduler.scheduleMorningBriefing(repository.settings.value)
            }

            ACTION_ITEM_REMINDER -> {
                if (itemId > 0L) {
                    repository.getItemById(itemId)?.let { item ->
                        notifications.showItemReminder(item)
                    }
                    notifications.syncPersistentNotification(repository)
                }
            }

            ACTION_MARK_DONE -> {
                if (itemId > 0L) {
                    repository.completeItem(itemId)
                    scheduler.cancelItemReminder(itemId)
                    notifications.cancelItemNotification(itemId)
                    notifications.syncPersistentNotification(repository)
                }
            }

            ACTION_TOPIC_REMEMBERED -> {
                if (itemId > 0L) {
                    val updated = repository.advanceOrCompleteTopic(itemId)
                    notifications.cancelItemNotification(itemId)
                    if (updated != null) {
                        scheduler.scheduleItemReminder(updated)
                    }
                    notifications.syncPersistentNotification(repository)
                }
            }

            ACTION_TOPIC_FORGOT -> {
                if (itemId > 0L) {
                    val updated = repository.rescheduleForDays(itemId, daysFromNow = 1)
                    notifications.cancelItemNotification(itemId)
                    if (updated != null) {
                        scheduler.scheduleItemReminder(updated)
                    }
                    notifications.syncPersistentNotification(repository)
                }
            }

            ACTION_TOPIC_REPEAT_WEEK -> {
                if (itemId > 0L) {
                    val updated = repository.rescheduleForDays(itemId, daysFromNow = 7)
                    notifications.cancelItemNotification(itemId)
                    if (updated != null) {
                        scheduler.scheduleItemReminder(updated)
                    }
                    notifications.syncPersistentNotification(repository)
                }
            }

            ACTION_SNOOZE_1H -> {
                if (itemId > 0L) {
                    val updated = repository.snoozeMinutes(itemId, minutes = 60)
                    notifications.cancelItemNotification(itemId)
                    if (updated != null) {
                        scheduler.scheduleItemReminder(updated)
                    }
                    notifications.syncPersistentNotification(repository)
                }
            }

            ACTION_SNOOZE_TOMORROW -> {
                if (itemId > 0L) {
                    val updated = repository.rescheduleForDays(itemId, daysFromNow = 1)
                    notifications.cancelItemNotification(itemId)
                    if (updated != null) {
                        scheduler.scheduleItemReminder(updated)
                    }
                    notifications.syncPersistentNotification(repository)
                }
            }
        }
    }

    companion object {
        const val EXTRA_ITEM_ID = "extra_item_id"

        const val ACTION_ITEM_REMINDER = "com.recallremind.app.ACTION_ITEM_REMINDER"
        const val ACTION_MORNING_BRIEFING = "com.recallremind.app.ACTION_MORNING_BRIEFING"
        const val ACTION_MARK_DONE = "com.recallremind.app.ACTION_MARK_DONE"
        const val ACTION_TOPIC_REMEMBERED = "com.recallremind.app.ACTION_TOPIC_REMEMBERED"
        const val ACTION_TOPIC_FORGOT = "com.recallremind.app.ACTION_TOPIC_FORGOT"
        const val ACTION_TOPIC_REPEAT_WEEK = "com.recallremind.app.ACTION_TOPIC_REPEAT_WEEK"
        const val ACTION_SNOOZE_1H = "com.recallremind.app.ACTION_SNOOZE_1H"
        const val ACTION_SNOOZE_TOMORROW = "com.recallremind.app.ACTION_SNOOZE_TOMORROW"
    }
}
