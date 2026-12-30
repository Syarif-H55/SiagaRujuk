package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InboxItem(
    val case: ConsultationCase,
    val waitingMinutes: Long,
    /** Petugas dan faskes asal. */
    val origin: String? = null,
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
    /** Saringan triase; null = semua. */
    val triage: TriageLevel? = null,
) {
    val visibleWaiting: List<InboxItem> get() = waiting.filter(::matches)
    val visibleReplied: List<InboxItem> get() = replied.filter(::matches)

    private fun matches(item: InboxItem) = triage == null || item.case.triageLevel == triage
}

sealed interface DoctorInboxEvent {
    data class TriageChanged(val triage: TriageLevel?) : DoctorInboxEvent
}

/** Kotak masuk dokter: paling gawat dulu, lalu yang paling lama menunggu. */
class DoctorInboxViewModel(
    repository: ConsultationRepository,
    networkStatus: Flow<NetworkCondition>,
    /** Waktu sekarang, dikirim berkala agar waktu tunggu ikut bertambah. */
    clockTicks: Flow<Long> = everyHalfMinute(),
    directory: Flow<Directory> = flowOf(Directory()),
) : ViewModel() {

    private val _uiState = MutableStateFlow(DoctorInboxUiState())
    val uiState: StateFlow<DoctorInboxUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.observeCases(), clockTicks, directory, ::prioritize).collect { items ->
                val (replied, waiting) = items.partition { it.case.status == CaseStatus.DIBALAS }
                _uiState.update { it.copy(isLoading = false, waiting = waiting, replied = replied) }
            }
        }
        viewModelScope.launch {
            networkStatus.collect { status -> _uiState.update { it.copy(network = status) } }
        }
    }

    fun onEvent(event: DoctorInboxEvent) {
        when (event) {
            is DoctorInboxEvent.TriageChanged -> _uiState.update { it.copy(triage = event.triage) }
        }
    }

    private fun prioritize(cases: List<ConsultationCase>, nowMs: Long, directory: Directory): List<InboxItem> = cases
        .filter { !it.archived && it.status != CaseStatus.DRAFT && it.status != CaseStatus.ANTRE }
        .sortedWith(compareBy<ConsultationCase> { it.triageLevel.ordinal }.thenBy { it.createdAtEpochMs })
        .map {
            InboxItem(
                case = it,
                waitingMinutes = ((nowMs - it.createdAtEpochMs) / 60_000).coerceAtLeast(0),
                origin = directory.originOf(it),
            )
        }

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
            accounts: AccountRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { DoctorInboxViewModel(repository, networkStatus, directory = accounts.observeDirectory()) }
        }
    }
}
