package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.data.prefs.UserPrefs
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.repository.AttachmentStorage
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CapturePhase {
    /** Menunggu preferensi (batas durasi, hemat data). */
    MEMUAT,
    SIAP,

    /** Kamera/mikrofon sedang bekerja. */
    MEREKAM,

    /** Menunggu "Ulangi" atau "Pakai". */
    TINJAU,
    MENYIMPAN,
    TERSIMPAN,
}

data class CaptureUiState(
    val type: AttachmentType,
    val phase: CapturePhase = CapturePhase.MEMUAT,
    val limitMs: Long = 0,
    val elapsedMs: Long = 0,
    val dataSaver: Boolean = false,
    /** Berkas sementara tujuan rekaman. */
    val outputPath: String,
    val error: String? = null,
) {
    val remainingMs: Long get() = (limitMs - elapsedMs).coerceAtLeast(0)
}

sealed interface CaptureEvent {
    data object Started : CaptureEvent
    data class Progress(val elapsedMs: Long) : CaptureEvent

    /** [durationMs] null untuk foto. */
    data class Finished(val durationMs: Long?) : CaptureEvent
    data class Failed(val message: String) : CaptureEvent
    data object Retake : CaptureEvent
    data object Use : CaptureEvent
}

/** Hitung mundur mm:ss, dibulatkan ke atas agar mulai tepat dari batasnya. */
fun formatCountdown(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0) + 999) / 1000
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}

/** Alur satu lampiran: siap → merekam → tinjau → simpan. Perekamnya sendiri ada di layar. */
class CaptureViewModel(
    private val caseId: String,
    type: AttachmentType,
    private val repository: ConsultationRepository,
    private val storage: AttachmentStorage,
    prefs: Flow<UserPrefs>,
    private val requestSync: () -> Unit,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptureUiState(type = type, outputPath = storage.newTempPath(type)))
    val uiState: StateFlow<CaptureUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = prefs.first()
            _uiState.update {
                it.copy(
                    phase = CapturePhase.SIAP,
                    limitMs = loaded.clipLimitMinutes * 60_000L,
                    dataSaver = loaded.dataSaver,
                )
            }
        }
    }

    fun onEvent(event: CaptureEvent) {
        val phase = _uiState.value.phase
        when (event) {
            CaptureEvent.Started -> if (phase == CapturePhase.SIAP) {
                _uiState.update { it.copy(phase = CapturePhase.MEREKAM, elapsedMs = 0, error = null) }
            }
            is CaptureEvent.Progress -> if (phase == CapturePhase.MEREKAM) {
                _uiState.update { it.copy(elapsedMs = event.elapsedMs) }
            }
            is CaptureEvent.Finished -> if (phase == CapturePhase.MEREKAM) {
                _uiState.update { it.copy(phase = CapturePhase.TINJAU, elapsedMs = event.durationMs ?: 0) }
            }
            is CaptureEvent.Failed -> if (phase == CapturePhase.MEREKAM) reset(event.message)
            CaptureEvent.Retake -> if (phase == CapturePhase.TINJAU) reset(error = null)
            CaptureEvent.Use -> if (phase == CapturePhase.TINJAU) save()
        }
    }

    private fun reset(error: String?) {
        storage.discard(_uiState.value.outputPath)
        _uiState.update {
            it.copy(
                phase = CapturePhase.SIAP,
                elapsedMs = 0,
                outputPath = storage.newTempPath(it.type),
                error = error,
            )
        }
    }

    private fun save() {
        val state = _uiState.value
        _uiState.update { it.copy(phase = CapturePhase.MENYIMPAN, error = null) }
        viewModelScope.launch {
            var storedPath: String? = null
            try {
                val path = storage.store(state.outputPath, caseId, state.type, compress = state.dataSaver)
                storedPath = path
                repository.addAttachment(
                    Attachment(
                        id = UUID.randomUUID().toString(),
                        caseId = caseId,
                        type = state.type,
                        path = path,
                        createdAtEpochMs = now(),
                        durationMs = state.elapsedMs.takeIf { state.type != AttachmentType.FOTO },
                    ),
                )
                requestSync()
                _uiState.update { it.copy(phase = CapturePhase.TERSIMPAN) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                storedPath?.let(storage::discard)
                reset("Lampiran gagal disimpan. Silakan ulangi; data kasus tetap aman.")
            }
        }
    }

    override fun onCleared() {
        storage.discard(_uiState.value.outputPath)
    }

    companion object {
        fun factory(
            caseId: String,
            type: AttachmentType,
            repository: ConsultationRepository,
            storage: AttachmentStorage,
            prefs: Flow<UserPrefs>,
            requestSync: () -> Unit,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CaptureViewModel(caseId, type, repository, storage, prefs, requestSync) }
        }
    }
}
