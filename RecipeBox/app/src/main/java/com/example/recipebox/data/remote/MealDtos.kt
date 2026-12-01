package com.example.recipebox.data.remote

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import java.lang.reflect.Type

data class CategoriesResponse(
    @SerializedName("categories") val categories: List<CategoryDto>?
)

data class CategoryDto(
    @SerializedName("idCategory") val id: String,
    @SerializedName("strCategory") val name: String,
    @SerializedName("strCategoryThumb") val thumbnail: String?,
    @SerializedName("strCategoryDescription") val description: String?
)

data class MealSummariesResponse(
    @SerializedName("meals") val meals: List<MealSummaryDto>?
)

data class MealSummaryDto(
    @SerializedName("idMeal") val id: String,
    @SerializedName("strMeal") val name: String,
    @SerializedName("strMealThumb") val thumbnail: String?
)

data class MealsResponse(
    @SerializedName("meals") val meals: List<MealDto>?
)

data class IngredientDto(val name: String, val measure: String)

data class MealDto(
    val id: String,
    val name: String,
    val category: String?,
    val area: String?,
    val instructions: String?,
    val thumbnail: String?,
    val tags: String?,
    val youtube: String?,
    val ingredients: List<IngredientDto>
)

class MealDtoDeserializer : JsonDeserializer<MealDto> {
    override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): MealDto {
        val obj = json.asJsonObject

        fun text(key: String): String? {
            val element = obj.get(key)
            if (element == null || element.isJsonNull) return null
            return element.asString.trim().ifEmpty { null }
        }

        val ingredients = (1..20).mapNotNull { index ->
            val name = text("strIngredient$index") ?: return@mapNotNull null
            IngredientDto(name, text("strMeasure$index").orEmpty())
        }

        return MealDto(
            id = text("idMeal").orEmpty(),
            name = text("strMeal").orEmpty(),
            category = text("strCategory"),
            area = text("strArea"),
            instructions = text("strInstructions"),
            thumbnail = text("strMealThumb"),
            tags = text("strTags"),
            youtube = text("strYoutube"),
            ingredients = ingredients
        )
    }
}
