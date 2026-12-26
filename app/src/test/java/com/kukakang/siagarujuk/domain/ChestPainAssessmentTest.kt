package com.kukakang.siagarujuk.domain

import com.kukakang.siagarujuk.domain.assessment.ChestPainAssessment
import com.kukakang.siagarujuk.domain.model.TriageLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class ChestPainAssessmentTest {

    // Kasus #5 (TRIAGE_SPEC): SBP 85 → MERAH
    @Test
    fun kasus5_sbp85_merah() {
        val a = ChestPainAssessment(sbp = 85)
        assertEquals(TriageLevel.MERAH, a.calculateTriage())
    }

    // Kasus #6 (TRIAGE_SPEC): ST-elevasi dicentang → MERAH
    @Test
    fun kasus6_stElevasi_merah() {
        val a = ChestPainAssessment(ecgStElevationSuspected = true, sbp = 120, hr = 80, spo2 = 98)
        assertEquals(TriageLevel.MERAH, a.calculateTriage())
    }

    // Kasus #7 (TRIAGE_SPEC): nyeri 10 menit, tanpa tanda lain, vital normal, tanpa riwayat → HIJAU
    @Test
    fun kasus7_nyeri10menit_vitalNormal_hijau() {
        val a = ChestPainAssessment(
            onsetMinutes = 10,
            ongoingPain = true,
            sbp = 120,
            hr = 80,
            spo2 = 98,
        )
        assertEquals(TriageLevel.HIJAU, a.calculateTriage())
    }

    // Kasus #8 (TRIAGE_SPEC): SpO2 92, nyeri aktif, diabetes → KUNING
    @Test
    fun kasus8_spo2_92_nyeriAktif_diabetes_kuning() {
        val a = ChestPainAssessment(
            ongoingPain = true,
            spo2 = 92,
            knownDiabetes = true,
        )
        assertEquals(TriageLevel.KUNING, a.calculateTriage())
    }
}
