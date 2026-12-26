package com.kukakang.siagarujuk.domain

import com.kukakang.siagarujuk.domain.assessment.StrokeAssessment
import com.kukakang.siagarujuk.domain.model.TriageLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class StrokeAssessmentTest {

    // Kasus #1 (TRIAGE_SPEC): wajah turun, onset 2 jam, GCS 15 → MERAH
    @Test
    fun kasus1_wajahTurun_onset2jam_gcs15_merah() {
        val a = StrokeAssessment(hoursSinceLastKnownWell = 2.0, facialDroop = true, gcs = 15)
        assertEquals(TriageLevel.MERAH, a.calculateTriage())
    }

    // Kasus #2 (TRIAGE_SPEC): tanda CPSS positif, onset 30 jam → KUNING
    @Test
    fun kasus2_cpssPositif_onset30jam_kuning() {
        val a = StrokeAssessment(hoursSinceLastKnownWell = 30.0, speechAbnormal = true, gcs = 15)
        assertEquals(TriageLevel.KUNING, a.calculateTriage())
    }

    // Kasus #3 (TRIAGE_SPEC): tanpa tanda CPSS, GCS 15 → HIJAU
    @Test
    fun kasus3_tanpaCpss_gcs15_hijau() {
        val a = StrokeAssessment(hoursSinceLastKnownWell = 1.0, gcs = 15)
        assertEquals(TriageLevel.HIJAU, a.calculateTriage())
    }

    // Kasus #4 (TRIAGE_SPEC): GCS 7 → MERAH
    @Test
    fun kasus4_gcs7_merah() {
        val a = StrokeAssessment(gcs = 7)
        assertEquals(TriageLevel.MERAH, a.calculateTriage())
    }

    // Onset tidak diketahui (null) dengan tanda CPSS → KUNING (bukan MERAH).
    @Test
    fun cpssPositif_onsetTidakDiketahui_kuning() {
        val a = StrokeAssessment(hoursSinceLastKnownWell = null, armDrift = true, gcs = 15)
        assertEquals(TriageLevel.KUNING, a.calculateTriage())
    }
}
