package com.example.recipebox.data

import com.example.recipebox.data.local.FavoriteEntity
import com.example.recipebox.data.local.UserDataDao
import com.example.recipebox.data.local.toModel
import com.example.recipebox.model.FavoriteItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FavoritesRepository(private val dao: UserDataDao) {
    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> =
        dao.observeFavorites(userId).map { list -> list.map { it.toModel() } }

    fun observeIsFavorite(userId: String, recipeId: String): Flow<Boolean> =
        dao.observeFavoriteCount(userId, recipeId).map { it > 0 }

    fun observeCount(userId: String): Flow<Int> = dao.observeTotalFavorites(userId)

    suspend fun add(userId: String, recipeId: String) {
        dao.insertFavorite(FavoriteEntity(userId, recipeId, "", 0, System.currentTimeMillis()))
    }

    suspend fun update(userId: String, recipeId: String, note: String, rating: Int) {
        dao.updateFavorite(userId, recipeId, note.trim(), rating)
    }

    suspend fun remove(userId: String, recipeId: String) {
        dao.deleteFavorite(userId, recipeId)
    }
}
