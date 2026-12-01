package com.example.recipebox.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recipebox.AppContainer
import com.example.recipebox.RecipeBoxApp

private fun CreationExtras.container(): AppContainer =
    (this[APPLICATION_KEY] as RecipeBoxApp).container

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { SessionViewModel(container().authRepository) }
        initializer { AuthViewModel(container().authRepository) }
        initializer { DiscoverViewModel(container().recipeRepository) }
        initializer {
            val c = container()
            RecipeDetailViewModel(
                createSavedStateHandle(),
                c.recipeRepository,
                c.favoritesRepository,
                c.plannerRepository,
                c.shoppingRepository,
                c.authRepository
            )
        }
        initializer { FavoritesViewModel(container().favoritesRepository, container().authRepository) }
        initializer { PlannerViewModel(container().plannerRepository, container().authRepository) }
        initializer { ShoppingViewModel(container().shoppingRepository, container().authRepository) }
        initializer {
            val c = container()
            ProfileViewModel(
                c.authRepository,
                c.favoritesRepository,
                c.plannerRepository,
                c.shoppingRepository,
                c.workScheduler
            )
        }
    }
}
