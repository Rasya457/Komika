package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.LibraryEntry
import com.example.data.firebase.ReadingHistory
import com.example.data.firebase.UserLibraryRepository
import com.example.data.model.StatusFilter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val userLibraryRepository: UserLibraryRepository,
    currentUserId: String?
) : ViewModel() {

    private val _selectedStatusFilter = MutableStateFlow(StatusFilter.ALL)
    val selectedStatusFilter: StateFlow<StatusFilter> = _selectedStatusFilter.asStateFlow()

    val libraryState: StateFlow<UiState<List<LibraryEntry>>> =
        userLibraryRepository.observeLibrary(currentUserId)
            .map<List<LibraryEntry>, UiState<List<LibraryEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing library", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat daftar pustaka."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val historyState: StateFlow<UiState<List<ReadingHistory>>> =
        userLibraryRepository.observeHistory(currentUserId)
            .map<List<ReadingHistory>, UiState<List<ReadingHistory>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing history", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat riwayat baca."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun setStatusFilter(filter: StatusFilter) {
        _selectedStatusFilter.value = filter
    }

    fun removeFavorite(mangaId: String) {
        viewModelScope.launch {
            userLibraryRepository.removeFromLibrary(mangaId)
        }
    }

    fun removeHistory(mangaId: String) {
        viewModelScope.launch {
            userLibraryRepository.removeHistory(mangaId)
        }
    }

    private companion object {
        const val TAG = "LibraryVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
