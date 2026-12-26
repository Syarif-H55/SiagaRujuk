package com.kukakang.siagarujuk.domain

import com.kukakang.siagarujuk.domain.assessment.ChestPainAssessment
import com.kukakang.siagarujuk.domain.assessment.MaternalNeonatalAssessment
import com.kukakang.siagarujuk.domain.assessment.StrokeAssessment
import com.kukakang.siagarujuk.domain.assessment.TraumaAssessment
import com.kukakang.siagarujuk.domain.assessment.TraumaMechanism
import com.kukakang.siagarujuk.domain.model.TriageLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TriageRulesTest {

    // Kasus #17 (TRIAGE_SPEC): semua nilai kosong (null) → tidak crash, level dari isian yang ada.
    // Tanpa kriteria apa pun, hasil adalah HIJAU (fallthrough) untuk keempat kategori.
    @Test
    fun kasus17_semuaNull_tidakCrash_hijau() {
        assertEquals(TriageLevel.HIJAU, StrokeAssessment().calculateTriage())
        assertEquals(TriageLevel.HIJAU, ChestPainAssessment().calculateTriage())
        assertEquals(TriageLevel.HIJAU, TraumaAssessment().calculateTriage())
        assertEquals(TriageLevel.HIJAU, MaternalNeonatalAssessment().calculateTriage())
    }

    // Kasus #17 pendamping: nilai kosong + validate() tidak menghasilkan error.
    @Test
    fun kasus17_semuaNull_validasiTidakError() {
        assertTrue(StrokeAssessment().validate().isValid)
        assertTrue(ChestPainAssessment().validate().isValid)
        assertTrue(TraumaAssessment().validate().isValid)
        assertTrue(MaternalNeonatalAssessment().validate().isValid)
    }

    // Kasus #18 (TRIAGE_SPEC): nilai di luar rentang validateVitals() ditolak dengan pesan.
    @Test
    fun kasus18_diLuarRentang_ditolakDenganPesan() {
        val stroke = StrokeAssessment(gcs = 20).validate()
        assertFalse(stroke.isValid)
        assertTrue(stroke.errors.any { it.contains("GCS") })

        val chest = ChestPainAssessment(spo2 = 120).validate()
        assertFalse(chest.isValid)
        assertTrue(chest.errors.any { it.contains("SpO2") })

        val trauma = TraumaAssessment(sbp = 500).validate()
        assertFalse(trauma.isValid)
        assertTrue(trauma.errors.any { it.contains("SBP") })

        val maternal = MaternalNeonatalAssessment(tempC = 50.0).validate()
        assertFalse(maternal.isValid)
        assertTrue(maternal.errors.any { it.contains("Suhu") })
    }

    // Nilai dalam rentang → valid.
    @Test
    fun nilaiDalamRentang_valid() {
        assertTrue(TraumaAssessment(gcs = 15, sbp = 120, hr = 80, rr = 16, spo2 = 98).validate().isValid)
    }

    // Tugas A2: missingFields mendaftar isian wajib yang null, tanpa mengubah triase.
    @Test
    fun missingFields_strokeKosong_hanyaFieldNullable() {
        val a = StrokeAssessment()
        // hoursSinceLastKnownWell (nullable) belum diisi → missing.
        assertTrue(a.missingFields.contains("hoursSinceLastKnownWell"))
        // Field Boolean (default false, non-null) TIDAK dianggap missing.
        assertFalse(a.missingFields.contains("facialDroop"))
        assertFalse(a.missingFields.contains("armDrift"))
        assertFalse(a.missingFields.contains("speechAbnormal"))
        // Triase tidak berubah oleh missingFields.
        assertEquals(TriageLevel.HIJAU, a.calculateTriage())
    }

    @Test
    fun missingFields_tidakMengubahTriase_traumaTetapMerah() {
        val a = TraumaAssessment(mechanism = TraumaMechanism.KLL_MOTOR, gcs = 12)
        assertTrue(a.missingFields.containsAll(listOf("sbp", "hr", "rr", "spo2")))
        assertFalse(a.missingFields.contains("gcs"))
        assertFalse(a.missingFields.contains("mechanism"))
        // GCS 12 ⇒ tetap MERAH meski banyak field belum diisi.
        assertEquals(TriageLevel.MERAH, a.calculateTriage())
    }

    @Test
    fun missingFields_kosongBilaSemuaWajibTerisi() {
        val a = TraumaAssessment(
            mechanism = TraumaMechanism.LAIN,
            gcs = 15, sbp = 120, hr = 80, rr = 16, spo2 = 98,
        )
        assertTrue(a.missingFields.isEmpty())
    }
}
