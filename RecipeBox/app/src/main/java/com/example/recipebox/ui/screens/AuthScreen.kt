package com.example.recipebox.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.recipebox.ui.AuthUiState
import com.example.recipebox.ui.UiEvent
import com.example.recipebox.ui.components.HandleEvents
import com.example.recipebox.ui.components.ScreenTitle
import kotlinx.coroutines.flow.Flow

@Composable
fun AuthScreen(
    state: AuthUiState,
    events: Flow<UiEvent>,
    snackbarHostState: SnackbarHostState,
    startOnSignUp: Boolean,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onResetPassword: (String) -> Unit,
    onClearMessages: () -> Unit,
    onCompleted: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    HandleEvents(events = events, snackbarHostState = snackbarHostState, onCompleted = onCompleted)

    var isSignUp by rememberSaveable { mutableStateOf(startOnSignUp) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTitle(
            if (isSignUp) "Create account" else "Welcome back",
            if (isSignUp) "Save favorites, plan meals and sync your profile" else "Sign in to your RecipeBox account"
        )

        if (state.errorMessage != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(
                    state.errorMessage,
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
        if (state.infoMessage != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Text(state.infoMessage, modifier = Modifier.padding(12.dp))
            }
        }

        if (isSignUp) {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    onClearMessages()
                },
                label = { Text("Display name") },
                isError = state.nameError != null,
                supportingText = { if (state.nameError != null) Text(state.nameError) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                onClearMessages()
            },
            label = { Text("Email") },
            isError = state.emailError != null,
            supportingText = { if (state.emailError != null) Text(state.emailError) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                onClearMessages()
            },
            label = { Text("Password") },
            isError = state.passwordError != null,
            supportingText = { if (state.passwordError != null) Text(state.passwordError) },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            trailingIcon = {
                TextButton(onClick = { showPassword = !showPassword }) {
                    Text(if (showPassword) "Hide" else "Show")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                if (isSignUp) onSignUp(name, email, password) else onSignIn(email, password)
            },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text(if (isSignUp) "Create account" else "Sign in")
            }
        }

        if (!isSignUp) {
            TextButton(onClick = { onResetPassword(email) }, enabled = !state.isLoading) {
                Text("Forgot password? Send reset email")
            }
        }
        TextButton(onClick = {
            isSignUp = !isSignUp
            onClearMessages()
        }) {
            Text(if (isSignUp) "Already have an account? Sign in" else "New here? Create an account")
        }
        OutlinedButton(onClick = onContinueAsGuest, modifier = Modifier.fillMaxWidth()) {
            Text("Continue as guest")
        }
    }
}
