package com.example.habittracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAt, id")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM completions")
    fun observeCompletions(): Flow<List<CompletionEntity>>

    @Query("SELECT * FROM activity ORDER BY timestamp DESC, id DESC LIMIT 100")
    fun observeActivity(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabit(id: Long): HabitEntity?

    @Query("SELECT * FROM completions WHERE habitId = :id")
    suspend fun getCompletions(id: Long): List<CompletionEntity>

    @Insert
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: CompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletions(completions: List<CompletionEntity>)

    @Query("DELETE FROM completions WHERE habitId = :id AND epochDay = :epochDay")
    suspend fun deleteCompletion(id: Long, epochDay: Long): Int

    @Insert
    suspend fun insertActivity(entry: ActivityEntity)

    @Query("DELETE FROM activity")
    suspend fun clearActivity()
}
