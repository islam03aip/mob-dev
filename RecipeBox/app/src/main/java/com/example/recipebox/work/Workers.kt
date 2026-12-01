package com.example.recipebox.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.recipebox.RecipeBoxApp
import java.time.LocalDate
import kotlinx.coroutines.CancellationException

private const val MAX_ATTEMPTS = 3

class DailyRecipeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as RecipeBoxApp).container
        if (container.authRepository.currentUid() == null) return Result.success()
        val recipe = container.recipeRepository.fetchRandomRecipe().getOrNull()
        if (recipe != null) {
            NotificationHelper.showDailyRecipe(applicationContext, recipe)
            return Result.success()
        }
        return if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
    }
}

class PlannerReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as RecipeBoxApp).container
        val userId = container.authRepository.currentUid() ?: return Result.success()
        return try {
            val today = container.plannerRepository.getForDay(userId, LocalDate.now())
            if (today.isNotEmpty()) {
                val lines = today.sortedBy { it.slot.ordinal }.map { "${it.slot.label}: ${it.recipe.name}" }
                NotificationHelper.showPlannerReminder(applicationContext, lines)
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }
}
