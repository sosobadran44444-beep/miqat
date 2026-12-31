package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "dhikr_reminders")
data class DhikrReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val dhikrText: String,
    val isEnabled: Boolean = true,
    val scheduleType: String = SCHEDULE_INTERVAL, // "INTERVAL" or "DAILY_TIME"
    val intervalMinutes: Int = 60,
    val dailyHour: Int = 8,
    val dailyMinute: Int = 0,
    val isCustom: Boolean = false,
    val tasbihCount: Int = 0,
    val voiceEnabled: Boolean = true
) {
    companion object {
        const val SCHEDULE_INTERVAL = "INTERVAL"
        const val SCHEDULE_DAILY_TIME = "DAILY_TIME"
    }
}

@Dao
interface DhikrDao {
    @Query("SELECT * FROM dhikr_reminders ORDER BY id ASC")
    fun observeAllDhikr(): Flow<List<DhikrReminderEntity>>

    @Query("SELECT * FROM dhikr_reminders ORDER BY id ASC")
    suspend fun getAllDhikrOnce(): List<DhikrReminderEntity>

    @Query("SELECT * FROM dhikr_reminders WHERE id = :id LIMIT 1")
    suspend fun getDhikrById(id: Int): DhikrReminderEntity?

    @Query("SELECT COUNT(*) FROM dhikr_reminders")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DhikrReminderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DhikrReminderEntity): Long

    @Update
    suspend fun update(item: DhikrReminderEntity)

    @Query("DELETE FROM dhikr_reminders WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("UPDATE dhikr_reminders SET tasbihCount = tasbihCount + 1 WHERE id = :id")
    suspend fun incrementTasbih(id: Int)

    @Query("UPDATE dhikr_reminders SET tasbihCount = 0 WHERE id = :id")
    suspend fun resetTasbih(id: Int)
}
