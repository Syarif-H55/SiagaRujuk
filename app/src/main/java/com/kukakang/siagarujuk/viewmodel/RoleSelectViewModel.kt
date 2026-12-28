package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.UserRole
import kotlinx.coroutines.launch

sealed interface RoleSelectEvent {
    data class RoleChosen(val role: UserRole) : RoleSelectEvent
}

/**
 * Menyimpan peran yang dipilih. Penyimpanan disuntik sebagai fungsi agar ViewModel tidak
 * bergantung pada Context/DataStore (mudah diuji); di aplikasi diisi `UserPrefsDataStore::setRole`.
 */
class RoleSelectViewModel(
    private val saveRole: suspend (UserRole) -> Unit,
) : ViewModel() {

    fun onEvent(event: RoleSelectEvent) {
        when (event) {
            is RoleSelectEvent.RoleChosen -> viewModelScope.launch { saveRole(event.role) }
        }
    }

    companion object {
        fun factory(saveRole: suspend (UserRole) -> Unit): ViewModelProvider.Factory = viewModelFactory {
            initializer { RoleSelectViewModel(saveRole) }
        }
    }
}
