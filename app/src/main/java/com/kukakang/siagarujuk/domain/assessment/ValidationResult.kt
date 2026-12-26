package com.kukakang.siagarujuk.domain.assessment

/**
 * Hasil validasi rentang tanda vital. [errors] berisi pesan per field yang di luar rentang
 * masuk akal. Validasi ini TERPISAH dari [EmergencyAssessment.calculateTriage]: kasus tetap
 * boleh dikirim walau isian belum lengkap (darurat tidak boleh terblokir), tetapi nilai di
 * luar rentang ditolak dengan pesan di formulir.
 */
data class ValidationResult(val errors: List<String>) {
    val isValid: Boolean get() = errors.isEmpty()

    companion object {
        val VALID = ValidationResult(emptyList())
    }
}
