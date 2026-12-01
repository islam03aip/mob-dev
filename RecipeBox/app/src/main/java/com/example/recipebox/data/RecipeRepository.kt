package com.example.recipebox.data

import androidx.room.withTransaction
import com.example.recipebox.data.local.AppDatabase
import com.example.recipebox.data.local.CategoryEntity
import com.example.recipebox.data.local.IngredientEntity
import com.example.recipebox.data.local.RecipeDetailsEntity
import com.example.recipebox.data.local.RecipeEntity
import com.example.recipebox.data.local.SyncMetaEntity
import com.example.recipebox.data.local.toModel
import com.example.recipebox.data.remote.MealApi
import com.example.recipebox.data.remote.MealDto
import com.example.recipebox.model.Category
import com.example.recipebox.model.Recipe
import com.example.recipebox.model.RecipeDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RecipeRepository(private val db: AppDatabase, private val api: MealApi) {
    private val dao = db.recipeDao()

    fun observeCategories(): Flow<List<Category>> =
        dao.observeCategories().map { list -> list.map { Category(it.name, it.thumbnail, it.description) } }

    fun observeRecipes(category: String?, query: String): Flow<List<Recipe>> =
        dao.observeRecipes(category, query).map { list -> list.map { it.toModel() } }

    fun observeRecent(): Flow<List<Recipe>> =
        dao.observeRecent().map { list -> list.map { it.toModel() } }

    fun observeRecipe(id: String): Flow<RecipeDetails?> =
        dao.observeRecipe(id).map { it?.toModel() }

    suspend fun refreshCategories(force: Boolean): Result<Unit> {
        if (!force && !isStale(KEY_CATEGORIES, CATEGORIES_TTL)) return Result.success(Unit)
        return safeApiCall {
            val response = api.getCategories()
            dao.upsertCategories(
                response.categories.orEmpty().map {
                    CategoryEntity(it.name, it.thumbnail.orEmpty(), it.description.orEmpty())
                }
            )
            markSynced(KEY_CATEGORIES)
        }
    }

    suspend fun refreshCategory(category: String, force: Boolean): Result<Unit> {
        val key = "category:$category"
        if (!force && !isStale(key, LIST_TTL)) return Result.success(Unit)
        return safeApiCall {
            val response = api.filterByCategory(category)
            dao.upsertRecipes(
                response.meals.orEmpty().map {
                    RecipeEntity(it.id, it.name, it.thumbnail.orEmpty(), category)
                }
            )
            markSynced(key)
        }
    }

    suspend fun search(query: String, force: Boolean): Result<Unit> {
        val key = "search:${query.lowercase()}"
        if (!force && !isStale(key, LIST_TTL)) return Result.success(Unit)
        return safeApiCall {
            saveMeals(api.search(query).meals.orEmpty())
            markSynced(key)
        }
    }

    suspend fun refreshDetails(id: String, force: Boolean): Result<Unit> {
        val key = "details:$id"
        val cached = dao.getDetails(id) != null
        if (cached && !force && !isStale(key, DETAILS_TTL)) return Result.success(Unit)
        return safeApiCall {
            val meal = api.lookup(id).meals?.firstOrNull() ?: throw DataException("Recipe not found")
            saveMeals(listOf(meal))
            markSynced(key)
        }
    }

    suspend fun fetchRandomRecipe(): Result<Recipe> = safeApiCall {
        val meal = api.random().meals?.firstOrNull() ?: throw DataException("No recipe received")
        saveMeals(listOf(meal))
        Recipe(meal.id, meal.name, meal.thumbnail.orEmpty(), meal.category)
    }

    suspend fun markViewed(id: String) {
        dao.markViewed(id, System.currentTimeMillis())
    }

    private suspend fun saveMeals(meals: List<MealDto>) {
        db.withTransaction {
            meals.forEach { meal ->
                val previous = dao.getDetails(meal.id)
                dao.upsertRecipes(
                    listOf(RecipeEntity(meal.id, meal.name, meal.thumbnail.orEmpty(), meal.category))
                )
                dao.upsertDetails(
                    RecipeDetailsEntity(
                        recipeId = meal.id,
                        area = meal.area,
                        instructions = meal.instructions.orEmpty(),
                        tags = meal.tags,
                        youtubeUrl = meal.youtube,
                        cachedAt = System.currentTimeMillis(),
                        lastViewedAt = previous?.lastViewedAt
                    )
                )
                dao.deleteIngredients(meal.id)
                dao.insertIngredients(
                    meal.ingredients.map {
                        IngredientEntity(recipeId = meal.id, name = it.name, measure = it.measure)
                    }
                )
            }
        }
    }

    private suspend fun isStale(key: String, ttl: Long): Boolean {
        val meta = dao.getSync(key) ?: return true
        return System.currentTimeMillis() - meta.syncedAt > ttl
    }

    private suspend fun markSynced(key: String) {
        dao.upsertSync(SyncMetaEntity(key, System.currentTimeMillis()))
    }

    companion object {
        private const val KEY_CATEGORIES = "categories"
        private const val HOUR = 60L * 60L * 1000L
        private const val CATEGORIES_TTL = 24 * HOUR
        private const val LIST_TTL = 6 * HOUR
        private const val DETAILS_TTL = 24 * HOUR
    }
}
