package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.LogAction
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CaseFilter(
    val query: String = "",
    val triage: TriageLevel? = null,
    val status: CaseStatus? = null,
    val showArchived: Boolean = false,
)

data class AdminCaseRow(val case: ConsultationCase, val creatorName: String?, val faskesName: String?) {
    val canArchive: Boolean get() = case.status == CaseStatus.DIBALAS
}

/** Isi klinis yang sedang dibuka; hanya untuk dibaca. */
data class CaseContent(val caseId: String, val findings: List<Pair<String, String>>, val replies: List<DoctorReply>)

data class AdminCaseUiState(
    val isLoading: Boolean = true,
    val filter: CaseFilter = CaseFilter(),
    val rows: List<AdminCaseRow> = emptyList(),
    val opened: CaseContent? = null,
    val message: String? = null,
)

sealed interface AdminCaseEvent {
    data class FilterChanged(val filter: CaseFilter) : AdminCaseEvent
    data class ContentToggled(val case: ConsultationCase) : AdminCaseEvent
    data class ArchiveChanged(val case: ConsultationCase, val archived: Boolean) : AdminCaseEvent
}

/** Kelola kasus: satu-satunya perubahan yang tersedia adalah mengarsipkan dan memulihkan. */
class AdminCaseViewModel(
    private val repository: ConsultationRepository,
    accounts: AccountRepository,
    private val log: suspend (LogAction, detail: String) -> Unit,
) : ViewModel() {

    private val filter = MutableStateFlow(CaseFilter())
    private val _uiState = MutableStateFlow(AdminCaseUiState())
    val uiState: StateFlow<AdminCaseUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.observeCases(), accounts.observeUsers(), accounts.observeFaskes(), filter,
            ) { cases, users, faskes, filter ->
                val userNames = users.associate { it.id to it.name }
                val faskesNames = faskes.associate { it.id to it.name }
                cases
                    .filter { it.archived == filter.showArchived }
                    .filter { filter.triage == null || it.triageLevel == filter.triage }
                    .filter { filter.status == null || it.status == filter.status }
                    .filter { it.alias.contains(filter.query.trim(), ignoreCase = true) }
                    .map { AdminCaseRow(it, userNames[it.createdBy], faskesNames[it.faskesId]) }
            }.collect { rows -> _uiState.update { it.copy(isLoading = false, rows = rows) } }
        }
    }

    fun onEvent(event: AdminCaseEvent) {
        when (event) {
            is AdminCaseEvent.FilterChanged -> {
                _uiState.update { it.copy(filter = event.filter, message = null) }
                filter.value = event.filter
            }
            is AdminCaseEvent.ContentToggled -> toggleContent(event.case)
            is AdminCaseEvent.ArchiveChanged -> archive(event.case, event.archived)
        }
    }

    private fun toggleContent(case: ConsultationCase) {
        if (_uiState.value.opened?.caseId == case.id) {
            _uiState.update { it.copy(opened = null) }
            return
        }
        viewModelScope.launch {
            val content = CaseContent(
                caseId = case.id,
                findings = CaseFormFields.describe(case.category, repository.getAssessmentFields(case.id)),
                replies = repository.getDoctorReplies(case.id),
            )
            _uiState.update { it.copy(opened = content) }
        }
    }

    private fun archive(case: ConsultationCase, archived: Boolean) {
        viewModelScope.launch {
            val message = try {
                when {
                    !repository.setArchived(case.id, archived) -> "Hanya kasus yang sudah dibalas yang bisa diarsipkan"
                    archived -> {
                        log(LogAction.KASUS_DIARSIPKAN, case.alias)
                        "${case.alias} diarsipkan"
                    }
                    else -> {
                        log(LogAction.KASUS_DIPULIHKAN, case.alias)
                        "${case.alias} dipulihkan"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Gagal, silakan coba lagi"
            }
            _uiState.update { it.copy(message = message) }
        }
    }

    companion object {
        fun factory(
            repository: ConsultationRepository,
            accounts: AccountRepository,
            log: suspend (LogAction, String) -> Unit,
        ): ViewModelProvider.Factory =
            viewModelFactory { initializer { AdminCaseViewModel(repository, accounts, log) } }
    }
}
