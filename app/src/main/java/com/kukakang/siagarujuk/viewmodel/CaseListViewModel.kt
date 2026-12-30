package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Saringan beranda; null berarti semua kasus. */
enum class ReplyFilter { MENUNGGU, DIBALAS }

data class CaseListUiState(
    /** Semua kasus aktif, sebelum disaring. */
    val cases: List<ConsultationCase> = emptyList(),
    val filter: ReplyFilter? = null,
    val isLoading: Boolean = true,
    /** null = belum diketahui. */
    val network: NetworkCondition? = null,
    val shouldAskNotification: Boolean = false,
) {
    val repliedCount: Int get() = cases.count { it.status == CaseStatus.DIBALAS }
    val waitingCount: Int get() = cases.size - repliedCount
    val visibleCases: List<ConsultationCase>
        get() = cases.filter { filter == null || (it.status == CaseStatus.DIBALAS) == (filter == ReplyFilter.DIBALAS) }
}

sealed interface CaseListEvent {
    data object NotificationAsked : CaseListEvent
    data class FilterChanged(val filter: ReplyFilter?) : CaseListEvent
}

/**
 * Daftar kasus untuk beranda petugas (terbaru dulu, urutan dari repository).
 * Kasus yang diarsipkan admin tidak ditampilkan.
 */
class CaseListViewModel(
    repository: ConsultationRepository,
    networkStatus: Flow<NetworkCondition>,
    notificationAsked: Flow<Boolean>,
    private val saveNotificationAsked: suspend () -> Unit,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaseListUiState())
    val uiState: StateFlow<CaseListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeCases().collect { cases ->
                _uiState.update { it.copy(cases = cases.filterNot { case -> case.archived }, isLoading = false) }
            }
        }
        viewModelScope.launch {
            networkStatus.collect { status -> _uiState.update { it.copy(network = status) } }
        }
        viewModelScope.launch {
            notificationAsked.collect { asked -> _uiState.update { it.copy(shouldAskNotification = !asked) } }
        }
    }

    fun onEvent(event: CaseListEvent) {
        when (event) {
            CaseListEvent.NotificationAsked -> viewModelScope.launch { saveNotificationAsked() }
            is CaseListEvent.FilterChanged -> _uiState.update { it.copy(filter = event.filter) }
        }
    }

    companion object {
        fun factory(
            repository: ConsultationRepository,
            networkStatus: Flow<NetworkCondition>,
            notificationAsked: Flow<Boolean>,
            saveNotificationAsked: suspend () -> Unit,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CaseListViewModel(repository, networkStatus, notificationAsked, saveNotificationAsked) }
        }
    }
}
