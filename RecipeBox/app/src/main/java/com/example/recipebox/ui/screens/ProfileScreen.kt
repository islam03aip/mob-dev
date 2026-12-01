package com.example.recipebox.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.recipebox.ui.ProfileUiState
import com.example.recipebox.ui.UiEvent
import com.example.recipebox.ui.components.ConfirmDialog
import com.example.recipebox.ui.components.ErrorBanner
import com.example.recipebox.ui.components.HandleEvents
import com.example.recipebox.ui.components.InfoRow
import com.example.recipebox.ui.components.ScreenTitle
import com.example.recipebox.ui.components.SectionTitle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.Flow

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    events: Flow<UiEvent>,
    snackbarHostState: SnackbarHostState,
    onVisible: () -> Unit,
    onRefresh: () -> Unit,
    onUpdateName: (String) -> String?,
    onSetDailyRecipe: (Boolean) -> Unit,
    onSetPlannerReminder: (Boolean) -> Unit,
    onFetchIdeaNow: () -> Unit,
    onSignOut: () -> Unit,
    onSignIn: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    HandleEvents(events = events, snackbarHostState = snackbarHostState)
    LaunchedEffect(state.user?.uid) { onVisible() }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTitle("Profile")
        val user = state.user
        if (user == null) {
            GuestContent(onSignIn = onSignIn)
        } else {
            AccountContent(
                state = state,
                onRefresh = onRefresh,
                onUpdateName = onUpdateName,
                onSetDailyRecipe = onSetDailyRecipe,
                onSetPlannerReminder = onSetPlannerReminder,
                onFetchIdeaNow = onFetchIdeaNow,
                onSignOut = onSignOut
            )
        }
    }
}

@Composable
private fun GuestContent(onSignIn: (Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("You are browsing as a guest", style = MaterialTheme.typography.titleMedium)
            Text(
                "Guests can search recipes, read full instructions and use everything offline once it has been loaded.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("With an account you can")
            Text("• Save favorites with notes and ratings")
            Text("• Plan meals for the next seven days")
            Text("• Build a shopping list from your plan")
            Text("• Get daily recipe ideas and meal reminders")
            Text("• See your profile data from the server")
        }
    }
    Button(onClick = { onSignIn(false) }, modifier = Modifier.fillMaxWidth()) { Text("Sign in") }
    OutlinedButton(onClick = { onSignIn(true) }, modifier = Modifier.fillMaxWidth()) { Text("Create account") }
}

@Composable
private fun AccountContent(
    state: ProfileUiState,
    onRefresh: () -> Unit,
    onUpdateName: (String) -> String?,
    onSetDailyRecipe: (Boolean) -> Unit,
    onSetPlannerReminder: (Boolean) -> Unit,
    onFetchIdeaNow: () -> Unit,
    onSignOut: () -> Unit
) {
    val user = state.user ?: return
    val context = LocalContext.current
    val formatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm") }
    fun format(millis: Long?): String =
        if (millis == null) "Unknown" else Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(formatter)

    var name by rememberSaveable(user.displayName) { mutableStateOf(user.displayName) }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingAction?.invoke() else permissionDenied = true
        pendingAction = null
    }

    fun withNotificationPermission(action: () -> Unit) {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissionDenied = false
            action()
        }
    }

    if (state.isRefreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (state.errorMessage != null) {
        ErrorBanner(state.errorMessage, onRetry = onRefresh)
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("Account (from the server)")
            InfoRow("Name", user.displayName)
            InfoRow("Email", user.email)
            InfoRow("Email verified", if (user.emailVerified) "Yes" else "No")
            InfoRow("Member since", format(user.createdAt))
            InfoRow("Last sign-in", format(user.lastSignInAt))
            InfoRow("User ID", user.uid)
            OutlinedButton(onClick = onRefresh, enabled = !state.isRefreshing) { Text("Refresh from server") }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("Edit display name")
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text("Display name") },
                isError = nameError != null,
                supportingText = { if (nameError != null) Text(nameError!!) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = { nameError = onUpdateName(name) }) { Text("Update name") }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionTitle("Your activity (saved on this device)")
            InfoRow("Favorite recipes", state.stats.favorites.toString())
            InfoRow("Meals planned this week", state.stats.planned.toString())
            InfoRow("Items left to buy", state.stats.openShopping.toString())
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("Notifications")
            SettingRow(
                title = "Daily recipe idea",
                description = "A new recipe every morning. Needs an internet connection.",
                checked = state.dailyRecipeEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) withNotificationPermission { onSetDailyRecipe(true) } else onSetDailyRecipe(false)
                }
            )
            SettingRow(
                title = "Meal plan reminder",
                description = "A morning summary of the meals you planned. Works offline.",
                checked = state.plannerReminderEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) withNotificationPermission { onSetPlannerReminder(true) } else onSetPlannerReminder(false)
                }
            )
            OutlinedButton(onClick = { withNotificationPermission(onFetchIdeaNow) }) {
                Text("Send me a recipe idea now")
            }
            if (permissionDenied || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                Text(
                    "Notifications are turned off for RecipeBox. Enable them in system settings to receive reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                TextButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }) { Text("Open notification settings") }
            }
        }
    }

    Button(
        onClick = { confirmSignOut = true },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth()
    ) { Text("Sign out") }

    if (confirmSignOut) {
        ConfirmDialog(
            title = "Sign out?",
            message = "Reminders will stop. Your saved data stays on this device and returns when you sign in again.",
            confirmLabel = "Sign out",
            onConfirm = {
                confirmSignOut = false
                onSignOut()
            },
            onDismiss = { confirmSignOut = false }
        )
    }
}

@Composable
private fun SettingRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
