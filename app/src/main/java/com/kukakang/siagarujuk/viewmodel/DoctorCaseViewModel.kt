package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import com.kukakang.siagarujuk.worker.SendReplyOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DoctorCaseUiState(
    val isLoading: Boolean = true,
    /** null setelah selesai memuat = kasus tidak ditemukan. */
    val case: ConsultationCase? = null,
    val findings: List<Pair<String, String>> = emptyList(),
    /** Hanya lampiran yang sudah sampai. */
    val attachments: List<Attachment> = emptyList(),
    val pendingAttachments: Int = 0,
    val reply: DoctorReply? = null,
    val decision: DoctorDecision? = null,
    val advice: String = "",
    val isSending: Boolean = false,
    val message: String? = null,
    val directory: Directory = Directory(),
) {
    val canSend: Boolean get() = decision != null && !isSending && reply == null
}

sealed interface DoctorCaseEvent {
    data class DecisionChanged(val decision: DoctorDecision) : DoctorCaseEvent
    data class AdviceChanged(val advice: String) : DoctorCaseEvent
    data object Send : DoctorCaseEvent
}

/** Detail kasus sisi dokter: membaca kasus (menandainya DIBACA) lalu mengirim satu balasan. */
class DoctorCaseViewModel(
    private val caseId: String,
    repository: ConsultationRepository,
    directory: Flow<Directory> = flowOf(Directory()),
    private val sendReply: suspend (caseId: String, DoctorDecision, advice: String) -> SendReplyOutcome,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DoctorCaseUiState())
    val uiState: StateFlow<DoctorCaseUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            directory.collect { names -> _uiState.update { it.copy(directory = names) } }
        }
        viewModelScope.launch {
            repository.markRead(caseId)
            combine(
                repository.observeCases(),
                repository.observeAttachments(caseId),
                repository.observeDoctorReplies(caseId),
            ) { cases, attachments, replies ->
                Triple(cases.firstOrNull { it.id == caseId }, attachments, replies.firstOrNull())
            }.collect { (case, attachments, reply) ->
                val findings = case
                    ?.let { CaseFormFields.describe(it.category, repository.getAssessmentFields(caseId)) }
                    .orEmpty()
                val (arrived, pending) = attachments.partition { it.uploadState == SyncState.BERHASIL }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        case = case,
                        findings = findings,
                        attachments = arrived,
                        pendingAttachments = pending.size,
                        reply = reply,
                    )
                }
            }
        }
    }

    fun onEvent(event: DoctorCaseEvent) {
        when (event) {
            is DoctorCaseEvent.DecisionChanged -> _uiState.update { it.copy(decision = event.decision) }
            is DoctorCaseEvent.AdviceChanged -> _uiState.update { it.copy(advice = event.advice) }
            DoctorCaseEvent.Send -> send()
        }
    }

    private fun send() {
        val state = _uiState.value
        val decision = state.decision
        if (!state.canSend || decision == null) return
        _uiState.update { it.copy(isSending = true, message = null) }
        viewModelScope.launch {
            val outcome = try {
                sendReply(caseId, decision, state.advice)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SendReplyOutcome.GAGAL
            }
            val message = when (outcome) {
                SendReplyOutcome.TERKIRIM -> "Balasan terkirim ke petugas"
                SendReplyOutcome.SUDAH_DIBALAS -> "Kasus ini sudah dibalas"
                SendReplyOutcome.GAGAL -> "Balasan gagal dikirim. Silakan coba lagi."
            }
            _uiState.update { it.copy(isSending = false, message = message) }
        }
    }

    companion object {
        fun factory(
            caseId: String,
            repository: ConsultationRepository,
            accounts: AccountRepository,
            sendReply: suspend (String, DoctorDecision, String) -> SendReplyOutcome,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { DoctorCaseViewModel(caseId, repository, accounts.observeDirectory(), sendReply) }
        }
    }
}
