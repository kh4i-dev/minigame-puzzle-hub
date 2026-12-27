package com.khai.watersort.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.khai.watersort.data.PlayerProgress
import com.khai.watersort.data.ProgressRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Shared ViewModel exposing persistent player progress to Home, Levels, and Score History screens.
 */
class ProgressViewModel(
    private val progressRepository: ProgressRepository,
) : ViewModel() {
    val progress: StateFlow<PlayerProgress> = progressRepository.progressFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlayerProgress(),
        )

    fun clearHistory() {
        viewModelScope.launch {
            progressRepository.clearHistory()
        }
    }

    class Factory(
        private val progressRepository: ProgressRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProgressViewModel(progressRepository) as T
        }
    }
}
