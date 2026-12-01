package com.example.recipebox.ui

import androidx.lifecycle.viewModelScope
import com.example.recipebox.data.AuthRepository
import com.example.recipebox.data.FavoritesRepository
import com.example.recipebox.data.PlannerRepository
import com.example.recipebox.data.SessionExpiredException
import com.example.recipebox.data.ShoppingRepository
import com.example.recipebox.model.AuthUser
import com.example.recipebox.model.Validation
import com.example.recipebox.work.WorkScheduler
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileStats(val favorites: Int = 0, val planned: Int = 0, val openShopping: Int = 0)

data class ProfileUiState(
    val user: AuthUser? = null,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val stats: ProfileStats = ProfileStats(),
    val dailyRecipeEnabled: Boolean = false,
    val plannerReminderEnabled: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val auth: AuthRepository,
    favorites: FavoritesRepository,
    planner: PlannerRepository,
    shopping: ShoppingRepository,
    private val scheduler: WorkScheduler
) : EventViewModel() {
    private val profile = MutableStateFlow(auth.currentUser())
    private val remote = MutableStateFlow(RemoteStatus())
    private var lastRefresh = 0L

    private val stats = auth.userFlow
        .map { it?.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid == null) {
                flowOf(ProfileStats())
            } else {
                combine(
                    favorites.observeCount(uid),
                    planner.observeCount(uid, LocalDate.now(), PlannerViewModel.DAYS),
                    shopping.observeOpenCount(uid)
                ) { f, p, s -> ProfileStats(f, p, s) }
            }
        }

    private val notifications = combine(
        scheduler.dailyRecipeEnabled,
        scheduler.plannerReminderEnabled
    ) { daily, reminder -> daily to reminder }

    val uiState: StateFlow<ProfileUiState> = combine(profile, remote, stats, notifications) { user, status, st, (daily, reminder) ->
        ProfileUiState(
            user = user,
            isRefreshing = status.isLoading,
            errorMessage = status.error,
            stats = st,
            dailyRecipeEnabled = daily,
            plannerReminderEnabled = reminder
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileUiState(user = auth.currentUser()))

    init {
        viewModelScope.launch {
            auth.userFlow.collect { profile.value = it }
        }
    }

    fun onVisible() {
        if (profile.value != null && System.currentTimeMillis() - lastRefresh > REFRESH_INTERVAL) {
            refresh()
        }
    }

    fun refresh() {
        if (profile.value == null || remote.value.isLoading) return
        viewModelScope.launch {
            remote.value = RemoteStatus(isLoading = true)
            auth.refreshProfile()
                .onSuccess {
                    lastRefresh = System.currentTimeMillis()
                    profile.value = it
                    remote.value = RemoteStatus()
                }
                .onFailure {
                    remote.value = RemoteStatus(error = it.message)
                    if (it is SessionExpiredException) {
                        scheduler.cancelAll()
                        remote.value = RemoteStatus()
                        send(UiEvent.Message(it.message ?: "Please sign in again"))
                    }
                }
        }
    }

    fun updateName(name: String): String? {
        val error = Validation.displayName(name)
        if (error != null) return error
        viewModelScope.launch {
            auth.updateDisplayName(name)
                .onSuccess {
                    profile.value = it
                    send(UiEvent.Message("Name updated"))
                }
                .onFailure { send(UiEvent.Message(it.message ?: "Could not update name")) }
        }
        return null
    }

    fun setDailyRecipe(enabled: Boolean) {
        if (enabled) scheduler.enableDailyRecipe() else scheduler.disableDailyRecipe()
    }

    fun setPlannerReminder(enabled: Boolean) {
        if (enabled) scheduler.enablePlannerReminder() else scheduler.disablePlannerReminder()
    }

    fun fetchRecipeIdeaNow() {
        scheduler.fetchRecipeIdeaNow()
        send(UiEvent.Message("Fetching a recipe idea. You will get a notification when it is ready."))
    }

    fun signOut() {
        scheduler.cancelAll()
        auth.signOut()
        send(UiEvent.Message("Signed out"))
    }

    companion object {
        private const val REFRESH_INTERVAL = 60_000L
    }
}
