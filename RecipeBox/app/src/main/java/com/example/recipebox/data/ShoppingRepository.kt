package com.example.recipebox.data

import com.example.recipebox.data.local.IngredientEntity
import com.example.recipebox.data.local.RecipeDao
import com.example.recipebox.data.local.ShoppingItemEntity
import com.example.recipebox.data.local.UserDataDao
import com.example.recipebox.data.local.toModel
import com.example.recipebox.model.ShoppingGeneration
import com.example.recipebox.model.ShoppingItem
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ShoppingRepository(private val userDao: UserDataDao, private val recipeDao: RecipeDao) {
    fun observe(userId: String): Flow<List<ShoppingItem>> =
        userDao.observeShopping(userId).map { list -> list.map { it.toModel() } }

    fun observeOpenCount(userId: String): Flow<Int> = userDao.observeOpenShoppingCount(userId)

    suspend fun addManual(userId: String, name: String, measure: String): Boolean {
        val existing = userDao.getShoppingNames(userId).map { it.trim().lowercase() }
        if (name.trim().lowercase() in existing) return false
        userDao.insertShoppingItem(
            ShoppingItemEntity(
                userId = userId,
                name = name.trim(),
                measure = measure.trim(),
                checked = false,
                fromPlan = false
            )
        )
        return true
    }

    suspend fun setChecked(userId: String, id: Long, checked: Boolean) {
        userDao.setShoppingChecked(userId, id, checked)
    }

    suspend fun remove(userId: String, id: Long) {
        userDao.deleteShoppingItem(userId, id)
    }

    suspend fun clearChecked(userId: String) {
        userDao.deleteCheckedShopping(userId)
    }

    suspend fun addRecipeIngredients(userId: String, recipeId: String): Int =
        addAggregated(userId, recipeDao.getIngredients(listOf(recipeId)))

    suspend fun generateFromPlan(userId: String, start: LocalDate, days: Int): ShoppingGeneration {
        val ids = userDao.getPlannedRecipeIds(
            userId,
            start.toEpochDay(),
            start.plusDays(days - 1L).toEpochDay()
        )
        if (ids.isEmpty()) return ShoppingGeneration(0, 0)
        val added = addAggregated(userId, recipeDao.getIngredients(ids))
        return ShoppingGeneration(ids.size, added)
    }

    private suspend fun addAggregated(userId: String, ingredients: List<IngredientEntity>): Int {
        val existing = userDao.getShoppingNames(userId).map { it.trim().lowercase() }.toSet()
        val items = ingredients
            .groupBy { it.name.trim().lowercase() }
            .filterKeys { it !in existing }
            .map { (_, list) ->
                ShoppingItemEntity(
                    userId = userId,
                    name = list.first().name.trim(),
                    measure = list.map { it.measure.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(" + "),
                    checked = false,
                    fromPlan = true
                )
            }
        if (items.isNotEmpty()) userDao.insertShoppingItems(items)
        return items.size
    }
}
