package com.example.habittracker.data

import com.example.habittracker.data.local.ActivityEntity
import com.example.habittracker.data.local.CompletionEntity
import com.example.habittracker.data.local.HabitDao
import com.example.habittracker.data.local.HabitEntity
import com.example.habittracker.data.local.toEntity
import com.example.habittracker.data.local.toModel
import com.example.habittracker.model.ActivityEntry
import com.example.habittracker.model.DeletedHabit
import com.example.habittracker.model.Habit
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HabitRepository(private val dao: HabitDao) {
    val habits: Flow<List<Habit>> = dao.observeHabits().map { list -> list.map { it.toModel() } }

    val completions: Flow<Map<Long, Set<LocalDate>>> = dao.observeCompletions().map { list ->
        list.groupBy({ it.habitId }, { LocalDate.ofEpochDay(it.epochDay) })
            .mapValues { it.value.toSet() }
    }

    val activity: Flow<List<ActivityEntry>> = dao.observeActivity().map { list ->
        list.map { ActivityEntry(it.id, it.message, it.timestamp) }
    }

    suspend fun add(name: String, goal: String) {
        val clean = name.trim()
        dao.insertHabit(HabitEntity(name = clean, goal = goal.trim(), createdAt = System.currentTimeMillis()))
        log("Created \"$clean\"")
    }

    suspend fun update(id: Long, name: String, goal: String) {
        val old = dao.getHabit(id) ?: return
        val clean = name.trim()
        dao.updateHabit(old.copy(name = clean, goal = goal.trim()))
        log("Edited \"$clean\"")
    }

    suspend fun toggle(id: Long, date: LocalDate) {
        val habit = dao.getHabit(id) ?: return
        val suffix = if (date == LocalDate.now()) "" else " for $date"
        if (dao.deleteCompletion(id, date.toEpochDay()) > 0) {
            log("Unchecked \"${habit.name}\"$suffix")
        } else {
            dao.insertCompletion(CompletionEntity(id, date.toEpochDay()))
            log("Completed \"${habit.name}\"$suffix")
        }
    }

    suspend fun delete(id: Long): DeletedHabit? {
        val habit = dao.getHabit(id) ?: return null
        val dates = dao.getCompletions(id).map { LocalDate.ofEpochDay(it.epochDay) }.toSet()
        dao.deleteHabit(id)
        log("Deleted \"${habit.name}\"")
        return DeletedHabit(habit.toModel(), dates)
    }

    suspend fun restore(deleted: DeletedHabit) {
        dao.upsertHabit(deleted.habit.toEntity())
        dao.insertCompletions(deleted.dates.map { CompletionEntity(deleted.habit.id, it.toEpochDay()) })
        log("Restored \"${deleted.habit.name}\"")
    }

    suspend fun clearActivity() {
        dao.clearActivity()
    }

    private suspend fun log(message: String) {
        dao.insertActivity(ActivityEntity(message = message, timestamp = System.currentTimeMillis()))
    }
}
