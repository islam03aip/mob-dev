package com.example.recipebox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Query("SELECT * FROM categories ORDER BY name")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Upsert
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query(
        "SELECT * FROM recipes WHERE (:category IS NULL OR category = :category) " +
            "AND name LIKE '%' || :query || '%' ORDER BY name"
    )
    fun observeRecipes(category: String?, query: String): Flow<List<RecipeEntity>>

    @Upsert
    suspend fun upsertRecipes(recipes: List<RecipeEntity>)

    @Upsert
    suspend fun upsertDetails(details: RecipeDetailsEntity)

    @Query("SELECT * FROM recipe_details WHERE recipeId = :id")
    suspend fun getDetails(id: String): RecipeDetailsEntity?

    @Query("DELETE FROM ingredients WHERE recipeId = :id")
    suspend fun deleteIngredients(id: String)

    @Insert
    suspend fun insertIngredients(ingredients: List<IngredientEntity>)

    @Query("SELECT * FROM ingredients WHERE recipeId IN (:ids)")
    suspend fun getIngredients(ids: List<String>): List<IngredientEntity>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    fun observeRecipe(id: String): Flow<RecipeFull?>

    @Query("UPDATE recipe_details SET lastViewedAt = :time WHERE recipeId = :id")
    suspend fun markViewed(id: String, time: Long)

    @Query(
        "SELECT r.* FROM recipes r INNER JOIN recipe_details d ON d.recipeId = r.id " +
            "WHERE d.lastViewedAt IS NOT NULL ORDER BY d.lastViewedAt DESC LIMIT 10"
    )
    fun observeRecent(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM sync_meta WHERE syncKey = :key")
    suspend fun getSync(key: String): SyncMetaEntity?

    @Upsert
    suspend fun upsertSync(meta: SyncMetaEntity)
}

@Dao
interface UserDataDao {
    @Transaction
    @Query("SELECT * FROM favorites WHERE userId = :userId ORDER BY savedAt DESC")
    fun observeFavorites(userId: String): Flow<List<FavoriteWithRecipe>>

    @Query("SELECT COUNT(*) FROM favorites WHERE userId = :userId AND recipeId = :recipeId")
    fun observeFavoriteCount(userId: String, recipeId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM favorites WHERE userId = :userId")
    fun observeTotalFavorites(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("UPDATE favorites SET note = :note, rating = :rating WHERE userId = :userId AND recipeId = :recipeId")
    suspend fun updateFavorite(userId: String, recipeId: String, note: String, rating: Int)

    @Query("DELETE FROM favorites WHERE userId = :userId AND recipeId = :recipeId")
    suspend fun deleteFavorite(userId: String, recipeId: String)

    @Transaction
    @Query(
        "SELECT * FROM plan_entries WHERE userId = :userId AND epochDay BETWEEN :from AND :to " +
            "ORDER BY epochDay, id"
    )
    fun observePlan(userId: String, from: Long, to: Long): Flow<List<PlanEntryWithRecipe>>

    @Transaction
    @Query("SELECT * FROM plan_entries WHERE userId = :userId AND epochDay = :epochDay ORDER BY id")
    suspend fun getPlanForDay(userId: String, epochDay: Long): List<PlanEntryWithRecipe>

    @Query("SELECT COUNT(*) FROM plan_entries WHERE userId = :userId AND epochDay BETWEEN :from AND :to")
    fun observePlanCount(userId: String, from: Long, to: Long): Flow<Int>

    @Query("SELECT DISTINCT recipeId FROM plan_entries WHERE userId = :userId AND epochDay BETWEEN :from AND :to")
    suspend fun getPlannedRecipeIds(userId: String, from: Long, to: Long): List<String>

    @Insert
    suspend fun insertPlanEntry(entry: PlanEntryEntity): Long

    @Query("UPDATE plan_entries SET epochDay = :epochDay, slot = :slot WHERE id = :id AND userId = :userId")
    suspend fun updatePlanEntry(userId: String, id: Long, epochDay: Long, slot: String)

    @Query("DELETE FROM plan_entries WHERE id = :id AND userId = :userId")
    suspend fun deletePlanEntry(userId: String, id: Long)

    @Query("SELECT * FROM shopping_items WHERE userId = :userId ORDER BY checked, name COLLATE NOCASE")
    fun observeShopping(userId: String): Flow<List<ShoppingItemEntity>>

    @Query("SELECT COUNT(*) FROM shopping_items WHERE userId = :userId AND checked = 0")
    fun observeOpenShoppingCount(userId: String): Flow<Int>

    @Query("SELECT name FROM shopping_items WHERE userId = :userId")
    suspend fun getShoppingNames(userId: String): List<String>

    @Insert
    suspend fun insertShoppingItem(item: ShoppingItemEntity)

    @Insert
    suspend fun insertShoppingItems(items: List<ShoppingItemEntity>)

    @Query("UPDATE shopping_items SET checked = :checked WHERE id = :id AND userId = :userId")
    suspend fun setShoppingChecked(userId: String, id: Long, checked: Boolean)

    @Query("DELETE FROM shopping_items WHERE id = :id AND userId = :userId")
    suspend fun deleteShoppingItem(userId: String, id: Long)

    @Query("DELETE FROM shopping_items WHERE userId = :userId AND checked = 1")
    suspend fun deleteCheckedShopping(userId: String)
}
