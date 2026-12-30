package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.assessment.EmergencyAssessment
import com.kukakang.siagarujuk.domain.assessment.assessmentFromFields
import com.kukakang.siagarujuk.domain.assessment.toFieldMap
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.domain.model.UserAccount
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Event formulir kasus. */
sealed interface CaseFormEvent {
    data class AliasChanged(val value: String) : CaseFormEvent

    data class ComplaintChanged(val value: String) : CaseFormEvent

    /**
     * Perubahan satu isian kategori. Nilai mentah: teks untuk angka/jam, "true"/"false" untuk
     * checkbox, `name` enum (atau null = belum dipilih) untuk pilihan.
     */
    data class FieldChanged(val key: String, val value: String?) : CaseFormEvent

    data object Submit : CaseFormEvent
}

data class CaseFormUiState(
    val category: EmergencyCategory,
    val fields: List<FormField>,
    val alias: String = "",
    val complaint: String = "",
    /** Nilai mentah per kunci formulir. */
    val values: Map<String, String?>,
    /** Kesalahan format per kunci (angka/jam tidak valid). */
    val fieldErrors: Map<String, String> = emptyMap(),
    /** Pesan rentang tanda vital dari `EmergencyAssessment.validate()`. */
    val vitalErrors: List<String> = emptyList(),
    val triageLevel: TriageLevel = TriageLevel.HIJAU,
    /** Label isian wajib yang belum diisi (dari `missingFields`). Tidak memengaruhi triase. */
    val missingFieldLabels: List<String> = emptyList(),
    val isSaving: Boolean = false,
    val saveError: String? = null,
    /** Terisi setelah kasus tersimpan; UI lalu bernavigasi kembali ke beranda. */
    val savedCaseId: String? = null,
) {
    val isDataIncomplete: Boolean get() = missingFieldLabels.isNotEmpty()

    /** Isian kosong TIDAK memblokir (darurat); hanya format salah / di luar rentang. */
    val hasBlockingErrors: Boolean get() = fieldErrors.isNotEmpty() || vitalErrors.isNotEmpty()
}

/**
 * ViewModel formulir kasus baru. Triase dihitung ulang setiap kali isian berubah
 * (kartu triase hidup), dan kasus disimpan dengan status ANTRE,
 * lalu [requestSync] menjadwalkan pengiriman.
 */
class CaseFormViewModel(
    private val category: EmergencyCategory,
    private val repository: ConsultationRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val requestSync: () -> Unit = {},
    private val currentUser: suspend () -> UserAccount? = { null },
    private val onCreated: suspend (ConsultationCase) -> Unit = {},
    newId: () -> String = { UUID.randomUUID().toString() },
) : ViewModel() {

    /** Satu formulir = satu id, sehingga simpan ulang setelah gagal tidak membuat kasus ganda. */
    private val caseId: String = newId()

    private val _uiState = MutableStateFlow(
        evaluate(
            CaseFormUiState(
                category = category,
                fields = CaseFormFields.forCategory(category),
                values = CaseFormFields.initialValues(category),
            ),
        ).first,
    )
    val uiState: StateFlow<CaseFormUiState> = _uiState.asStateFlow()

    fun onEvent(event: CaseFormEvent) {
        when (event) {
            is CaseFormEvent.AliasChanged -> _uiState.update { it.copy(alias = event.value) }
            is CaseFormEvent.ComplaintChanged -> _uiState.update { it.copy(complaint = event.value) }
            is CaseFormEvent.FieldChanged -> _uiState.update { state ->
                evaluate(state.copy(values = state.values + (event.key to event.value))).first
            }
            CaseFormEvent.Submit -> submit()
        }
    }

    private fun submit() {
        val current = _uiState.value
        if (current.isSaving || current.savedCaseId != null) return

        // Hitung ulang dengan jam sekarang agar "jam sejak last known well" segar saat disimpan.
        val (state, assessment) = evaluate(current)
        if (state.hasBlockingErrors) {
            _uiState.value = state
            return
        }
        _uiState.value = state.copy(isSaving = true, saveError = null)

        viewModelScope.launch {
            val author = currentUser()
            val case = ConsultationCase(
                id = caseId,
                alias = state.alias.trim().ifEmpty { DEFAULT_ALIAS },
                category = category,
                complaint = state.complaint.trim(),
                triageLevel = state.triageLevel,
                status = CaseStatus.ANTRE,
                syncState = SyncState.MENUNGGU,
                createdAtEpochMs = clock.millis(),
                createdBy = author?.id,
                faskesId = author?.faskesId,
            )
            try {
                repository.saveCaseWithFields(case, assessment.toFieldMap())
                requestSync()
                onCreated(case)
                _uiState.update { it.copy(isSaving = false, savedCaseId = case.id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, saveError = "Gagal menyimpan kasus: ${e.message ?: "kesalahan"}")
                }
            }
        }
    }

    /**
     * Parse nilai mentah, bangun assessment domain, lalu isi triase, kesalahan, dan isian yang
     * belum lengkap. Konversi jam dinding → jam sejak last known well dilakukan DI SINI.
     */
    private fun evaluate(state: CaseFormUiState): Pair<CaseFormUiState, EmergencyAssessment> {
        val errors = mutableMapOf<String, String>()
        val domainValues = state.values.toMutableMap()

        for (field in state.fields) {
            val text = state.values[field.key]?.trim().orEmpty()
            if (text.isEmpty()) continue
            when (field.kind) {
                FieldKind.INTEGER ->
                    if (text.toIntOrNull() == null) errors[field.key] = "Harus berupa bilangan bulat"
                FieldKind.DECIMAL ->
                    if (text.replace(',', '.').toDoubleOrNull() == null) errors[field.key] = "Harus berupa angka"
                FieldKind.CHECKBOX, FieldKind.CHOICE, FieldKind.TIME_OF_DAY -> Unit
            }
        }

        if (category == EmergencyCategory.STROKE) {
            val lkw = parseLastKnownWell(
                text = state.values[CaseFormFields.KEY_LKW_TIME],
                previousDay = state.values[CaseFormFields.KEY_LKW_PREVIOUS_DAY].toBoolean(),
                now = LocalDateTime.now(clock),
            )
            if (lkw == LastKnownWellInput.Invalid) {
                errors[CaseFormFields.KEY_LKW_TIME] = "Format jam HH:mm, mis. 08:30"
            }
            domainValues.remove(CaseFormFields.KEY_LKW_TIME)
            domainValues.remove(CaseFormFields.KEY_LKW_PREVIOUS_DAY)
            domainValues[CaseFormFields.KEY_HOURS_SINCE_LKW] =
                (lkw as? LastKnownWellInput.Hours)?.value?.toString()
        }

        val assessment = assessmentFromFields(category, domainValues)
        val evaluated = state.copy(
            fieldErrors = errors,
            vitalErrors = assessment.validate().errors,
            triageLevel = assessment.calculateTriage(),
            missingFieldLabels = assessment.missingFields.map { CaseFormFields.labelOf(category, it) },
        )
        return evaluated to assessment
    }

    companion object {
        const val DEFAULT_ALIAS = "Pasien tanpa alias"

        fun factory(
            category: EmergencyCategory,
            repository: ConsultationRepository,
            requestSync: () -> Unit,
            currentUser: suspend () -> UserAccount?,
            onCreated: suspend (ConsultationCase) -> Unit,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CaseFormViewModel(
                    category, repository,
                    requestSync = requestSync, currentUser = currentUser, onCreated = onCreated,
                )
            }
        }
    }
}
