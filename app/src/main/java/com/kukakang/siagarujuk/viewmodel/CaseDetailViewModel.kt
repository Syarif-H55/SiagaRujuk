package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttemptStatus
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class CaseDetailUiState(
    val isLoading: Boolean = true,
    /** null setelah selesai memuat = kasus tidak ditemukan. */
    val case: ConsultationCase? = null,
    /** Isian yang terisi, siap tampil (label ke nilai). */
    val findings: List<Pair<String, String>> = emptyList(),
    val attachments: List<Attachment> = emptyList(),
    val replies: List<DoctorReply> = emptyList(),
    /** Rantai kontak sudah berhasil lewat salah satu tahap. */
    val contactFinished: Boolean = false,
    val directory: Directory = Directory(),
)

/** Detail kasus sisi petugas; hanya membaca, jadi belum punya event. */
class CaseDetailViewModel(
    caseId: String,
    repository: ConsultationRepository,
    directory: Flow<Directory>,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaseDetailUiState())
    val uiState: StateFlow<CaseDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.observeCases(),
                repository.observeDoctorReplies(caseId),
                repository.observeContactAttempts(caseId),
                repository.observeAttachments(caseId),
                directory,
            ) { cases, replies, attempts, attachments, names ->
                val case = cases.firstOrNull { it.id == caseId }
                CaseDetailUiState(
                    isLoading = false,
                    case = case,
                    findings = case?.let {
                        CaseFormFields.describe(it.category, repository.getAssessmentFields(caseId))
                    }.orEmpty(),
                    attachments = attachments,
                    replies = replies,
                    contactFinished = attempts.any { it.status == ContactAttemptStatus.BERHASIL },
                    directory = names,
                )
            }.collect { _uiState.value = it }
        }
    }

    companion object {
        fun factory(
            caseId: String,
            repository: ConsultationRepository,
            accounts: AccountRepository,
        ): ViewModelProvider.Factory =
            viewModelFactory { initializer { CaseDetailViewModel(caseId, repository, accounts.observeDirectory()) } }
    }
}
