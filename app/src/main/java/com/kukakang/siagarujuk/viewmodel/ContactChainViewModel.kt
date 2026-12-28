package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttempt
import com.kukakang.siagarujuk.domain.model.ContactAttemptStatus
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import com.kukakang.siagarujuk.domain.usecase.ContactChainUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Rekaman yang harus diambil dulu sebelum tahap dijalankan; null = tidak perlu merekam. */
val ChannelType.requiredAttachment: AttachmentType?
    get() = when (this) {
        ChannelType.VIDEO_CLIP -> AttachmentType.KLIP
        ChannelType.VOICE_NOTE -> AttachmentType.VOICE_NOTE
        ChannelType.VIDEO_CALL, ChannelType.TEXT -> null
    }

data class ContactChainUiState(
    val stages: List<ChannelType>,
    val isLoading: Boolean = true,
    /** null setelah selesai memuat = kasus tidak ditemukan. */
    val case: ConsultationCase? = null,
    val network: NetworkCondition? = null,
    val attempts: Map<ChannelType, ContactAttempt> = emptyMap(),
    val attachments: List<Attachment> = emptyList(),
    /** Isian klinis untuk ringkasan catatan teks. */
    val findings: List<Pair<String, String>> = emptyList(),
    /** Tahap yang sedang dikirim. */
    val running: ChannelType? = null,
    val error: String? = null,
) {
    val succeededVia: ChannelType?
        get() = attempts.values.firstOrNull { it.status == ContactAttemptStatus.BERHASIL }?.channel

    /** Tahap yang menunggu tindakan; null bila rantai selesai atau belum dimuat. */
    val current: ChannelType?
        get() = if (case == null || isLoading || succeededVia != null) null else stages.firstOrNull { it !in attempts }

    val photoCount: Int get() = attachments.count { it.type == AttachmentType.FOTO }

    fun hasRecordingFor(stage: ChannelType): Boolean =
        attachments.any { it.type == stage.requiredAttachment }
}

sealed interface ContactChainEvent {
    /** Jalankan tahap sekarang (video call atau catatan teks). */
    data object RunStage : ContactChainEvent

    /** "Lewati tahap ini". */
    data object SkipStage : ContactChainEvent

    /** Lewati semua tahap sebelum [target], mis. karena izin kamera ditolak. */
    data class SkipTo(val target: ChannelType) : ContactChainEvent
}

/**
 * Menjalankan rantai kontak setahap demi setahap. Kasusnya sendiri sudah di antrean sebelum
 * layar ini dibuka, jadi tidak ada langkah di sini yang bisa menahan pengirimannya.
 * Setiap percobaan disimpan sehingga posisi rantai pulih bila aplikasi dimatikan sistem.
 */
class ContactChainViewModel(
    private val caseId: String,
    private val repository: ConsultationRepository,
    private val chain: ContactChainUseCase,
    networkStatus: Flow<NetworkCondition>,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactChainUiState(stages = chain.stages))
    val uiState: StateFlow<ContactChainUiState> = _uiState.asStateFlow()

    private var stageJob: Job? = null
    private val skipMutex = Mutex()

    private val loadJob: Job = viewModelScope.launch {
        val case = repository.getCase(caseId)
        val attempts = repository.getContactAttempts(caseId).associateBy { it.channel }
        val findings = case
            ?.let { CaseFormFields.describe(it.category, repository.getAssessmentFields(caseId)) }
            .orEmpty()
        _uiState.update { it.copy(case = case, attempts = attempts, findings = findings, isLoading = false) }
    }

    init {
        viewModelScope.launch {
            loadJob.join()
            repository.observeCases().collect { cases ->
                _uiState.update { state -> state.copy(case = cases.firstOrNull { it.id == caseId }) }
            }
        }
        viewModelScope.launch {
            loadJob.join()
            repository.observeAttachments(caseId).collect { list ->
                _uiState.update { it.copy(attachments = list) }
                sendRecordingIfReady()
            }
        }
        viewModelScope.launch {
            networkStatus.collect { status -> _uiState.update { it.copy(network = status) } }
        }
    }

    fun onEvent(event: ContactChainEvent) {
        when (event) {
            ContactChainEvent.RunStage -> runCurrentStage()
            ContactChainEvent.SkipStage -> _uiState.value.current?.let { current ->
                val next = chain.stages.getOrNull(chain.stages.indexOf(current) + 1)
                if (next != null) skipTo(next)
            }
            is ContactChainEvent.SkipTo -> skipTo(event.target)
        }
    }

    /** Setelah "Pakai", rekaman langsung dikirim tanpa menekan tombol lagi. */
    private fun sendRecordingIfReady() {
        val state = _uiState.value
        val current = state.current ?: return
        if (current.requiredAttachment != null && state.hasRecordingFor(current)) runCurrentStage()
    }

    private fun runCurrentStage() {
        val state = _uiState.value
        val case = state.case ?: return
        val stage = state.current ?: return
        if (state.running != null) return
        if (stage.requiredAttachment != null && !state.hasRecordingFor(stage)) return

        _uiState.update { it.copy(running = stage, error = null) }
        stageJob = viewModelScope.launch {
            val recorded = try {
                record(chain.runStage(case, stage))
            } finally {
                _uiState.update { it.copy(running = null) }
            }
            if (recorded) sendRecordingIfReady()
        }
    }

    private fun skipTo(target: ChannelType) {
        viewModelScope.launch {
            loadJob.join()
            skipMutex.withLock {
                // Pengiriman yang sedang berjalan dibatalkan; rekamannya tetap di antrean.
                stageJob?.cancelAndJoin()
                while (true) {
                    val state = _uiState.value
                    val case = state.case ?: break
                    val current = state.current ?: break
                    if (chain.stages.indexOf(current) >= chain.stages.indexOf(target)) break
                    if (!record(chain.runStage(case, current, skip = true))) break
                }
            }
            sendRecordingIfReady()
        }
    }

    /** Simpan percobaan lalu tampilkan; tidak terputus di tengah agar layar dan database sama. */
    private suspend fun record(attempt: ContactAttempt): Boolean = withContext(NonCancellable) {
        try {
            repository.addContactAttempt(caseId, attempt)
            _uiState.update { it.copy(attempts = it.attempts + (attempt.channel to attempt), error = null) }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update { it.copy(error = "Tahap gagal dicatat, silakan coba lagi. Data kasus tetap aman.") }
            false
        }
    }

    companion object {
        fun factory(
            caseId: String,
            repository: ConsultationRepository,
            chain: ContactChainUseCase,
            networkStatus: Flow<NetworkCondition>,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ContactChainViewModel(caseId, repository, chain, networkStatus) }
        }
    }
}
