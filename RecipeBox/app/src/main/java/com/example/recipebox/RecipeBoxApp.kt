package com.example.recipebox

import android.app.Application
import com.example.recipebox.work.NotificationHelper

class RecipeBoxApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
