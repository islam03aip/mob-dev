package com.example.recipebox.data.local

import com.example.recipebox.model.FavoriteItem
import com.example.recipebox.model.MealSlot
import com.example.recipebox.model.PlanItem
import com.example.recipebox.model.Recipe
import com.example.recipebox.model.RecipeDetails
import com.example.recipebox.model.Ingredient
import com.example.recipebox.model.ShoppingItem
import java.time.LocalDate

fun RecipeEntity.toModel() = Recipe(id, name, thumbnail, category)

fun RecipeFull.toModel() = RecipeDetails(
    recipe = recipe.toModel(),
    area = details?.area,
    instructions = details?.instructions.orEmpty(),
    tags = details?.tags.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() },
    youtubeUrl = details?.youtubeUrl,
    ingredients = ingredients.sortedBy { it.id }.map { Ingredient(it.name, it.measure) },
    hasDetails = details != null
)

fun FavoriteWithRecipe.toModel() = FavoriteItem(recipe.toModel(), favorite.note, favorite.rating, favorite.savedAt)

fun PlanEntryWithRecipe.toModel() = PlanItem(
    id = entry.id,
    recipe = recipe.toModel(),
    date = LocalDate.ofEpochDay(entry.epochDay),
    slot = MealSlot.entries.firstOrNull { it.name == entry.slot } ?: MealSlot.DINNER
)

fun ShoppingItemEntity.toModel() = ShoppingItem(id, name, measure, checked, fromPlan)
