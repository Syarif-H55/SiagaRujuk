package com.kukakang.siagarujuk.data

import com.kukakang.siagarujuk.data.remote.templateReply
import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.assessment.assessmentFromFields
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel.HIJAU
import com.kukakang.siagarujuk.domain.model.TriageLevel.KUNING
import com.kukakang.siagarujuk.domain.model.TriageLevel.MERAH
import com.kukakang.siagarujuk.domain.repository.AttachmentStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleDataTest {

    private val samples = SampleData.cases(nowMs = 1_000_000_000)

    @Test
    fun sepuluhKasus_levelSesuaiDokumen() {
        assertEquals(
            listOf(
                "Pasien A-01" to MERAH, "Pasien A-02" to KUNING, "Pasien B-01" to MERAH, "Pasien B-02" to HIJAU,
                "Pasien B-03" to KUNING, "Pasien C-01" to MERAH, "Pasien C-02" to KUNING, "Pasien C-03" to HIJAU,
                "Pasien D-01" to MERAH, "Pasien D-02" to KUNING,
            ),
            samples.map { it.case.alias to it.case.triageLevel },
        )
        samples.forEach {
            val restored = assessmentFromFields(it.case.category, it.fields)
            assertEquals(it.case.alias, it.case.triageLevel, restored.calculateTriage())
            assertTrue(it.case.alias, restored.validate().errors.isEmpty())
        }
    }

    @Test
    fun balasan_perLevel_danHanyaB03PerluDataTambahan() {
        val replies = samples.associate { it.case to templateReply(it.case, it.fields, 0) }
        assertTrue(replies.values.all { it.advice.endsWith("(Simulasi)") })
        assertEquals(
            listOf("Pasien B-03"),
            replies.filterValues { it.decision == DoctorDecision.PERLU_DATA_TAMBAHAN }.keys.map { it.alias },
        )
        assertTrue(replies.filterKeys { it.triageLevel == MERAH }.values.all { it.decision == DoctorDecision.RUJUK })
        assertTrue(replies.filterKeys { it.triageLevel == HIJAU }.values.all { it.decision == DoctorDecision.OBSERVASI })
    }

    @Test
    fun merahDenganDataKosong_tetapSegeraRujuk() {
        val case = samples.first().case.copy(category = EmergencyCategory.TRAUMA, triageLevel = MERAH)
        assertEquals(DoctorDecision.RUJUK, templateReply(case, emptyMap(), 0).decision)
    }

    @Test
    fun muatDuaKaliTidakGanda_hapusMembersihkanSemua() = runTest {
        val manual = ConsultationCase("m", "Manual", EmergencyCategory.TRAUMA, "", HIJAU, createdAtEpochMs = 0)
        val repo = InMemoryConsultationRepository(listOf(manual))
        val log = mutableListOf<String>()
        val storage = object : AttachmentStorage {
            override fun newTempPath(type: AttachmentType) = ""
            override suspend fun store(tempPath: String, caseId: String, type: AttachmentType, compress: Boolean) = ""
            override fun discard(path: String) = Unit
            override suspend fun deleteAll() { log += "berkas" }
        }
        val manager = TestDataManager(
            repo, storage,
            requestSync = { log += "kirim" },
            cancelWork = { log += "batal" },
            whileSyncIdle = { it() },
            clearNotifications = { log += "notifikasi" },
        )
        assertEquals(10, manager.loadSamples())
        assertEquals(0, manager.loadSamples())
        assertNotNull(repo.getCase("m"))
        assertEquals(11, repo.observeCases().first().size)

        manager.deleteAll()
        assertNull(repo.getCase("m"))
        assertTrue(repo.observeCases().first().isEmpty())
        assertEquals(listOf("kirim", "batal", "berkas", "notifikasi"), log)
    }
}
