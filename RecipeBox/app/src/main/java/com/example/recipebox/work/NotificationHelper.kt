package com.example.recipebox.work

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.recipebox.MainActivity
import com.example.recipebox.R
import com.example.recipebox.model.Recipe

object NotificationHelper {
    const val CHANNEL_DAILY_RECIPE = "daily_recipe"
    const val CHANNEL_PLANNER = "planner_reminder"
    const val EXTRA_RECIPE_ID = "recipe_id"

    private const val ID_DAILY_RECIPE = 1001
    private const val ID_PLANNER = 1002

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_DAILY_RECIPE, "Daily recipe idea", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A new recipe suggestion delivered once a day"
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_PLANNER, "Meal plan reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "A reminder of the meals you planned for today"
            }
        )
    }

    fun canNotify(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun showDailyRecipe(context: Context, recipe: Recipe) {
        val text = listOfNotNull(recipe.name, recipe.category).joinToString(" • ")
        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY_RECIPE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Today's recipe idea")
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, ID_DAILY_RECIPE, recipe.id))
            .build()
        notify(context, ID_DAILY_RECIPE, notification)
    }

    fun showPlannerReminder(context: Context, lines: List<String>) {
        val notification = NotificationCompat.Builder(context, CHANNEL_PLANNER)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Today's meal plan")
            .setContentText(lines.joinToString("; "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, ID_PLANNER, null))
            .build()
        notify(context, ID_PLANNER, notification)
    }

    private fun openAppIntent(context: Context, requestCode: Int, recipeId: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (recipeId != null) putExtra(EXTRA_RECIPE_ID, recipeId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    private fun notify(context: Context, id: Int, notification: android.app.Notification) {
        if (!canNotify(context)) return
        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
