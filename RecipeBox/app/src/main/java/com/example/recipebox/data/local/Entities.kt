package com.example.recipebox.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val name: String,
    val thumbnail: String,
    val description: String
)

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val thumbnail: String,
    val category: String?
)

@Entity(
    tableName = "recipe_details",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class RecipeDetailsEntity(
    @PrimaryKey val recipeId: String,
    val area: String?,
    val instructions: String,
    val tags: String?,
    val youtubeUrl: String?,
    val cachedAt: Long,
    val lastViewedAt: Long? = null
)

@Entity(
    tableName = "ingredients",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId")]
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: String,
    val name: String,
    val measure: String
)

@Entity(
    tableName = "favorites",
    primaryKeys = ["userId", "recipeId"],
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId")]
)
data class FavoriteEntity(
    val userId: String,
    val recipeId: String,
    val note: String,
    val rating: Int,
    val savedAt: Long
)

@Entity(
    tableName = "plan_entries",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId"), Index(value = ["userId", "epochDay"])]
)
data class PlanEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val recipeId: String,
    val epochDay: Long,
    val slot: String
)

@Entity(tableName = "shopping_items", indices = [Index("userId")])
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val name: String,
    val measure: String,
    val checked: Boolean,
    val fromPlan: Boolean
)

@Entity(tableName = "sync_meta")
data class SyncMetaEntity(
    @PrimaryKey val syncKey: String,
    val syncedAt: Long
)
