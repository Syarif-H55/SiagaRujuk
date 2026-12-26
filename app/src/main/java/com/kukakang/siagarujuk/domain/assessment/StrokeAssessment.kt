package com.kukakang.siagarujuk.domain.assessment

import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel

/**
 * Penilaian stroke. Sumber: Cincinnati Prehospital Stroke Scale (CPSS) + protokol AHA/Red Cross
 * untuk waktu onset dan GCS (lihat TRIAGE_SPEC.md §1). SEMUA ambang = SIMULASI EDUKATIF.
 *
 * [hoursSinceLastKnownWell] = jam sejak *last known well* (bila bangun dengan gejala, pakai waktu
 * terakhir tidur). null = tidak diketahui.
 */
class StrokeAssessment(
    val hoursSinceLastKnownWell: Double? = null,
    val facialDroop: Boolean = false,
    val armDrift: Boolean = false,
    val speechAbnormal: Boolean = false,
    val gcs: Int? = null,
    val sbp: Int? = null,
    val dbp: Int? = null,
    val glucoseMgDl: Int? = null,
) : EmergencyAssessment() {

    override val category = EmergencyCategory.STROKE

    override fun requiredFields(): List<String> =
        listOf("hoursSinceLastKnownWell", "facialDroop", "armDrift", "speechAbnormal")

    override fun fieldValues(): Map<String, Any?> = mapOf(
        "hoursSinceLastKnownWell" to hoursSinceLastKnownWell,
        "facialDroop" to facialDroop,
        "armDrift" to armDrift,
        "speechAbnormal" to speechAbnormal,
    )

    override fun calculateTriage(): TriageLevel {
        val cpssPositive = facialDroop || armDrift || speechAbnormal
        val onsetKnown = hoursSinceLastKnownWell != null
        // Onset ≤ 24 jam = kandidat alarm stroke. // SIMULASI (AHA/ASA, Red Cross ALS)
        val onsetWithin24h = hoursSinceLastKnownWell != null && hoursSinceLastKnownWell <= 24.0

        val anyRed =
            (cpssPositive && onsetWithin24h) ||
                // GCS ≤ 8 = ancaman jalan napas. // SIMULASI (AHA/ASA)
                (gcs != null && gcs <= 8)

        val anyYellow =
            (cpssPositive && (!onsetKnown || (hoursSinceLastKnownWell ?: 0.0) > 24.0)) ||
                // GCS 9–13 tanpa tanda CPSS. // SIMULASI (AHA/ASA)
                (!cpssPositive && gcs != null && gcs in 9..13)

        return TriageRules.combine(anyRed, anyYellow)
    }

    override fun validateVitals(): ValidationResult = ValidationResult(
        listOfNotNull(
            TriageRules.rangeError("SBP", sbp, TriageRules.SBP_MIN.toInt(), TriageRules.SBP_MAX.toInt()),
            TriageRules.rangeError("DBP", dbp, TriageRules.SBP_MIN.toInt(), TriageRules.SBP_MAX.toInt()),
            TriageRules.rangeError("GCS", gcs, TriageRules.GCS_MIN, TriageRules.GCS_MAX),
        ),
    )
}
