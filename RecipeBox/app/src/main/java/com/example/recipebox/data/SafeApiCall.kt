package com.example.recipebox.data

import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

class DataException(message: String) : Exception(message)

suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: DataException) {
        Result.failure(e)
    } catch (e: IOException) {
        Result.failure(DataException("No internet connection. Check your network and try again."))
    } catch (e: HttpException) {
        Result.failure(DataException("Server error (${e.code()}). Please try again later."))
    } catch (e: Exception) {
        Result.failure(DataException("Something went wrong while loading data."))
    }
