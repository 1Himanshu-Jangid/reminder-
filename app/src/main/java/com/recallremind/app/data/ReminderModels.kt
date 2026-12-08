package com.recallremind.app.data

enum class ItemType(val label: String) {
    TOPIC("Topic"),
    WORK("Work")
}

enum class ItemStatus {
    ACTIVE,
    COMPLETED
}

enum class ReminderPreset(
    val label: String,
    val shortLabel: String,
    val offsetsDays: List<Int>
) {
    NEXT_DAY_AND_WEEK("Next Day + Next Week", "+1d & +7d", listOf(1, 7)),
    NEXT_DAY("Tomorrow Only", "+1d", listOf(1)),
    NEXT_WEEK("Next Week Only", "+7d", listOf(7)),
    SPACED_30("Deep Retention (1, 3, 7, 30d)", "1·3·7·30d", listOf(1, 3, 7, 30)),
    CUSTOM("Custom Date & Time", "Custom", emptyList())
}

data class ReminderItem(
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val type: ItemType = ItemType.TOPIC,
    val preset: ReminderPreset = ReminderPreset.NEXT_DAY_AND_WEEK,
    val stageOffsets: List<Int> = listOf(1, 7),
    val currentStageIndex: Int = 0,
    val nextTriggerAt: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val status: ItemStatus = ItemStatus.ACTIVE,
    val reviewCount: Int = 0
) {
    val currentStageLabel: String
        get() {
            if (status == ItemStatus.COMPLETED) return "Completed"
            if (preset == ReminderPreset.CUSTOM || stageOffsets.isEmpty()) return "Scheduled"
            val day = stageOffsets.getOrElse(currentStageIndex) { stageOffsets.last() }
            return when (day) {
                1 -> "Day 1 (Next Day)"
                7 -> "Day 7 (Next Week)"
                else -> "Day $day"
            }
        }

    val hasNextStage: Boolean
        get() = stageOffsets.isNotEmpty() && currentStageIndex + 1 < stageOffsets.size
}

data class ReminderSettings(
    val morningBriefingEnabled: Boolean = true,
    val morningHour: Int = 8,
    val morningMinute: Int = 0,
    val persistentNotificationEnabled: Boolean = true,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0
)
