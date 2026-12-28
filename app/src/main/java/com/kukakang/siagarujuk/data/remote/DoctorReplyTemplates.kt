package com.kukakang.siagarujuk.data.remote

import com.kukakang.siagarujuk.domain.assessment.assessmentFromFields
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.TriageLevel

/**
 * Balasan dokter templat. BUKAN saran medis. // SIMULASI
 * Data tambahan hanya diminta bila isian wajib kosong dan kasus tidak MERAH, agar kasus paling
 * gawat tidak tertahan.
 */
fun templateReply(case: ConsultationCase, fields: Map<String, String?>, nowMs: Long): DoctorReply {
    val incomplete = assessmentFromFields(case.category, fields).missingFields.isNotEmpty()
    val (decision, advice) = when {
        case.triageLevel == TriageLevel.MERAH ->
            DoctorDecision.RUJUK to "Segera rujuk, siapkan transport, pertahankan jalan napas."
        incomplete ->
            DoctorDecision.PERLU_DATA_TAMBAHAN to
                "Isian wajib belum lengkap. Kirim data tambahan lewat foto, klip, atau voice note."
        case.triageLevel == TriageLevel.KUNING ->
            DoctorDecision.RUJUK to "Rujuk hari ini, pantau tanda vital berkala, hubungi lagi bila memburuk."
        else ->
            DoctorDecision.OBSERVASI to "Observasi di puskesmas dan ulangi penilaian bila keluhan berubah."
    }
    return DoctorReply(
        id = "balasan-${case.id}",
        caseId = case.id,
        decision = decision,
        advice = "$advice (Simulasi)",
        createdAtEpochMs = nowMs,
    )
}
