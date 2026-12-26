package com.kukakang.siagarujuk.domain

import com.kukakang.siagarujuk.domain.assessment.MaternalNeonatalAssessment
import com.kukakang.siagarujuk.domain.model.TriageLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class MaternalNeonatalAssessmentTest {

    // Kasus #13 (TRIAGE_SPEC): SBP 165 → MERAH
    @Test
    fun kasus13_sbp165_merah() {
        val a = MaternalNeonatalAssessment(sbp = 165)
        assertEquals(TriageLevel.MERAH, a.calculateTriage())
    }

    // Kasus #14 (TRIAGE_SPEC): kejang → MERAH
    @Test
    fun kasus14_kejang_merah() {
        val a = MaternalNeonatalAssessment(seizure = true)
        assertEquals(TriageLevel.MERAH, a.calculateTriage())
    }

    // Kasus #15 (TRIAGE_SPEC): SBP 155 dan HR 105 (dua kuning) → KUNING
    @Test
    fun kasus15_sbp155_hr105_duaKuning_kuning() {
        val a = MaternalNeonatalAssessment(sbp = 155, hr = 105)
        assertEquals(TriageLevel.KUNING, a.calculateTriage())
    }

    // Kasus #16 (TRIAGE_SPEC): SBP 155 saja (satu kuning) → HIJAU
    @Test
    fun kasus16_sbp155_saja_hijau() {
        val a = MaternalNeonatalAssessment(sbp = 155)
        assertEquals(TriageLevel.HIJAU, a.calculateTriage())
    }
}
