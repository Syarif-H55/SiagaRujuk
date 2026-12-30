package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.UserAccount
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UserRow(val user: UserAccount, val faskesName: String?)

data class UserManagementUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val role: UserRole? = null,
    /** Sudah tersaring. */
    val users: List<UserRow> = emptyList(),
)

sealed interface UserManagementEvent {
    data class QueryChanged(val value: String) : UserManagementEvent
    data class RoleChanged(val role: UserRole?) : UserManagementEvent
}

class UserManagementViewModel(accounts: AccountRepository) : ViewModel() {

    private data class Filter(val query: String = "", val role: UserRole? = null)

    private val filter = MutableStateFlow(Filter())
    private val _uiState = MutableStateFlow(UserManagementUiState())
    val uiState: StateFlow<UserManagementUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(accounts.observeUsers(), accounts.observeFaskes(), filter) { users, faskes, filter ->
                val names = faskes.associate { it.id to it.name }
                val query = filter.query.trim()
                users
                    .filter { filter.role == null || it.role == filter.role }
                    .filter { it.name.contains(query, ignoreCase = true) || it.id.contains(query, ignoreCase = true) }
                    .map { UserRow(it, names[it.faskesId]) }
            }.collect { rows -> _uiState.update { it.copy(isLoading = false, users = rows) } }
        }
    }

    fun onEvent(event: UserManagementEvent) {
        when (event) {
            is UserManagementEvent.QueryChanged -> {
                _uiState.update { it.copy(query = event.value) }
                filter.update { it.copy(query = event.value) }
            }
            is UserManagementEvent.RoleChanged -> {
                _uiState.update { it.copy(role = event.role) }
                filter.update { it.copy(role = event.role) }
            }
        }
    }

    companion object {
        fun factory(accounts: AccountRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { UserManagementViewModel(accounts) } }
    }
}
