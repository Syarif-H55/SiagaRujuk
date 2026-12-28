package com.kukakang.siagarujuk.viewmodel

import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/** Hasil konversi input jam "terakhir terlihat normal". */
sealed interface LastKnownWellInput {
    /** Isian kosong: onset tidak diketahui (domain menerima null). */
    data object Empty : LastKnownWellInput

    data class Hours(val value: Double) : LastKnownWellInput

    /** Format salah; formulir menampilkan pesan dan domain menerima null. */
    data object Invalid : LastKnownWellInput
}

private val TIME_PATTERN = Regex("""^(\d{1,2})[:.](\d{2})$""")

/**
 * Konversi jam dinding (HH:mm, titik juga diterima) menjadi jam sejak *last known well*.
 * Konversi ini sengaja di lapisan ViewModel; domain hanya menerima `hoursSinceLastKnownWell`.
 *
 * Aturan tanggal:
 * - [previousDay] = true  ⇒ jam tersebut KEMARIN.
 * - [previousDay] = false ⇒ jam tersebut HARI INI; bila jam itu belum lewat (di masa depan),
 *   dianggap kemarin (mis. pukul 07:00 diisi 22:00 ⇒ semalam).
 */
fun parseLastKnownWell(text: String?, previousDay: Boolean, now: LocalDateTime): LastKnownWellInput {
    val trimmed = text?.trim().orEmpty()
    if (trimmed.isEmpty()) return LastKnownWellInput.Empty

    val match = TIME_PATTERN.matchEntire(trimmed) ?: return LastKnownWellInput.Invalid
    val hour = match.groupValues[1].toInt()
    val minute = match.groupValues[2].toInt()
    if (hour !in 0..23 || minute !in 0..59) return LastKnownWellInput.Invalid

    val time = LocalTime.of(hour, minute)
    val candidate = if (previousDay) {
        now.toLocalDate().minusDays(1).atTime(time)
    } else {
        val today = now.toLocalDate().atTime(time)
        if (today.isAfter(now)) today.minusDays(1) else today
    }
    val minutes = Duration.between(candidate, now).toMinutes()
    return LastKnownWellInput.Hours(minutes / 60.0)
}
