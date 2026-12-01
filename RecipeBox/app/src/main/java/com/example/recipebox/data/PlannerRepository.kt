package com.example.recipebox.data

import com.example.recipebox.data.local.PlanEntryEntity
import com.example.recipebox.data.local.UserDataDao
import com.example.recipebox.data.local.toModel
import com.example.recipebox.model.MealSlot
import com.example.recipebox.model.PlanItem
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlannerRepository(private val dao: UserDataDao) {
    fun observeWeek(userId: String, start: LocalDate, days: Int): Flow<List<PlanItem>> =
        dao.observePlan(userId, start.toEpochDay(), start.plusDays(days - 1L).toEpochDay())
            .map { list -> list.map { it.toModel() } }

    fun observeCount(userId: String, start: LocalDate, days: Int): Flow<Int> =
        dao.observePlanCount(userId, start.toEpochDay(), start.plusDays(days - 1L).toEpochDay())

    suspend fun getForDay(userId: String, date: LocalDate): List<PlanItem> =
        dao.getPlanForDay(userId, date.toEpochDay()).map { it.toModel() }

    suspend fun add(userId: String, recipeId: String, date: LocalDate, slot: MealSlot) {
        dao.insertPlanEntry(PlanEntryEntity(userId = userId, recipeId = recipeId, epochDay = date.toEpochDay(), slot = slot.name))
    }

    suspend fun update(userId: String, id: Long, date: LocalDate, slot: MealSlot) {
        dao.updatePlanEntry(userId, id, date.toEpochDay(), slot.name)
    }

    suspend fun remove(userId: String, id: Long) {
        dao.deletePlanEntry(userId, id)
    }
}
