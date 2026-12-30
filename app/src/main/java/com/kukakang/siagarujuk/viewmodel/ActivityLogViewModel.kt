package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.ActivityLog
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class LogRow(val log: ActivityLog, val actorName: String?)

data class ActivityLogUiState(val isLoading: Boolean = true, val rows: List<LogRow> = emptyList())

/** Log hanya bisa dibaca, jadi tidak punya event. */
class ActivityLogViewModel(accounts: AccountRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ActivityLogUiState())
    val uiState: StateFlow<ActivityLogUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(accounts.observeLogs(), accounts.observeUsers()) { logs, users ->
                val names = users.associate { it.id to it.name }
                ActivityLogUiState(isLoading = false, rows = logs.map { LogRow(it, names[it.actorId]) })
            }.collect { _uiState.value = it }
        }
    }

    companion object {
        fun factory(accounts: AccountRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { ActivityLogViewModel(accounts) } }
    }
}
