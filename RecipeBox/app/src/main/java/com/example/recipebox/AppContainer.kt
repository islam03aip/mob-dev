package com.example.recipebox

import android.content.Context
import com.example.recipebox.data.AuthRepository
import com.example.recipebox.data.FavoritesRepository
import com.example.recipebox.data.PlannerRepository
import com.example.recipebox.data.RecipeRepository
import com.example.recipebox.data.ShoppingRepository
import com.example.recipebox.data.local.AppDatabase
import com.example.recipebox.data.remote.ApiClient
import com.example.recipebox.work.WorkScheduler
import com.google.firebase.auth.FirebaseAuth

class AppContainer(context: Context) {
    private val database = AppDatabase.get(context)

    val authRepository = AuthRepository(FirebaseAuth.getInstance())
    val recipeRepository = RecipeRepository(database, ApiClient.mealApi)
    val favoritesRepository = FavoritesRepository(database.userDataDao())
    val plannerRepository = PlannerRepository(database.userDataDao())
    val shoppingRepository = ShoppingRepository(database.userDataDao(), database.recipeDao())
    val workScheduler = WorkScheduler(context)
}
