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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InboxItem(
    val case: ConsultationCase,
    val waitingMinutes: Long,
) {
    val id: String get() = case.id

    /** Belum pernah dibuka dokter. */
    val isNew: Boolean get() = case.status == CaseStatus.TERKIRIM
}

data class DoctorInboxUiState(
    val isLoading: Boolean = true,
    val waiting: List<InboxItem> = emptyList(),
    val replied: List<InboxItem> = emptyList(),
    val network: NetworkCondition? = null,
)

/** Kotak masuk dokter: paling gawat dulu, lalu yang paling lama menunggu. */
class DoctorInboxViewModel(
    repository: ConsultationRepository,
    networkStatus: Flow<NetworkCondition>,
    /** Waktu sekarang, dikirim berkala agar waktu tunggu ikut bertambah. */
    clockTicks: Flow<Long> = everyHalfMinute(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(DoctorInboxUiState())
    val uiState: StateFlow<DoctorInboxUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.observeCases(), clockTicks, ::prioritize).collect { items ->
                val (replied, waiting) = items.partition { it.case.status == CaseStatus.DIBALAS }
                _uiState.update { it.copy(isLoading = false, waiting = waiting, replied = replied) }
            }
        }
        viewModelScope.launch {
            networkStatus.collect { status -> _uiState.update { it.copy(network = status) } }
        }
    }

    private fun prioritize(cases: List<ConsultationCase>, nowMs: Long): List<InboxItem> = cases
        .filter { !it.archived && it.status != CaseStatus.DRAFT && it.status != CaseStatus.ANTRE }
        .sortedWith(compareBy<ConsultationCase> { it.triageLevel.ordinal }.thenBy { it.createdAtEpochMs })
        .map { InboxItem(it, waitingMinutes = ((nowMs - it.createdAtEpochMs) / 60_000).coerceAtLeast(0)) }

    companion object {
        private fun everyHalfMinute(): Flow<Long> = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(30_000)
            }
        }

        fun factory(
            repository: ConsultationRepository,
            networkStatus: Flow<NetworkCondition>,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { DoctorInboxViewModel(repository, networkStatus) }
        }
    }
}
