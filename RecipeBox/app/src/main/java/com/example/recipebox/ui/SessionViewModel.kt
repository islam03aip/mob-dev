package com.example.recipebox.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recipebox.data.AuthRepository
import com.example.recipebox.model.AuthUser
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SessionViewModel(authRepository: AuthRepository) : ViewModel() {
    val user: StateFlow<AuthUser?> = authRepository.userFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, authRepository.currentUser())
}
