package com.kukakang.siagarujuk.viewmodel

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class LastKnownWellTest {

    private val now = LocalDateTime.of(2026, 12, 27, 10, 0)

    private fun hours(text: String?, previousDay: Boolean = false): Double =
        (parseLastKnownWell(text, previousDay, now) as LastKnownWellInput.Hours).value

    @Test
    fun jamHariIni_selisihBenar() {
        assertEquals(1.5, hours("08:30"), 0.0001)
    }

    @Test
    fun titikJugaDiterima() {
        assertEquals(2.0, hours("8.00"), 0.0001)
    }

    @Test
    fun jamYangBelumLewat_dianggapKemarin() {
        // Pukul 10:00 diisi 22:00 ⇒ semalam, 12 jam lalu.
        assertEquals(12.0, hours("22:00"), 0.0001)
    }

    @Test
    fun penandaKemarin_mundurSatuHari() {
        // Seed #2: "terakhir normal kemarin pagi" ⇒ > 24 jam ⇒ KUNING bila CPSS positif.
        assertEquals(26.0, hours("08:00", previousDay = true), 0.0001)
        assertEquals(12.0, hours("22:00", previousDay = true), 0.0001)
    }

    @Test
    fun kosong_tidakDiketahui() {
        assertEquals(LastKnownWellInput.Empty, parseLastKnownWell("  ", false, now))
        assertEquals(LastKnownWellInput.Empty, parseLastKnownWell(null, false, now))
    }

    @Test
    fun formatSalah_invalid() {
        listOf("25:00", "10:60", "abc", "1030", "10:5").forEach {
            assertEquals(it, LastKnownWellInput.Invalid, parseLastKnownWell(it, false, now))
        }
    }
}
