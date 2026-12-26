package com.kukakang.siagarujuk.domain.assessment

import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel

/** Derajat perdarahan pervaginam. */
enum class BleedingLevel {
    TIDAK,
    SEDIKIT,
    BANYAK,
}

/** Tingkat kesadaran (AVPU disederhanakan). */
enum class Consciousness {
    SADAR,
    SUARA,
    NYERI,
    TIDAK_RESPON,
}

/**
 * Kegawatan ibu-bayi. Sumber: Modified Early Obstetric Warning System (MEOWS) + Maternal Early
 * Warning Criteria; hipertensi berat ≥ 160/110 (lihat TRIAGE_SPEC.md §4). Bagian bayi baru lahir
 * dan "tambahan tim" adalah penyederhanaan tim, BUKAN dari satu pedoman tertentu.
 * SEMUA ambang = SIMULASI EDUKATIF.
 *
 * Penggabungan MEOWS: 1 kriteria merah ⇒ MERAH; ≥ 2 kriteria kuning ⇒ KUNING; 1 kuning saja
 * ⇒ HIJAU (kecuali tambahan tim seperti preeklamsia).
 */
class MaternalNeonatalAssessment(
    val gestationalAgeWeeks: Int? = null,
    val sbp: Int? = null,
    val dbp: Int? = null,
    val hr: Int? = null,
    val rr: Int? = null,
    val spo2: Int? = null,
    val tempC: Double? = null,
    val vaginalBleeding: BleedingLevel = BleedingLevel.TIDAK,
    val seizure: Boolean = false,
    val severeHeadache: Boolean = false,
    val visualDisturbance: Boolean = false,
    val laborSigns: Boolean = false,
    val consciousness: Consciousness = Consciousness.SADAR,
    val babyBreathing: Boolean? = null,
    val babyCrying: Boolean? = null,
) : EmergencyAssessment() {

    override val category = EmergencyCategory.IBU_BAYI

    override fun requiredFields(): List<String> =
        listOf("gestationalAgeWeeks", "sbp", "dbp", "hr", "rr", "spo2", "consciousness")

    override fun fieldValues(): Map<String, Any?> = mapOf(
        "gestationalAgeWeeks" to gestationalAgeWeeks,
        "sbp" to sbp,
        "dbp" to dbp,
        "hr" to hr,
        "rr" to rr,
        "spo2" to spo2,
        "consciousness" to consciousness,
    )

    override fun calculateTriage(): TriageLevel {
        // --- Kriteria MERAH (MEOWS merah; satu saja cukup). // SIMULASI (MEOWS/MEWC) ---
        val redCriteria = listOf(
            rr != null && (rr < 10 || rr > 30),
            spo2 != null && spo2 < 95,
            tempC != null && (tempC < 35.0 || tempC > 38.0),
            sbp != null && (sbp < 90 || sbp > 160),
            dbp != null && dbp > 100,
            hr != null && (hr < 40 || hr > 120),
            consciousness == Consciousness.NYERI || consciousness == Consciousness.TIDAK_RESPON,
            // Tambahan tim (bukan dari satu pedoman). // SIMULASI
            seizure,
            vaginalBleeding == BleedingLevel.BANYAK,
            babyBreathing == false || babyCrying == false,
        )
        if (redCriteria.any { it }) return TriageLevel.MERAH

        // --- Kriteria KUNING (hitung; perlu ≥ 2). // SIMULASI (MEOWS kuning) ---
        val yellowCriteria = listOf(
            rr != null && rr in 21..30,
            tempC != null && tempC >= 35.0 && tempC <= 36.0,
            sbp != null && ((sbp in 90..100) || (sbp in 150..160)),
            dbp != null && dbp in 90..100,
            hr != null && ((hr in 40..50) || (hr in 100..120)),
            consciousness == Consciousness.SUARA,
        )
        val yellowCount = yellowCriteria.count { it }

        // Tambahan tim yang memicu KUNING walau hanya satu. // SIMULASI
        val preeclampsiaSign =
            (severeHeadache || visualDisturbance) &&
                ((sbp != null && sbp >= 140) || (dbp != null && dbp >= 90))
        val bleedingWithAbnormalVital =
            vaginalBleeding == BleedingLevel.SEDIKIT && yellowCount >= 1

        return if (yellowCount >= 2 || preeclampsiaSign || bleedingWithAbnormalVital) {
            TriageLevel.KUNING
        } else {
            TriageLevel.HIJAU
        }
    }

    override fun validateVitals(): ValidationResult = ValidationResult(
        listOfNotNull(
            TriageRules.rangeError("SBP", sbp, TriageRules.SBP_MIN.toInt(), TriageRules.SBP_MAX.toInt()),
            TriageRules.rangeError("DBP", dbp, TriageRules.SBP_MIN.toInt(), TriageRules.SBP_MAX.toInt()),
            TriageRules.rangeError("HR", hr, TriageRules.HR_MIN.toInt(), TriageRules.HR_MAX.toInt()),
            TriageRules.rangeError("RR", rr, TriageRules.RR_MIN.toInt(), TriageRules.RR_MAX.toInt()),
            TriageRules.rangeError("SpO2", spo2, TriageRules.SPO2_MIN.toInt(), TriageRules.SPO2_MAX.toInt()),
            TriageRules.rangeError("Suhu", tempC, TriageRules.TEMP_MIN, TriageRules.TEMP_MAX),
        ),
    )
}
