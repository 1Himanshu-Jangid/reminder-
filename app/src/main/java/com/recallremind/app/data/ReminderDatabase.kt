package com.recallremind.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

private class ReminderDbHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_ITEMS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                notes TEXT NOT NULL DEFAULT '',
                type TEXT NOT NULL,
                preset TEXT NOT NULL,
                stage_offsets TEXT NOT NULL,
                current_stage_index INTEGER NOT NULL DEFAULT 0,
                next_trigger_at INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                completed_at INTEGER,
                status TEXT NOT NULL,
                review_count INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    companion object {
        const val DB_NAME = "recall_remind.db"
        const val DB_VERSION = 1
        const val TABLE_ITEMS = "reminders"
    }
}

class ReminderRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val dbHelper = ReminderDbHelper(appContext)
    private val prefs = appContext.getSharedPreferences("recall_remind_prefs", Context.MODE_PRIVATE)

    private val _items = MutableStateFlow<List<ReminderItem>>(emptyList())
    val items: StateFlow<List<ReminderItem>> = _items.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<ReminderSettings> = _settings.asStateFlow()

    init {
        refreshItems()
    }

    @Synchronized
    fun refreshItems() {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<ReminderItem>()
        db.query(
            ReminderDbHelper.TABLE_ITEMS,
            null,
            null,
            null,
            null,
            null,
            "status ASC, next_trigger_at ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toReminderItem())
            }
        }
        _items.value = result
    }

    fun getItemById(id: Long): ReminderItem? {
        val db = dbHelper.readableDatabase
        db.query(
            ReminderDbHelper.TABLE_ITEMS,
            null,
            "id = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toReminderItem() else null
        }
    }

    fun getAllActiveItems(): List<ReminderItem> {
        return _items.value.filter { it.status == ItemStatus.ACTIVE }
    }

    fun getDueTodayAndOverdueItems(nowMillis: Long = System.currentTimeMillis()): List<ReminderItem> {
        val endOfToday = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        return getAllActiveItems()
            .filter { it.nextTriggerAt <= endOfToday }
            .sortedBy { it.nextTriggerAt }
    }

    @Synchronized
    fun insertItem(item: ReminderItem): ReminderItem {
        val db = dbHelper.writableDatabase
        val id = db.insert(ReminderDbHelper.TABLE_ITEMS, null, item.toContentValues())
        val saved = item.copy(id = id)
        refreshItems()
        return saved
    }

    @Synchronized
    fun restoreItem(item: ReminderItem): ReminderItem {
        val db = dbHelper.writableDatabase
        val values = item.toContentValues().apply {
            if (item.id > 0L) put("id", item.id)
        }
        val id = db.insertWithOnConflict(
            ReminderDbHelper.TABLE_ITEMS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
        refreshItems()
        return if (item.id > 0L) item else item.copy(id = id)
    }

    @Synchronized
    fun updateItem(item: ReminderItem) {
        val db = dbHelper.writableDatabase
        db.update(
            ReminderDbHelper.TABLE_ITEMS,
            item.toContentValues(),
            "id = ?",
            arrayOf(item.id.toString())
        )
        refreshItems()
    }

    @Synchronized
    fun deleteItem(id: Long) {
        val db = dbHelper.writableDatabase
        db.delete(ReminderDbHelper.TABLE_ITEMS, "id = ?", arrayOf(id.toString()))
        refreshItems()
    }

    fun completeItem(id: Long): ReminderItem? {
        val existing = getItemById(id) ?: return null
        val updated = existing.copy(
            status = ItemStatus.COMPLETED,
            completedAt = System.currentTimeMillis(),
            reviewCount = existing.reviewCount + 1
        )
        updateItem(updated)
        return updated
    }

    fun reactivateItem(id: Long, daysFromNow: Int = 1): ReminderItem? {
        val existing = getItemById(id) ?: return null
        val settings = _settings.value
        val nextAt = computeTargetTimestamp(
            daysFromNow = daysFromNow,
            hour = settings.defaultReminderHour,
            minute = settings.defaultReminderMinute
        )
        val updated = existing.copy(
            status = ItemStatus.ACTIVE,
            completedAt = null,
            currentStageIndex = 0,
            nextTriggerAt = nextAt
        )
        updateItem(updated)
        return updated
    }

    fun advanceOrCompleteTopic(id: Long): ReminderItem? {
        val existing = getItemById(id) ?: return null
        val settings = _settings.value
        if (existing.hasNextStage) {
            val nextIdx = existing.currentStageIndex + 1
            val currentDay = existing.stageOffsets.getOrElse(existing.currentStageIndex) { 1 }
            val nextDay = existing.stageOffsets.getOrElse(nextIdx) { currentDay + 7 }
            val deltaDays = (nextDay - currentDay).coerceAtLeast(1)
            val updated = existing.copy(
                currentStageIndex = nextIdx,
                nextTriggerAt = computeTargetTimestamp(
                    daysFromNow = deltaDays,
                    hour = settings.defaultReminderHour,
                    minute = settings.defaultReminderMinute
                ),
                reviewCount = existing.reviewCount + 1
            )
            updateItem(updated)
            return updated
        } else {
            return completeItem(id)
        }
    }

    fun rescheduleForDays(id: Long, daysFromNow: Int): ReminderItem? {
        val existing = getItemById(id) ?: return null
        val settings = _settings.value
        val updated = existing.copy(
            status = ItemStatus.ACTIVE,
            completedAt = null,
            nextTriggerAt = computeTargetTimestamp(
                daysFromNow = daysFromNow,
                hour = settings.defaultReminderHour,
                minute = settings.defaultReminderMinute
            ),
            reviewCount = existing.reviewCount + 1
        )
        updateItem(updated)
        return updated
    }

    fun snoozeMinutes(id: Long, minutes: Int): ReminderItem? {
        val existing = getItemById(id) ?: return null
        val updated = existing.copy(
            status = ItemStatus.ACTIVE,
            completedAt = null,
            nextTriggerAt = System.currentTimeMillis() + minutes * 60_000L
        )
        updateItem(updated)
        return updated
    }

    fun updateSettings(transform: (ReminderSettings) -> ReminderSettings): ReminderSettings {
        val updated = transform(_settings.value)
        prefs.edit()
            .putBoolean(KEY_MORNING_ENABLED, updated.morningBriefingEnabled)
            .putInt(KEY_MORNING_HOUR, updated.morningHour)
            .putInt(KEY_MORNING_MINUTE, updated.morningMinute)
            .putBoolean(KEY_PERSISTENT_ENABLED, updated.persistentNotificationEnabled)
            .putInt(KEY_DEFAULT_HOUR, updated.defaultReminderHour)
            .putInt(KEY_DEFAULT_MINUTE, updated.defaultReminderMinute)
            .apply()
        _settings.value = updated
        return updated
    }

    private fun loadSettings(): ReminderSettings {
        return ReminderSettings(
            morningBriefingEnabled = prefs.getBoolean(KEY_MORNING_ENABLED, true),
            morningHour = prefs.getInt(KEY_MORNING_HOUR, 8),
            morningMinute = prefs.getInt(KEY_MORNING_MINUTE, 0),
            persistentNotificationEnabled = prefs.getBoolean(KEY_PERSISTENT_ENABLED, true),
            defaultReminderHour = prefs.getInt(KEY_DEFAULT_HOUR, 9),
            defaultReminderMinute = prefs.getInt(KEY_DEFAULT_MINUTE, 0)
        )
    }

    private fun ReminderItem.toContentValues(): ContentValues = ContentValues().apply {
        put("title", title)
        put("notes", notes)
        put("type", type.name)
        put("preset", preset.name)
        put("stage_offsets", stageOffsets.joinToString(","))
        put("current_stage_index", currentStageIndex)
        put("next_trigger_at", nextTriggerAt)
        put("created_at", createdAt)
        if (completedAt != null) put("completed_at", completedAt) else putNull("completed_at")
        put("status", status.name)
        put("review_count", reviewCount)
    }

    private fun Cursor.toReminderItem(): ReminderItem {
        val offsetsRaw = getString(getColumnIndexOrThrow("stage_offsets"))
        val offsets = offsetsRaw.split(",").mapNotNull { it.trim().toIntOrNull() }
        val completedIdx = getColumnIndexOrThrow("completed_at")
        return ReminderItem(
            id = getLong(getColumnIndexOrThrow("id")),
            title = getString(getColumnIndexOrThrow("title")),
            notes = getString(getColumnIndexOrThrow("notes")),
            type = runCatching { ItemType.valueOf(getString(getColumnIndexOrThrow("type"))) }
                .getOrDefault(ItemType.TOPIC),
            preset = runCatching { ReminderPreset.valueOf(getString(getColumnIndexOrThrow("preset"))) }
                .getOrDefault(ReminderPreset.NEXT_DAY_AND_WEEK),
            stageOffsets = offsets,
            currentStageIndex = getInt(getColumnIndexOrThrow("current_stage_index")),
            nextTriggerAt = getLong(getColumnIndexOrThrow("next_trigger_at")),
            createdAt = getLong(getColumnIndexOrThrow("created_at")),
            completedAt = if (isNull(completedIdx)) null else getLong(completedIdx),
            status = runCatching { ItemStatus.valueOf(getString(getColumnIndexOrThrow("status"))) }
                .getOrDefault(ItemStatus.ACTIVE),
            reviewCount = getInt(getColumnIndexOrThrow("review_count"))
        )
    }

    companion object {
        private const val KEY_MORNING_ENABLED = "morning_enabled"
        private const val KEY_MORNING_HOUR = "morning_hour"
        private const val KEY_MORNING_MINUTE = "morning_minute"
        private const val KEY_PERSISTENT_ENABLED = "persistent_enabled"
        private const val KEY_DEFAULT_HOUR = "default_hour"
        private const val KEY_DEFAULT_MINUTE = "default_minute"

        @Volatile
        private var instance: ReminderRepository? = null

        fun getInstance(context: Context): ReminderRepository {
            return instance ?: synchronized(this) {
                instance ?: ReminderRepository(context).also { instance = it }
            }
        }

        fun computeTargetTimestamp(daysFromNow: Int, hour: Int, minute: Int): Long {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, daysFromNow)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return cal.timeInMillis
        }
    }
}
