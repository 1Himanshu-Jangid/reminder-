package com.recallremind.app.alarm

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.recallremind.app.MainActivity
import com.recallremind.app.R
import com.recallremind.app.data.ItemType
import com.recallremind.app.data.ReminderItem
import com.recallremind.app.data.ReminderRepository

class NotificationHelper(private val context: Context) {

    private val notificationManager = NotificationManagerCompat.from(context)

    fun ensureChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Topic & Work Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Exact-time alerts for your next-day and next-week topics or work."
            enableVibration(true)
        }

        val briefingChannel = NotificationChannel(
            CHANNEL_MORNING_BRIEFING,
            "Morning Briefing",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily morning summary of everything due today."
            enableVibration(true)
        }

        val persistentChannel = NotificationChannel(
            CHANNEL_PERSISTENT,
            "Pinned Due Reminders",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Silent ongoing notification keeping today's unfinished items visible."
            setShowBadge(true)
        }

        manager.createNotificationChannels(listOf(reminderChannel, briefingChannel, persistentChannel))
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun showItemReminder(item: ReminderItem) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val tagPrefix = if (item.type == ItemType.TOPIC) "Topic" else "Work"
        val title = "$tagPrefix • ${item.title}"
        val body = buildString {
            append(item.currentStageLabel)
            if (item.notes.isNotBlank()) {
                append(" — ")
                append(item.notes.take(120))
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())

        if (item.type == ItemType.TOPIC) {
            if (item.hasNextStage) {
                val nextDay = item.stageOffsets.getOrElse(item.currentStageIndex + 1) { 7 }
                builder.addAction(
                    0,
                    "Got It (+${nextDay}d)",
                    actionIntent(AlarmReceiver.ACTION_TOPIC_REMEMBERED, item.id, 1)
                )
            } else {
                builder.addAction(
                    0,
                    "Mastered",
                    actionIntent(AlarmReceiver.ACTION_MARK_DONE, item.id, 1)
                )
            }
            builder.addAction(
                0,
                "Forgot (+1d)",
                actionIntent(AlarmReceiver.ACTION_TOPIC_FORGOT, item.id, 2)
            )
            if (item.hasNextStage) {
                builder.addAction(
                    0,
                    "Done",
                    actionIntent(AlarmReceiver.ACTION_MARK_DONE, item.id, 3)
                )
            } else {
                builder.addAction(
                    0,
                    "Repeat +7d",
                    actionIntent(AlarmReceiver.ACTION_TOPIC_REPEAT_WEEK, item.id, 3)
                )
            }
        } else {
            builder.addAction(
                0,
                "Done",
                actionIntent(AlarmReceiver.ACTION_MARK_DONE, item.id, 1)
            )
            builder.addAction(
                0,
                "Snooze 1h",
                actionIntent(AlarmReceiver.ACTION_SNOOZE_1H, item.id, 2)
            )
            builder.addAction(
                0,
                "Tomorrow",
                actionIntent(AlarmReceiver.ACTION_SNOOZE_TOMORROW, item.id, 3)
            )
        }

        notificationManager.notify(itemNotificationId(item.id), builder.build())
    }

    @SuppressLint("MissingPermission")
    fun showMorningBriefing(repository: ReminderRepository, forceWhenEmpty: Boolean = false) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val dueItems = repository.getDueTodayAndOverdueItems()
        if (dueItems.isEmpty() && !forceWhenEmpty) return

        val topicCount = dueItems.count { it.type == ItemType.TOPIC }
        val workCount = dueItems.count { it.type == ItemType.WORK }

        val headline = if (dueItems.isEmpty()) {
            "Morning Briefing: All clear today!"
        } else {
            "Morning Briefing: ${dueItems.size} due ($topicCount topics, $workCount work)"
        }

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(headline)
        if (dueItems.isEmpty()) {
            inboxStyle.addLine("Nothing due today. Add a topic or work item for tomorrow!")
        } else {
            dueItems.take(6).forEach { item ->
                val prefix = if (item.type == ItemType.TOPIC) "[Topic]" else "[Work]"
                inboxStyle.addLine("$prefix ${item.title} (${item.currentStageLabel})")
            }
            if (dueItems.size > 6) {
                inboxStyle.setSummaryText("+${dueItems.size - 6} more in RecallRemind")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_MORNING_BRIEFING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(headline)
            .setContentText(
                if (dueItems.isEmpty()) "You're caught up for today."
                else dueItems.take(2).joinToString(" • ") { it.title }
            )
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()

        notificationManager.notify(NOTIFICATION_ID_MORNING, notification)
    }

    @SuppressLint("MissingPermission")
    fun syncPersistentNotification(repository: ReminderRepository) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val settings = repository.settings.value
        val dueItems = repository.getDueTodayAndOverdueItems()
        if (!settings.persistentNotificationEnabled || dueItems.isEmpty()) {
            notificationManager.cancel(NOTIFICATION_ID_PERSISTENT)
            return
        }

        val firstItem = dueItems.first()
        val title = if (dueItems.size == 1) {
            "Due: ${firstItem.title}"
        } else {
            "${dueItems.size} Reminders Due Today"
        }

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(title)
        dueItems.take(5).forEach { item ->
            val icon = if (item.type == ItemType.TOPIC) "Topic" else "Work"
            inboxStyle.addLine("[$icon] ${item.title} • ${item.currentStageLabel}")
        }
        if (dueItems.size > 5) {
            inboxStyle.setSummaryText("+${dueItems.size - 5} more waiting")
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_PERSISTENT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("Next: ${firstItem.title} (${firstItem.currentStageLabel})")
            .setStyle(inboxStyle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openAppIntent())
            .addAction(
                0,
                "Done: ${firstItem.title.take(14)}",
                actionIntent(AlarmReceiver.ACTION_MARK_DONE, firstItem.id, 91)
            )
            .addAction(
                0,
                "Snooze 1h",
                actionIntent(AlarmReceiver.ACTION_SNOOZE_1H, firstItem.id, 92)
            )

        notificationManager.notify(NOTIFICATION_ID_PERSISTENT, builder.build())
    }

    fun cancelItemNotification(itemId: Long) {
        notificationManager.cancel(itemNotificationId(itemId))
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionIntent(action: String, itemId: Long, salt: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmReceiver.EXTRA_ITEM_ID, itemId)
        }
        val requestCode = ((itemId % 10_000).toInt() * 10) + salt
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun itemNotificationId(itemId: Long): Int = 20_000 + (itemId % 10_000).toInt()

    companion object {
        const val CHANNEL_REMINDERS = "item_reminders"
        const val CHANNEL_MORNING_BRIEFING = "morning_briefing"
        const val CHANNEL_PERSISTENT = "persistent_pin"

        private const val NOTIFICATION_ID_MORNING = 5001
        private const val NOTIFICATION_ID_PERSISTENT = 5002
    }
}
