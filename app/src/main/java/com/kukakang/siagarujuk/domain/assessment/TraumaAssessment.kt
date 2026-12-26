package com.kukakang.siagarujuk.domain.assessment

import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel

/** Mekanisme cedera. */
enum class TraumaMechanism {
    KLL_MOTOR,
    KLL_MOBIL,
    JATUH,
    LAIN,
}

/**
 * Penilaian trauma / kecelakaan / cedera kepala. Sumber: kriteria fisiologis National Trauma
 * Triage Protocol (GCS ≤ 13, hipotensi, laju napas) + syok indeks + ATLS (lihat TRIAGE_SPEC.md §3).
 * SEMUA ambang = SIMULASI EDUKATIF; angka SBP/RR/syok indeks perlu diverifikasi ulang ke sumber asli.
 *
 * [highEnergyMechanism] diisi petugas (checkbox): enum [mechanism] saja tidak membawa data
 * kecepatan/ketinggian untuk menentukan "berenergi tinggi".
 */
class TraumaAssessment(
    val mechanism: TraumaMechanism? = null,
    val highEnergyMechanism: Boolean = false,
    val gcs: Int? = null,
    val sbp: Int? = null,
    val hr: Int? = null,
    val rr: Int? = null,
    val spo2: Int? = null,
    val activeBleeding: Boolean = false,
    val suspectedHeadInjury: Boolean = false,
    val suspectedNeckSpine: Boolean = false,
    val suspectedFracture: Boolean = false,
    val lossOfConsciousness: Boolean = false,
) : EmergencyAssessment() {

    override val category = EmergencyCategory.TRAUMA

    override fun requiredFields(): List<String> =
        listOf("mechanism", "gcs", "sbp", "hr", "rr", "spo2")

    override fun fieldValues(): Map<String, Any?> = mapOf(
        "mechanism" to mechanism,
        "gcs" to gcs,
        "sbp" to sbp,
        "hr" to hr,
        "rr" to rr,
        "spo2" to spo2,
    )

    /** Syok indeks = HR / SBP, hanya bila keduanya ada. */
    val shockIndex: Double?
        get() = if (hr != null && sbp != null && sbp > 0) hr.toDouble() / sbp.toDouble() else null

    override fun calculateTriage(): TriageLevel {
        val si = shockIndex
        val anyRed =
            // GCS ≤ 13. // SIMULASI (National Trauma Triage Protocol)
            (gcs != null && gcs <= 13) ||
                // SBP < 90 = hipotensi. // SIMULASI (NTTP)
                (sbp != null && sbp < 90) ||
                // RR < 10 atau > 29. // SIMULASI (NTTP)
                (rr != null && (rr < 10 || rr > 29)) ||
                // SpO2 < 90. // SIMULASI (ATLS ABCDE)
                (spo2 != null && spo2 < 90) ||
                // Syok indeks ≥ 1,0. // SIMULASI (NTTP/ATLS, perlu verifikasi)
                (si != null && si >= 1.0) ||
                activeBleeding

        val anyYellow =
            // Cedera kepala / LOC = minimal KUNING, walau GCS belum terisi. // SIMULASI (NTTP)
            // (GCS ≤ 13 tetap MERAH karena presedensi kriteria merah di atas.)
            suspectedHeadInjury || lossOfConsciousness ||
                suspectedFracture ||
                suspectedNeckSpine ||
                // Mekanisme berenergi tinggi dengan tanda vital normal (merah menang bila vital abnormal). // SIMULASI (NTTP)
                highEnergyMechanism ||
                // Syok indeks 0,7–0,99. // SIMULASI (NTTP/ATLS, perlu verifikasi)
                (si != null && si >= 0.7 && si < 1.0)

        return TriageRules.combine(anyRed, anyYellow)
    }

    override fun validateVitals(): ValidationResult = ValidationResult(
        listOfNotNull(
            TriageRules.rangeError("GCS", gcs, TriageRules.GCS_MIN, TriageRules.GCS_MAX),
            TriageRules.rangeError("SBP", sbp, TriageRules.SBP_MIN.toInt(), TriageRules.SBP_MAX.toInt()),
            TriageRules.rangeError("HR", hr, TriageRules.HR_MIN.toInt(), TriageRules.HR_MAX.toInt()),
            TriageRules.rangeError("RR", rr, TriageRules.RR_MIN.toInt(), TriageRules.RR_MAX.toInt()),
            TriageRules.rangeError("SpO2", spo2, TriageRules.SPO2_MIN.toInt(), TriageRules.SPO2_MAX.toInt()),
        ),
    )
}
