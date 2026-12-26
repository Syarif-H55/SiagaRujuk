package com.kukakang.siagarujuk.domain.assessment

import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel

/**
 * Dasar penilaian gawat darurat per kategori. Tiap subclass menyimpan isiannya sendiri,
 * menghitung triase, dan memvalidasi rentang tanda vitalnya.
 *
 * Kontrak:
 * - [calculateTriage] TIDAK boleh melempar pengecualian untuk nilai kosong — darurat tidak
 *   boleh terblokir; nilai kosong diperlakukan sebagai kriteria tak terpicu.
 * - [validate] memeriksa rentang tanda vital secara terpisah (untuk peringatan formulir).
 */
abstract class EmergencyAssessment {

    abstract val category: EmergencyCategory

    /** Nama field yang sebaiknya terisi untuk penilaian yang lengkap (untuk peringatan UI). */
    abstract fun requiredFields(): List<String>

    /** Nilai field saat ini (nama → nilai; null = belum diisi). Untuk menghitung [missingFields]. */
    protected abstract fun fieldValues(): Map<String, Any?>

    /**
     * Daftar [requiredFields] yang nilainya masih null (untuk peringatan UI).
     * TIDAK memengaruhi [calculateTriage]: darurat tetap boleh dikirim walau isian belum lengkap.
     */
    val missingFields: List<String>
        get() {
            val values = fieldValues()
            return requiredFields().filter { values[it] == null }
        }

    abstract fun calculateTriage(): TriageLevel

    /** Validasi rentang tanda vital. Public agar formulir bisa memanggil; delegasi ke [validateVitals]. */
    fun validate(): ValidationResult = validateVitals()

    protected abstract fun validateVitals(): ValidationResult
}
