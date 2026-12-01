package com.example.recipebox.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data object RequireSignIn : UiEvent
    data object Completed : UiEvent
    data class OpenRecipe(val id: String) : UiEvent
}

data class RemoteStatus(val isLoading: Boolean = false, val error: String? = null)

abstract class EventViewModel : ViewModel() {
    private val channel = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = channel.receiveAsFlow()

    protected fun send(event: UiEvent) {
        channel.trySend(event)
    }
}
