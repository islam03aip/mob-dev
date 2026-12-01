package com.example.recipebox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.recipebox.navigation.RecipeBoxRoot
import com.example.recipebox.ui.theme.RecipeBoxTheme
import com.example.recipebox.work.NotificationHelper

class MainActivity : ComponentActivity() {
    private var pendingRecipeId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            pendingRecipeId = intent.getStringExtra(NotificationHelper.EXTRA_RECIPE_ID)
        }
        setContent {
            RecipeBoxTheme {
                RecipeBoxRoot(
                    openRecipeId = pendingRecipeId,
                    onRecipeOpened = { pendingRecipeId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingRecipeId = intent.getStringExtra(NotificationHelper.EXTRA_RECIPE_ID)
    }
}
