package com.example.recipebox.model

import java.time.LocalDate

data class Category(val name: String, val thumbnail: String, val description: String)

data class Recipe(val id: String, val name: String, val thumbnail: String, val category: String?)

data class Ingredient(val name: String, val measure: String)

data class RecipeDetails(
    val recipe: Recipe,
    val area: String?,
    val instructions: String,
    val tags: List<String>,
    val youtubeUrl: String?,
    val ingredients: List<Ingredient>,
    val hasDetails: Boolean
)

data class FavoriteItem(val recipe: Recipe, val note: String, val rating: Int, val savedAt: Long)

enum class MealSlot(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner")
}

data class PlanItem(val id: Long, val recipe: Recipe, val date: LocalDate, val slot: MealSlot)

data class DayPlan(val date: LocalDate, val items: List<PlanItem>)

data class ShoppingItem(
    val id: Long,
    val name: String,
    val measure: String,
    val checked: Boolean,
    val fromPlan: Boolean
)

data class ShoppingGeneration(val recipes: Int, val added: Int)

data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String,
    val createdAt: Long?,
    val lastSignInAt: Long?,
    val emailVerified: Boolean
)
