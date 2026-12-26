package com.kukakang.siagarujuk.domain.model

/**
 * Tingkat triase. Urutan deklarasi = urutan prioritas (MERAH paling mendesak).
 * MERAH = segera/konsultasi sekarang, KUNING = perlu cepat, HIJAU = stabil.
 */
enum class TriageLevel {
    MERAH,
    KUNING,
    HIJAU,
}
