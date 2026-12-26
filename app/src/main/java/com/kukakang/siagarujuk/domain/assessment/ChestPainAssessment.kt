package com.kukakang.siagarujuk.domain.assessment

import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel

/**
 * Penilaian nyeri dada / SKA. Sumber: pedoman SKA prehospital (Red Cross ALS, Queensland
 * Ambulance, NSW ECAT, ESC ACVC) — lihat TRIAGE_SPEC.md §2. SEMUA ambang = SIMULASI EDUKATIF.
 *
 * Aplikasi TIDAK membaca EKG: [ecgStElevationSuspected] adalah checkbox yang diisi manusia.
 * [knownDiabetes]/[knownHypertension] ditambahkan agar kriteria KUNING "riwayat
 * jantung/diabetes/hipertensi" dapat direpresentasikan (daftar Isian asli hanya punya
 * knownCardiacHistory).
 */
class ChestPainAssessment(
    val onsetMinutes: Int? = null,
    val ongoingPain: Boolean = false,
    val radiation: Boolean = false,
    val dyspnea: Boolean = false,
    val diaphoresis: Boolean = false,
    val syncope: Boolean = false,
    val sbp: Int? = null,
    val hr: Int? = null,
    val spo2: Int? = null,
    val knownCardiacHistory: Boolean = false,
    val knownDiabetes: Boolean = false,
    val knownHypertension: Boolean = false,
    val ecgStElevationSuspected: Boolean = false,
) : EmergencyAssessment() {

    override val category = EmergencyCategory.NYERI_DADA

    override fun requiredFields(): List<String> =
        listOf("onsetMinutes", "ongoingPain", "sbp", "hr", "spo2")

    override fun fieldValues(): Map<String, Any?> = mapOf(
        "onsetMinutes" to onsetMinutes,
        "ongoingPain" to ongoingPain,
        "sbp" to sbp,
        "hr" to hr,
        "spo2" to spo2,
    )

    override fun calculateTriage(): TriageLevel {
        val anyRed =
            ecgStElevationSuspected ||
                // SBP < 90 = syok/hipotensi. // SIMULASI (Red Cross ALS ACS)
                (sbp != null && sbp < 90) ||
                // SpO2 < 90 = hipoksemia. // SIMULASI (Queensland Ambulance CPG)
                (spo2 != null && spo2 < 90) ||
                syncope ||
                // Nyeri aktif ≥ 20 menit dengan diaforesis/sesak. // SIMULASI (ESC ACVC)
                (ongoingPain && onsetMinutes != null && onsetMinutes >= 20 && (diaphoresis || dyspnea)) ||
                // HR < 40 atau > 130 = bradi/takiaritmia bermakna. // SIMULASI (NSW ECAT)
                (hr != null && (hr < 40 || hr > 130))

        // "Nyeri khas" ditafsirkan sebagai salah satu dari menjalar/diaforesis/sesak.
        val typicalPain = radiation || diaphoresis || dyspnea
        val riskHistory = knownCardiacHistory || knownDiabetes || knownHypertension

        val anyYellow =
            typicalPain ||
                (riskHistory && ongoingPain) ||
                // SpO2 90–93 = borderline. // SIMULASI (Queensland Ambulance CPG)
                (spo2 != null && spo2 in 90..93)

        return TriageRules.combine(anyRed, anyYellow)
    }

    override fun validateVitals(): ValidationResult = ValidationResult(
        listOfNotNull(
            TriageRules.rangeError("SBP", sbp, TriageRules.SBP_MIN.toInt(), TriageRules.SBP_MAX.toInt()),
            TriageRules.rangeError("HR", hr, TriageRules.HR_MIN.toInt(), TriageRules.HR_MAX.toInt()),
            TriageRules.rangeError("SpO2", spo2, TriageRules.SPO2_MIN.toInt(), TriageRules.SPO2_MAX.toInt()),
        ),
    )
}
