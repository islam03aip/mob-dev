package com.example.recipebox.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class RecipeFull(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumn = "id", entityColumn = "recipeId")
    val details: RecipeDetailsEntity?,
    @Relation(parentColumn = "id", entityColumn = "recipeId")
    val ingredients: List<IngredientEntity>
)

data class FavoriteWithRecipe(
    @Embedded val favorite: FavoriteEntity,
    @Relation(parentColumn = "recipeId", entityColumn = "id")
    val recipe: RecipeEntity
)

data class PlanEntryWithRecipe(
    @Embedded val entry: PlanEntryEntity,
    @Relation(parentColumn = "recipeId", entityColumn = "id")
    val recipe: RecipeEntity
)
