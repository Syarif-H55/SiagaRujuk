package com.kukakang.siagarujuk.data

import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttempt
import com.kukakang.siagarujuk.domain.model.ContactAttemptStatus
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemoryConsultationRepositoryTest {

    private fun case(id: String, createdAt: Long) = ConsultationCase(
        id = id,
        alias = "Pasien $id",
        category = EmergencyCategory.STROKE,
        complaint = "keluhan",
        triageLevel = TriageLevel.KUNING,
        createdAtEpochMs = createdAt,
    )

    @Test
    fun upsertDanGetKasus() = runTest {
        val repo = InMemoryConsultationRepository()
        repo.upsertCase(case("1", 100))
        assertEquals("Pasien 1", repo.getCase("1")?.alias)
        assertNull(repo.getCase("tidak-ada"))
    }

    @Test
    fun observeCases_terurutTerbaruDulu() = runTest {
        val repo = InMemoryConsultationRepository()
        repo.upsertCase(case("lama", 100))
        repo.upsertCase(case("baru", 200))
        val ids = repo.observeCases().first().map { it.id }
        assertEquals(listOf("baru", "lama"), ids)
    }

    @Test
    fun updateStatus_mengubahStatusDanSync() = runTest {
        val repo = InMemoryConsultationRepository()
        repo.upsertCase(case("1", 100))
        repo.updateStatus("1", CaseStatus.TERKIRIM, SyncState.BERHASIL)
        val c = repo.getCase("1")
        assertEquals(CaseStatus.TERKIRIM, c?.status)
        assertEquals(SyncState.BERHASIL, c?.syncState)
    }

    @Test
    fun assessmentFields_simpanDanAmbil() = runTest {
        val repo = InMemoryConsultationRepository()
        repo.upsertCase(case("1", 100))
        repo.saveAssessmentFields("1", mapOf("gcs" to "15", "sbp" to null))
        assertEquals(mapOf("gcs" to "15", "sbp" to null), repo.getAssessmentFields("1"))
    }

    @Test
    fun deleteCase_cascadeKeDataAnak() = runTest {
        val repo = InMemoryConsultationRepository()
        repo.upsertCase(case("1", 100))
        repo.saveAssessmentFields("1", mapOf("gcs" to "15"))
        repo.addAttachment(
            Attachment("a1", "1", AttachmentType.FOTO, "/p", 1, uploadState = SyncState.MENUNGGU),
        )
        repo.addContactAttempt("1", ContactAttempt(ChannelType.VIDEO_CALL, ContactAttemptStatus.GAGAL, 1))

        repo.deleteCase("1")

        assertNull(repo.getCase("1"))
        assertTrue(repo.getAssessmentFields("1").isEmpty())
        assertTrue(repo.observeAttachments("1").first().isEmpty())
        assertTrue(repo.getContactAttempts("1").isEmpty())
    }

    @Test
    fun attachment_observePerKasus() = runTest {
        val repo = InMemoryConsultationRepository()
        repo.upsertCase(case("1", 100))
        repo.addAttachment(
            Attachment("a1", "1", AttachmentType.VOICE_NOTE, "/p", 1, durationMs = 5000),
        )
        val list = repo.observeAttachments("1").first()
        assertEquals(1, list.size)
        assertEquals(AttachmentType.VOICE_NOTE, list.first().type)
    }

    // --- attachmentPath = nilai turunan dari tabel attachment (foto pertama) ---

    private fun attachment(id: String, type: AttachmentType, path: String, createdAt: Long) =
        Attachment(id, "1", type, path, createdAt)

    @Test
    fun attachmentPath_tanpaFoto_null() = runTest {
        val repo = InMemoryConsultationRepository()
        repo.upsertCase(case("1", 100))
        repo.addAttachment(attachment("k", AttachmentType.KLIP, "/klip", 1))
        assertNull(repo.getCase("1")?.attachmentPath)
    }

    @Test
    fun attachmentPath_fotoPertamaWalauBukanLampiranPertama() = runTest {
        val repo = InMemoryConsultationRepository()
        repo.upsertCase(case("1", 100))
        repo.addAttachment(attachment("k", AttachmentType.KLIP, "/klip", 1))
        repo.addAttachment(attachment("f2", AttachmentType.FOTO, "/foto-baru", 30))
        repo.addAttachment(attachment("f1", AttachmentType.FOTO, "/foto-lama", 20))
        assertEquals("/foto-lama", repo.getCase("1")?.attachmentPath)
        assertEquals("/foto-lama", repo.observeCases().first().single().attachmentPath)
    }

    @Test
    fun attachmentPath_yangDitulisLangsungDiabaikan() = runTest {
        val repo = InMemoryConsultationRepository()
        repo.upsertCase(case("1", 100).copy(attachmentPath = "/palsu"))
        assertNull(repo.getCase("1")?.attachmentPath)

        repo.addAttachment(attachment("f", AttachmentType.FOTO, "/foto", 5))
        repo.upsertCase(case("1", 100).copy(attachmentPath = "/palsu"))
        assertEquals("/foto", repo.getCase("1")?.attachmentPath)
    }

    @Test
    fun attachmentPath_observeIkutBerubahSaatFotoDitambah() = runTest {
        val repo = InMemoryConsultationRepository()
        repo.upsertCase(case("1", 100))
        assertNull(repo.observeCases().first().single().attachmentPath)
        repo.addAttachment(attachment("f", AttachmentType.FOTO, "/foto", 5))
        assertEquals("/foto", repo.observeCases().first().single().attachmentPath)
    }

    @Test
    fun seed_tersediaSaatObserve() = runTest {
        val repo = InMemoryConsultationRepository(seed = listOf(case("s1", 50)))
        assertEquals(listOf("s1"), repo.observeCases().first().map { it.id })
    }
}
