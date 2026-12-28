package com.kukakang.siagarujuk.domain

import com.kukakang.siagarujuk.domain.assessment.BleedingLevel
import com.kukakang.siagarujuk.domain.assessment.ChestPainAssessment
import com.kukakang.siagarujuk.domain.assessment.Consciousness
import com.kukakang.siagarujuk.domain.assessment.EmergencyAssessment
import com.kukakang.siagarujuk.domain.assessment.MaternalNeonatalAssessment
import com.kukakang.siagarujuk.domain.assessment.StrokeAssessment
import com.kukakang.siagarujuk.domain.assessment.TraumaAssessment
import com.kukakang.siagarujuk.domain.assessment.TraumaMechanism
import com.kukakang.siagarujuk.domain.assessment.assessmentFromFields
import com.kukakang.siagarujuk.domain.assessment.toFieldMap
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Round-trip EmergencyAssessment -> Map<String, String?> -> EmergencyAssessment untuk keempat
 * kategori, mencakup empat jenis nilai: angka, boolean, enum, dan null.
 */
class AssessmentFieldCodecTest {

    private inline fun <reified T : EmergencyAssessment> roundTrip(original: T): T {
        val map = original.toFieldMap()
        val restored = assessmentFromFields(original.category, map)
        assertTrue("kelas harus sama", restored is T)
        // Peta hasil pulang-pergi identik = semua field terjaga.
        assertEquals(map, restored.toFieldMap())
        assertEquals(original.calculateTriage(), restored.calculateTriage())
        return restored as T
    }

    // --- Stroke ---

    @Test
    fun stroke_angkaBooleanTerjaga() {
        val back = roundTrip(
            StrokeAssessment(
                hoursSinceLastKnownWell = 1.75,
                facialDroop = true,
                armDrift = false,
                speechAbnormal = true,
                gcs = 14,
                sbp = 180,
                dbp = 100,
                glucoseMgDl = 140,
            ),
        )
        assertEquals(1.75, back.hoursSinceLastKnownWell ?: Double.NaN, 0.0)
        assertTrue(back.facialDroop)
        assertFalse(back.armDrift)
        assertTrue(back.speechAbnormal)
        assertEquals(14, back.gcs)
        assertEquals(180, back.sbp)
        assertEquals(140, back.glucoseMgDl)
        assertEquals(TriageLevel.MERAH, back.calculateTriage())
    }

    @Test
    fun stroke_nullTerjagaDanKunciTetapAda() {
        val map = StrokeAssessment().toFieldMap()
        assertTrue(map.containsKey("hoursSinceLastKnownWell"))
        assertNull(map["hoursSinceLastKnownWell"])
        val back = roundTrip(StrokeAssessment())
        assertNull(back.hoursSinceLastKnownWell)
        assertNull(back.gcs)
        assertNull(back.sbp)
        assertNull(back.glucoseMgDl)
    }

    // --- Nyeri dada ---

    @Test
    fun nyeriDada_angkaBooleanTerjaga() {
        val back = roundTrip(
            ChestPainAssessment(
                onsetMinutes = 45,
                ongoingPain = true,
                radiation = true,
                dyspnea = false,
                diaphoresis = true,
                syncope = false,
                sbp = 100,
                hr = 95,
                spo2 = 92,
                knownCardiacHistory = false,
                knownDiabetes = true,
                knownHypertension = true,
                ecgStElevationSuspected = true,
            ),
        )
        assertEquals(45, back.onsetMinutes)
        assertTrue(back.ongoingPain)
        assertTrue(back.radiation)
        assertFalse(back.dyspnea)
        assertTrue(back.knownDiabetes)
        assertTrue(back.ecgStElevationSuspected)
        assertEquals(92, back.spo2)
    }

    @Test
    fun nyeriDada_nullTerjaga() {
        val back = roundTrip(ChestPainAssessment())
        assertNull(back.onsetMinutes)
        assertNull(back.sbp)
        assertNull(back.hr)
        assertNull(back.spo2)
        assertFalse(back.ongoingPain)
    }

    // --- Trauma (enum) ---

    @Test
    fun trauma_enumAngkaBooleanTerjaga() {
        val back = roundTrip(
            TraumaAssessment(
                mechanism = TraumaMechanism.KLL_MOTOR,
                highEnergyMechanism = true,
                gcs = 12,
                sbp = 85,
                hr = 125,
                rr = 24,
                spo2 = 94,
                activeBleeding = false,
                suspectedHeadInjury = true,
                suspectedNeckSpine = false,
                suspectedFracture = true,
                lossOfConsciousness = true,
            ),
        )
        assertEquals(TraumaMechanism.KLL_MOTOR, back.mechanism)
        assertTrue(back.highEnergyMechanism)
        assertEquals(12, back.gcs)
        assertEquals(85, back.sbp)
        assertEquals(24, back.rr)
        assertTrue(back.suspectedFracture)
    }

    @Test
    fun trauma_enumNullTerjaga() {
        val map = TraumaAssessment().toFieldMap()
        assertTrue(map.containsKey("mechanism"))
        assertNull(map["mechanism"])
        val back = roundTrip(TraumaAssessment())
        assertNull(back.mechanism)
        assertNull(back.gcs)
    }

    // --- Ibu-bayi (desimal, enum non-null, Boolean? nullable) ---

    @Test
    fun ibuBayi_desimalEnumBooleanTerjaga() {
        val back = roundTrip(
            MaternalNeonatalAssessment(
                gestationalAgeWeeks = 36,
                sbp = 170,
                dbp = 115,
                hr = 104,
                rr = 22,
                spo2 = 97,
                tempC = 37.8,
                vaginalBleeding = BleedingLevel.SEDIKIT,
                seizure = false,
                severeHeadache = true,
                visualDisturbance = true,
                laborSigns = false,
                consciousness = Consciousness.SUARA,
                babyBreathing = true,
                babyCrying = false,
            ),
        )
        assertEquals(37.8, back.tempC ?: Double.NaN, 0.0)
        assertEquals(BleedingLevel.SEDIKIT, back.vaginalBleeding)
        assertEquals(Consciousness.SUARA, back.consciousness)
        // Boolean? harus membedakan true / false / null.
        assertEquals(true, back.babyBreathing)
        assertEquals(false, back.babyCrying)
    }

    @Test
    fun ibuBayi_booleanNullableTetapNullBukanFalse() {
        val map = MaternalNeonatalAssessment().toFieldMap()
        assertNull(map["babyBreathing"])
        val back = roundTrip(MaternalNeonatalAssessment())
        assertNull(back.babyBreathing)
        assertNull(back.babyCrying)
        assertNull(back.tempC)
        assertEquals(BleedingLevel.TIDAK, back.vaginalBleeding)
        assertEquals(Consciousness.SADAR, back.consciousness)
        // null tidak boleh berubah menjadi false (false = "bayi tidak bernapas" ⇒ MERAH).
        assertEquals(TriageLevel.HIJAU, back.calculateTriage())
    }

    // --- Pembacaan toleran ---

    @Test
    fun nilaiRusak_tidakCrashDanJadiDefault() {
        val back = assessmentFromFields(
            EmergencyCategory.IBU_BAYI,
            mapOf(
                "sbp" to "abc",
                "tempC" to "36,5",
                "consciousness" to "BUKAN_ENUM",
                "seizure" to "ya",
                "babyBreathing" to "",
            ),
        ) as MaternalNeonatalAssessment
        assertNull(back.sbp)
        assertEquals(36.5, back.tempC ?: Double.NaN, 0.0)
        assertEquals(Consciousness.SADAR, back.consciousness)
        assertFalse(back.seizure)
        assertNull(back.babyBreathing)
    }

    @Test
    fun mapKosong_menghasilkanAssessmentDefaultTiapKategori() {
        EmergencyCategory.entries.forEach { category ->
            val a = assessmentFromFields(category, emptyMap())
            assertEquals(category, a.category)
            assertEquals(TriageLevel.HIJAU, a.calculateTriage())
        }
    }
}
