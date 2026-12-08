package com.recallremind.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.recallremind.app.data.ItemStatus
import com.recallremind.app.data.ReminderItem
import com.recallremind.app.data.ReminderRepository
import com.recallremind.app.data.ReminderSettings
import java.util.Calendar

class ExactAlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleItemReminder(item: ReminderItem) {
        if (item.status != ItemStatus.ACTIVE) {
            cancelItemReminder(item.id)
            return
        }
        val triggerAt = item.nextTriggerAt.coerceAtLeast(System.currentTimeMillis() + 5_000L)
        val pendingIntent = buildItemPendingIntent(item.id)
        scheduleExactOrFallback(triggerAt, pendingIntent)
    }

    fun cancelItemReminder(itemId: Long) {
        alarmManager.cancel(buildItemPendingIntent(itemId))
    }

    fun scheduleMorningBriefing(settings: ReminderSettings) {
        val pendingIntent = buildMorningPendingIntent()
        if (!settings.morningBriefingEnabled) {
            alarmManager.cancel(pendingIntent)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.morningHour)
            set(Calendar.MINUTE, settings.morningMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        scheduleExactOrFallback(cal.timeInMillis, pendingIntent)
    }

    fun rescheduleAll(repository: ReminderRepository) {
        val settings = repository.settings.value
        scheduleMorningBriefing(settings)
        repository.getAllActiveItems().forEach { item ->
            scheduleItemReminder(item)
        }
    }

    private fun scheduleExactOrFallback(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun buildItemPendingIntent(itemId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ITEM_REMINDER
            putExtra(AlarmReceiver.EXTRA_ITEM_ID, itemId)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ITEM_BASE + (itemId % 100_000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildMorningPendingIntent(): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_MORNING_BRIEFING
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_MORNING,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val REQUEST_CODE_MORNING = 1001
        private const val REQUEST_CODE_ITEM_BASE = 10_000
    }
}
