package com.example.recipebox.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface MealApi {
    @GET("categories.php")
    suspend fun getCategories(): CategoriesResponse

    @GET("filter.php")
    suspend fun filterByCategory(@Query("c") category: String): MealSummariesResponse

    @GET("search.php")
    suspend fun search(@Query("s") query: String): MealsResponse

    @GET("lookup.php")
    suspend fun lookup(@Query("i") id: String): MealsResponse

    @GET("random.php")
    suspend fun random(): MealsResponse
}
