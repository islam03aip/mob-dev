package com.example.recipebox.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkScheduler(context: Context) {
    private val workManager = WorkManager.getInstance(context)

    val dailyRecipeEnabled: Flow<Boolean> = isActive(DAILY_RECIPE_WORK)
    val plannerReminderEnabled: Flow<Boolean> = isActive(PLANNER_REMINDER_WORK)

    fun enableDailyRecipe() {
        val request = PeriodicWorkRequestBuilder<DailyRecipeWorker>(24, TimeUnit.HOURS)
            .setConstraints(networkConstraints())
            .setInitialDelay(millisUntil(9), TimeUnit.MILLISECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(DAILY_RECIPE_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun disableDailyRecipe() {
        workManager.cancelUniqueWork(DAILY_RECIPE_WORK)
    }

    fun enablePlannerReminder() {
        val request = PeriodicWorkRequestBuilder<PlannerReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(millisUntil(8), TimeUnit.MILLISECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(PLANNER_REMINDER_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun disablePlannerReminder() {
        workManager.cancelUniqueWork(PLANNER_REMINDER_WORK)
    }

    fun fetchRecipeIdeaNow() {
        val request = OneTimeWorkRequestBuilder<DailyRecipeWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniqueWork(RECIPE_IDEA_NOW_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelAll() {
        disableDailyRecipe()
        disablePlannerReminder()
        workManager.cancelUniqueWork(RECIPE_IDEA_NOW_WORK)
    }

    private fun isActive(name: String): Flow<Boolean> =
        workManager.getWorkInfosForUniqueWorkFlow(name).map { infos -> infos.any { !it.state.isFinished } }

    private fun networkConstraints(): Constraints =
        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    private fun millisUntil(hour: Int): Long {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(hour, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next).toMillis()
    }

    companion object {
        private const val DAILY_RECIPE_WORK = "daily_recipe_work"
        private const val PLANNER_REMINDER_WORK = "planner_reminder_work"
        private const val RECIPE_IDEA_NOW_WORK = "recipe_idea_now_work"
    }
}
