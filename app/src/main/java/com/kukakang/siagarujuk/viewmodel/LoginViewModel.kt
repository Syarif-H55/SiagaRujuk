package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.usecase.LoginResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val userId: String = "",
    val password: String = "",
    val isSubmitting: Boolean = false,
    val error: String? = null,
) {
    val canSubmit: Boolean get() = userId.isNotBlank() && password.isNotEmpty() && !isSubmitting
}

sealed interface LoginEvent {
    data class UserIdChanged(val value: String) : LoginEvent
    data class PasswordChanged(val value: String) : LoginEvent
    data class DemoChosen(val userId: String, val password: String) : LoginEvent
    data object Submit : LoginEvent
}

/** Perpindahan layar setelah berhasil mengikuti sesi (lihat `AppNavHost`), bukan state ini. */
class LoginViewModel(
    private val login: suspend (userId: String, password: String) -> LoginResult,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEvent(event: LoginEvent) {
        if (_uiState.value.isSubmitting) return
        when (event) {
            is LoginEvent.UserIdChanged -> _uiState.update { it.copy(userId = event.value, error = null) }
            is LoginEvent.PasswordChanged -> _uiState.update { it.copy(password = event.value, error = null) }
            is LoginEvent.DemoChosen ->
                _uiState.update { it.copy(userId = event.userId, password = event.password, error = null) }
            LoginEvent.Submit -> submit()
        }
    }

    private fun submit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        _uiState.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val error = try {
                when (login(state.userId, state.password)) {
                    is LoginResult.Success -> null
                    LoginResult.WrongCredentials -> "ID Pegawai atau password salah"
                    LoginResult.Inactive -> "Akun dinonaktifkan. Hubungi admin."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Gagal masuk, silakan coba lagi"
            }
            // Password tidak ditahan di memori setelah berhasil.
            _uiState.update {
                if (error == null) LoginUiState() else it.copy(isSubmitting = false, error = error)
            }
        }
    }

    companion object {
        fun factory(login: suspend (String, String) -> LoginResult): ViewModelProvider.Factory = viewModelFactory {
            initializer { LoginViewModel(login) }
        }
    }
}
