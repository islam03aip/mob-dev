package com.example.habittracker.data

import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        Result.failure(Exception("No internet connection. Check your network and try again."))
    } catch (e: HttpException) {
        Result.failure(Exception("Server error (${e.code()}). Please try again later."))
    } catch (e: Exception) {
        Result.failure(Exception("Something went wrong while loading data."))
    }
