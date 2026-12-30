package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminDashboardUiState(
    val isLoading: Boolean = true,
    /** Semua hitungan hanya untuk kasus aktif; arsip dihitung terpisah. */
    val total: Int = 0,
    val archived: Int = 0,
    val byTriage: Map<TriageLevel, Int> = emptyMap(),
    val byCategory: Map<EmergencyCategory, Int> = emptyMap(),
    val byStatus: Map<CaseStatus, Int> = emptyMap(),
    val isBusy: Boolean = false,
    val showDeleteConfirmation: Boolean = false,
    val message: String? = null,
)

sealed interface AdminDashboardEvent {
    data object LoadSamples : AdminDashboardEvent
    data object DeleteRequested : AdminDashboardEvent
    data object DeleteCancelled : AdminDashboardEvent
    data object DeleteConfirmed : AdminDashboardEvent
}

/** Tindakan data uji yang disuntik; pencatatan lognya dilakukan pemanggil di `AppContainer`. */
class TestDataActions(
    /** Mengembalikan jumlah kasus yang ditambahkan. */
    val loadSamples: suspend () -> Int,
    val deleteAll: suspend () -> Unit,
)

class AdminDashboardViewModel(
    repository: ConsultationRepository,
    private val testData: TestDataActions,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeCases().collect { all ->
                val (archived, active) = all.partition { it.archived }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        total = active.size,
                        archived = archived.size,
                        byTriage = active.countBy(ConsultationCase::triageLevel),
                        byCategory = active.countBy(ConsultationCase::category),
                        byStatus = active.countBy(ConsultationCase::status),
                    )
                }
            }
        }
    }

    fun onEvent(event: AdminDashboardEvent) {
        when (event) {
            AdminDashboardEvent.LoadSamples -> runBusy {
                val added = testData.loadSamples()
                if (added == 0) "Data contoh sudah dimuat" else "$added kasus contoh ditambahkan"
            }
            AdminDashboardEvent.DeleteRequested -> _uiState.update { it.copy(showDeleteConfirmation = true) }
            AdminDashboardEvent.DeleteCancelled -> _uiState.update { it.copy(showDeleteConfirmation = false) }
            AdminDashboardEvent.DeleteConfirmed -> if (_uiState.value.showDeleteConfirmation) {
                _uiState.update { it.copy(showDeleteConfirmation = false) }
                runBusy {
                    testData.deleteAll()
                    "Semua data uji dihapus"
                }
            }
        }
    }

    private fun <K> List<ConsultationCase>.countBy(key: (ConsultationCase) -> K): Map<K, Int> =
        groupingBy(key).eachCount()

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
        fun factory(repository: ConsultationRepository, testData: TestDataActions): ViewModelProvider.Factory =
            viewModelFactory { initializer { AdminDashboardViewModel(repository, testData) } }
    }
}
