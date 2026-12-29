package com.kukakang.siagarujuk.domain

import com.kukakang.siagarujuk.domain.assessment.TraumaAssessment
import com.kukakang.siagarujuk.domain.assessment.TraumaMechanism
import com.kukakang.siagarujuk.domain.model.TriageLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class TraumaAssessmentTest {

    // Kasus #9 (TRIAGE_SPEC): GCS 12 → MERAH
    @Test
    fun kasus9_gcs12_merah() {
        val a = TraumaAssessment(mechanism = TraumaMechanism.KLL_MOTOR, gcs = 12)
        assertEquals(TriageLevel.MERAH, a.calculateTriage())
    }

    // Kasus #10 (TRIAGE_SPEC): HR 120, SBP 100 (syok indeks 1,2) → MERAH
    @Test
    fun kasus10_syokIndeks1_2_merah() {
        val a = TraumaAssessment(mechanism = TraumaMechanism.KLL_MOBIL, gcs = 15, hr = 120, sbp = 100)
        assertEquals(1.2, requireNotNull(a.shockIndex), 0.001)
        assertEquals(TriageLevel.MERAH, a.calculateTriage())
    }

    // Kasus #11 (TRIAGE_SPEC): dugaan fraktur, vital normal, GCS 15 → KUNING
    @Test
    fun kasus11_fraktur_vitalNormal_kuning() {
        val a = TraumaAssessment(
            mechanism = TraumaMechanism.JATUH,
            gcs = 15,
            sbp = 120,
            hr = 80,
            rr = 16,
            spo2 = 98,
            suspectedFracture = true,
        )
        assertEquals(TriageLevel.KUNING, a.calculateTriage())
    }

    // Kasus #12 (TRIAGE_SPEC): lecet ringan, vital normal → HIJAU
    @Test
    fun kasus12_lecetRingan_vitalNormal_hijau() {
        val a = TraumaAssessment(
            mechanism = TraumaMechanism.LAIN,
            gcs = 15,
            sbp = 120,
            hr = 80,
            rr = 16,
            spo2 = 98,
        )
        assertEquals(TriageLevel.HIJAU, a.calculateTriage())
    }

    // Tugas A1: cedera kepala dengan GCS belum terisi (null) → minimal KUNING.
    @Test
    fun cederaKepala_gcsNull_kuning() {
        val a = TraumaAssessment(mechanism = TraumaMechanism.JATUH, suspectedHeadInjury = true)
        assertEquals(TriageLevel.KUNING, a.calculateTriage())
    }

    // Tugas A1: penurunan kesadaran (LOC) dengan GCS null → minimal KUNING.
    @Test
    fun lossOfConsciousness_gcsNull_kuning() {
        val a = TraumaAssessment(mechanism = TraumaMechanism.JATUH, lossOfConsciousness = true)
        assertEquals(TriageLevel.KUNING, a.calculateTriage())
    }
}
