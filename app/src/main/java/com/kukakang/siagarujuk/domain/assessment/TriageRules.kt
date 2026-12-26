package com.kukakang.siagarujuk.domain.assessment

import com.kukakang.siagarujuk.domain.model.TriageLevel

/**
 * Aturan bersama triase dan validasi tanda vital.
 *
 * SEMUA ambang di berkas assessment adalah SIMULASI EDUKATIF, disederhanakan dari pedoman
 * publik, dan WAJIB divalidasi tenaga medis sebelum dipakai di luar simulasi
 * (lihat app/src/docs/TRIAGE_SPEC.md).
 */
object TriageRules {

    // Rentang "masuk akal" untuk validateVitals(). Di luar rentang = kemungkinan salah ketik,
    // ditolak dengan pesan. Sumber: TRIAGE_SPEC.md "Prinsip umum". // SIMULASI
    const val SBP_MIN = 40.0
    const val SBP_MAX = 300.0
    const val HR_MIN = 20.0
    const val HR_MAX = 250.0
    const val RR_MIN = 4.0
    const val RR_MAX = 60.0
    const val SPO2_MIN = 50.0
    const val SPO2_MAX = 100.0
    const val TEMP_MIN = 30.0
    const val TEMP_MAX = 43.0
    const val GCS_MIN = 3
    const val GCS_MAX = 15

    /**
     * Mengembalikan pesan kesalahan bila [value] (bila ada) di luar [min]..[max], atau null bila
     * valid/kosong. Nilai null tidak memicu kesalahan (ditampilkan sebagai "belum diisi").
     */
    fun rangeError(label: String, value: Double?, min: Double, max: Double): String? {
        if (value == null) return null
        return if (value < min || value > max) {
            "$label di luar rentang masuk akal ($min–$max): $value"
        } else {
            null
        }
    }

    fun rangeError(label: String, value: Int?, min: Int, max: Int): String? {
        if (value == null) return null
        return if (value < min || value > max) {
            "$label di luar rentang masuk akal ($min–$max): $value"
        } else {
            null
        }
    }

    /**
     * Gabungan standar: bila ada kriteria merah ⇒ MERAH; jika tidak, bila ada kriteria kuning
     * ⇒ KUNING; jika tidak ⇒ HIJAU. Nilai kosong tidak memicu kriteria apa pun.
     */
    fun combine(anyRed: Boolean, anyYellow: Boolean): TriageLevel = when {
        anyRed -> TriageLevel.MERAH
        anyYellow -> TriageLevel.KUNING
        else -> TriageLevel.HIJAU
    }
}
