package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CaseListUiState(
    val cases: List<ConsultationCase> = emptyList(),
    val isLoading: Boolean = true,
)

/**
 * Daftar kasus untuk beranda petugas (terbaru dulu, urutan dari repository).
 * Pengurutan triase + waktu tunggu untuk sisi dokter menyusul di M6.
 */
class CaseListViewModel(
    repository: ConsultationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaseListUiState())
    val uiState: StateFlow<CaseListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeCases().collect { cases ->
                _uiState.update { it.copy(cases = cases, isLoading = false) }
            }
        }
    }

    companion object {
        fun factory(repository: ConsultationRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CaseListViewModel(repository) }
        }
    }
}
