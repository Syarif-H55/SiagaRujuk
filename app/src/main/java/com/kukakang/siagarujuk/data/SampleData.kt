package com.kukakang.siagarujuk.data

import com.kukakang.siagarujuk.domain.assessment.ChestPainAssessment
import com.kukakang.siagarujuk.domain.assessment.EmergencyAssessment
import com.kukakang.siagarujuk.domain.assessment.MaternalNeonatalAssessment
import com.kukakang.siagarujuk.domain.assessment.StrokeAssessment
import com.kukakang.siagarujuk.domain.assessment.TraumaAssessment
import com.kukakang.siagarujuk.domain.assessment.TraumaMechanism
import com.kukakang.siagarujuk.domain.assessment.toFieldMap
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase

/** Kasus contoh beserta isian kategorinya. */
data class SampleCase(val case: ConsultationCase, val fields: Map<String, String?>)

/**
 * 10 kasus fiktif dari UI_AND_SEED.md. Id tetap, sehingga memuat ulang tidak membuat ganda.
 * Isian B-03 sengaja tidak lengkap (sesuai dokumen) untuk memicu "Perlu data tambahan".
 */
object SampleData {
    private const val ID_PREFIX = "contoh-"
    private const val GAP_MS = 3 * 60_000L

    fun isSample(caseId: String): Boolean = caseId.startsWith(ID_PREFIX)

    /** Dibuat berselang 3 menit ke belakang dari [nowMs] agar waktu tunggunya berbeda. */
    fun cases(nowMs: Long): List<SampleCase> = definitions.mapIndexed { index, (code, complaint, assessment) ->
        SampleCase(
            case = ConsultationCase(
                id = ID_PREFIX + code,
                alias = "Pasien $code",
                category = assessment.category,
                complaint = complaint,
                triageLevel = assessment.calculateTriage(),
                status = CaseStatus.ANTRE,
                createdAtEpochMs = nowMs - (index + 1) * GAP_MS,
            ),
            fields = assessment.toFieldMap(),
        )
    }

    private val definitions: List<Triple<String, String, EmergencyAssessment>> = listOf(
        Triple(
            "A-01", "Pria 62 tahun, wajah mencong, onset 90 menit lalu",
            StrokeAssessment(hoursSinceLastKnownWell = 1.5, facialDroop = true, sbp = 180, dbp = 100, glucoseMgDl = 140),
        ),
        Triple(
            "A-02", "Wanita 70 tahun, bicara pelo, terakhir normal kemarin pagi",
            StrokeAssessment(hoursSinceLastKnownWell = 30.0, speechAbnormal = true),
        ),
        Triple(
            "B-01", "Pria 55 tahun, nyeri menjalar ke lengan, berkeringat dingin, TD 100/60",
            ChestPainAssessment(
                onsetMinutes = 30, ongoingPain = true, radiation = true, diaphoresis = true,
                sbp = 100, hr = 96, spo2 = 96, ecgStElevationSuspected = true,
            ),
        ),
        Triple(
            "B-02", "Wanita 48 tahun, nyeri tajam saat bernapas",
            ChestPainAssessment(onsetMinutes = 60, ongoingPain = true, sbp = 120, hr = 80, spo2 = 98),
        ),
        Triple(
            "B-03", "Pria 66 tahun, diabetes, nyeri masih berlangsung",
            ChestPainAssessment(ongoingPain = true, knownDiabetes = true, spo2 = 92),
        ),
        Triple(
            "C-01", "Kecelakaan motor, kesadaran menurun",
            TraumaAssessment(mechanism = TraumaMechanism.KLL_MOTOR, gcs = 12, sbp = 85, hr = 125, rr = 24, spo2 = 94),
        ),
        Triple(
            "C-02", "Jatuh, dugaan patah lengan",
            TraumaAssessment(
                mechanism = TraumaMechanism.JATUH, gcs = 15, sbp = 125, hr = 80, rr = 18, spo2 = 98,
                suspectedFracture = true,
            ),
        ),
        Triple(
            "C-03", "Lecet ringan",
            TraumaAssessment(mechanism = TraumaMechanism.LAIN, gcs = 15, sbp = 120, hr = 76, rr = 16, spo2 = 99),
        ),
        Triple(
            "D-01", "Hamil 36 minggu, sakit kepala hebat",
            MaternalNeonatalAssessment(
                gestationalAgeWeeks = 36, sbp = 170, dbp = 115, hr = 98, rr = 18, spo2 = 98, severeHeadache = true,
            ),
        ),
        Triple(
            "D-02", "Hamil 38 minggu, tekanan darah meningkat tanpa gejala lain",
            MaternalNeonatalAssessment(gestationalAgeWeeks = 38, sbp = 152, dbp = 92, hr = 104, rr = 18, spo2 = 98),
        ),
    )
}
