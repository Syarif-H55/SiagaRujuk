package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.data.prefs.UserPrefs
import com.kukakang.siagarujuk.data.remote.NetworkMode
import com.kukakang.siagarujuk.domain.model.UserAccount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UserProfile(val user: UserAccount, val faskesName: String?)

data class SettingsUiState(
    /** null = belum dimuat. */
    val prefs: UserPrefs? = null,
    val profile: UserProfile? = null,
    val isBusy: Boolean = false,
    val showDeleteConfirmation: Boolean = false,
    val showLogoutConfirmation: Boolean = false,
    val message: String? = null,
)

sealed interface SettingsEvent {
    data class DataSaverChanged(val enabled: Boolean) : SettingsEvent
    data class ClipLimitChanged(val minutes: Int) : SettingsEvent
    data class NetworkModeChanged(val mode: NetworkMode) : SettingsEvent
    data object LoadSamples : SettingsEvent
    data object DeleteRequested : SettingsEvent
    data object DeleteCancelled : SettingsEvent
    data object DeleteConfirmed : SettingsEvent
    data object LogoutRequested : SettingsEvent
    data object LogoutCancelled : SettingsEvent
    data object LogoutConfirmed : SettingsEvent
}

/** Tindakan yang disuntik agar ViewModel tidak bergantung pada Context/DataStore. */
class SettingsActions(
    val setDataSaver: suspend (Boolean) -> Unit,
    val setClipLimit: suspend (Int) -> Unit,
    val setNetworkMode: suspend (NetworkMode) -> Unit,
    /** Mengembalikan jumlah kasus yang ditambahkan. */
    val loadSamples: suspend () -> Int,
    val deleteAll: suspend () -> Unit,
    val logout: suspend () -> Unit,
)

class SettingsViewModel(
    prefs: Flow<UserPrefs>,
    private val actions: SettingsActions,
    profile: Flow<UserProfile?> = flowOf(null),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.collect { loaded -> _uiState.update { it.copy(prefs = loaded) } }
        }
        viewModelScope.launch {
            profile.collect { loaded -> _uiState.update { it.copy(profile = loaded) } }
        }
    }

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.DataSaverChanged -> viewModelScope.launch { actions.setDataSaver(event.enabled) }
            is SettingsEvent.ClipLimitChanged -> viewModelScope.launch { actions.setClipLimit(event.minutes) }
            is SettingsEvent.NetworkModeChanged -> viewModelScope.launch { actions.setNetworkMode(event.mode) }
            SettingsEvent.LoadSamples -> runBusy {
                val added = actions.loadSamples()
                if (added == 0) "Data contoh sudah dimuat" else "$added kasus contoh ditambahkan"
            }
            SettingsEvent.DeleteRequested -> _uiState.update { it.copy(showDeleteConfirmation = true) }
            SettingsEvent.DeleteCancelled -> _uiState.update { it.copy(showDeleteConfirmation = false) }
            SettingsEvent.DeleteConfirmed -> if (_uiState.value.showDeleteConfirmation) {
                _uiState.update { it.copy(showDeleteConfirmation = false) }
                runBusy {
                    actions.deleteAll()
                    "Semua data uji dihapus"
                }
            }
            SettingsEvent.LogoutRequested -> _uiState.update { it.copy(showLogoutConfirmation = true) }
            SettingsEvent.LogoutCancelled -> _uiState.update { it.copy(showLogoutConfirmation = false) }
            SettingsEvent.LogoutConfirmed -> if (_uiState.value.showLogoutConfirmation) {
                _uiState.update { it.copy(showLogoutConfirmation = false) }
                viewModelScope.launch { actions.logout() }
            }
        }
    }

    private fun runBusy(action: suspend () -> String) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val message = try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Gagal, silakan coba lagi"
            }
            _uiState.update { it.copy(isBusy = false, message = message) }
        }
    }

    companion object {
        fun factory(
            prefs: Flow<UserPrefs>,
            actions: SettingsActions,
            profile: Flow<UserProfile?>,
        ): ViewModelProvider.Factory =
            viewModelFactory { initializer { SettingsViewModel(prefs, actions, profile) } }
    }
}
