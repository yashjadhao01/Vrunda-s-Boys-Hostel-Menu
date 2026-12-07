package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MessRepository
import com.example.model.DayMenu
import com.example.model.DefaultMessData
import com.example.model.LiveTimerSnapshot
import com.example.model.MessTimings
import com.example.model.MessTimerEngine
import com.example.model.OWNER_ADMIN_EMAIL
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface EditFeedback {
    data object Idle : EditFeedback
    data object Saving : EditFeedback
    data class Success(val message: String) : EditFeedback
    data class Error(val message: String) : EditFeedback
}

class MessViewModel(
    private val repository: MessRepository,
    private val currentUserId: String,
    val currentUserEmail: String?,
    private val isEmailVerified: Boolean
) : ViewModel() {

    val isOwner: StateFlow<Boolean> = repository.observeIsAdmin()
        .map { adminDocExists ->
            adminDocExists || (currentUserEmail.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified)
        }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(currentUserEmail.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = currentUserEmail.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified
        )

    val weeklyMenuState: StateFlow<UiState<List<DayMenu>>> = repository.observeWeeklyMenu()
        .map<List<DayMenu>, UiState<List<DayMenu>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing weekly menu", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load weekly menu"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(DefaultMessData.weeklyMenu)
        )

    val timingsState: StateFlow<UiState<MessTimings>> = repository.observeMessTimings()
        .map<MessTimings, UiState<MessTimings>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing mess timings", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load mess timings"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(DefaultMessData.defaultTimings)
        )

    private val _selectedDayId = MutableStateFlow(
        MessTimerEngine.currentDayIdAndSeconds().first
    )
    val selectedDayId: StateFlow<String> = _selectedDayId.asStateFlow()

    private val _editFeedback = MutableStateFlow<EditFeedback>(EditFeedback.Idle)
    val editFeedback: StateFlow<EditFeedback> = _editFeedback.asStateFlow()

    private val tickerFlow = flow {
        while (true) {
            emit(MessTimerEngine.currentDayIdAndSeconds())
            delay(1000L)
        }
    }

    val liveTimerState: StateFlow<LiveTimerSnapshot> = combine(
        tickerFlow,
        timingsState,
        weeklyMenuState
    ) { (todayId, nowSec), timingsUi, menuUi ->
        val timings = (timingsUi as? UiState.Success)?.data ?: DefaultMessData.defaultTimings
        val menu = (menuUi as? UiState.Success)?.data ?: DefaultMessData.weeklyMenu
        MessTimerEngine.compute(
            nowSec = nowSec,
            todayDayId = todayId,
            timings = timings,
            weeklyMenu = menu
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MessTimerEngine.currentDayIdAndSeconds().let { (todayId, nowSec) ->
            MessTimerEngine.compute(
                nowSec = nowSec,
                todayDayId = todayId,
                timings = DefaultMessData.defaultTimings,
                weeklyMenu = DefaultMessData.weeklyMenu
            )
        }
    )

    fun selectDay(dayId: String) {
        _selectedDayId.value = dayId
    }

    fun clearEditFeedback() {
        _editFeedback.value = EditFeedback.Idle
    }

    fun saveDayMenu(
        dayMenu: DayMenu,
        breakfast: String,
        lunch: String,
        tea: String,
        dinner: String,
        specialNote: String?
    ) {
        if (!isOwner.value) {
            _editFeedback.value = EditFeedback.Error("Only the hostel owner ($OWNER_ADMIN_EMAIL) can update the menu.")
            return
        }
        viewModelScope.launch {
            _editFeedback.value = EditFeedback.Saving
            val result = repository.saveDayMenu(
                dayId = dayMenu.id,
                dayOfWeek = dayMenu.dayOfWeek,
                dayOrder = dayMenu.dayOrder,
                breakfast = breakfast,
                lunch = lunch,
                tea = tea,
                dinner = dinner,
                specialNote = specialNote
            )
            _editFeedback.value = result.fold(
                onSuccess = { EditFeedback.Success("${dayMenu.dayOfWeek} menu updated!") },
                onFailure = { err ->
                    EditFeedback.Error(err.localizedMessage ?: "Could not save ${dayMenu.dayOfWeek} menu.")
                }
            )
        }
    }

    fun saveMessTimings(timings: MessTimings) {
        if (!isOwner.value) {
            _editFeedback.value = EditFeedback.Error("Only the hostel owner ($OWNER_ADMIN_EMAIL) can update timings.")
            return
        }
        viewModelScope.launch {
            _editFeedback.value = EditFeedback.Saving
            val result = repository.saveMessTimings(timings)
            _editFeedback.value = result.fold(
                onSuccess = { EditFeedback.Success("Mess timings updated for everyone!") },
                onFailure = { err ->
                    EditFeedback.Error(err.localizedMessage ?: "Could not save mess timings.")
                }
            )
        }
    }

    fun syncDefaultMenuToCloud() {
        if (!isOwner.value) {
            _editFeedback.value = EditFeedback.Error("Only the hostel owner ($OWNER_ADMIN_EMAIL) can sync defaults.")
            return
        }
        viewModelScope.launch {
            _editFeedback.value = EditFeedback.Saving
            val result = repository.syncDefaultMenuToCloud()
            _editFeedback.value = result.fold(
                onSuccess = { EditFeedback.Success("Published full weekly menu & timings to cloud!") },
                onFailure = { err ->
                    EditFeedback.Error(err.localizedMessage ?: "Cloud sync failed.")
                }
            )
        }
    }

    private companion object {
        const val TAG = "MessViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
