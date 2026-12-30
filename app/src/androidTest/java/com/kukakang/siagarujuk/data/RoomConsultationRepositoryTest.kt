package com.kukakang.siagarujuk.data

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukakang.siagarujuk.data.local.AppDatabase
import com.kukakang.siagarujuk.data.repository.RoomConsultationRepository
import com.kukakang.siagarujuk.domain.assessment.MaternalNeonatalAssessment
import com.kukakang.siagarujuk.domain.assessment.assessmentFromFields
import com.kukakang.siagarujuk.domain.assessment.toFieldMap
import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttempt
import com.kukakang.siagarujuk.domain.model.ContactAttemptStatus
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Uji instrumented ringan untuk [RoomConsultationRepository] memakai DB in-memory.
 * Perlu emulator/perangkat: `./gradlew connectedAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class RoomConsultationRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: RoomConsultationRepository

    private fun case(id: String, createdAt: Long = 1) = ConsultationCase(
        id = id,
        alias = "Pasien $id",
        category = EmergencyCategory.TRAUMA,
        complaint = "keluhan",
        triageLevel = TriageLevel.MERAH,
        createdAtEpochMs = createdAt,
    )

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = RoomConsultationRepository(db.consultationDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roundTripKasus() = runBlocking {
        repo.upsertCase(case("1"))
        assertEquals("Pasien 1", repo.getCase("1")?.alias)
        repo.updateStatus("1", CaseStatus.TERKIRIM, SyncState.BERHASIL)
        assertEquals(CaseStatus.TERKIRIM, repo.getCase("1")?.status)
    }

    @Test
    fun balasanPertama_menandaiDibalas_berikutnyaDitolak_hapusSemuaCascade() = runBlocking {
        fun reply(id: String, caseId: String) = DoctorReply(id, caseId, DoctorDecision.RUJUK, id, 1)
        repo.upsertCase(case("1"))
        repo.updateStatus("1", CaseStatus.TERKIRIM, SyncState.BERHASIL)
        assertTrue(repo.saveDoctorReply(reply("r1", "1")))
        assertEquals(CaseStatus.DIBALAS, repo.getCase("1")?.status)
        assertEquals(SyncState.BERHASIL, repo.getCase("1")?.syncState)
        assertEquals(false, repo.saveDoctorReply(reply("r2", "1")))
        assertEquals(false, repo.saveDoctorReply(reply("r3", "tidak-ada")))
        assertEquals(listOf("r1"), repo.observeDoctorReplies("1").first().map { it.id })

        repo.deleteAllCases()
        assertTrue(repo.observeCases().first().isEmpty())
        assertTrue(repo.getDoctorReplies("1").isEmpty())
    }

    @Test
    fun markRead_hanyaMengubahKasusTerkirim() = runBlocking {
        CaseStatus.entries.forEach { repo.upsertCase(case(it.name).copy(status = it)) }
        CaseStatus.entries.forEach { repo.markRead(it.name) }
        CaseStatus.entries.forEach {
            val expected = if (it == CaseStatus.TERKIRIM) CaseStatus.DIBACA else it
            assertEquals(expected, repo.getCase(it.name)?.status)
        }
    }

    @Test
    fun attachmentPath_diturunkanDariFotoPertama() = runBlocking {
        // Nilai yang ditulis langsung diabaikan (tidak ada kolomnya).
        repo.upsertCase(case("1").copy(attachmentPath = "/palsu"))
        assertNull(repo.getCase("1")?.attachmentPath)

        repo.addAttachment(Attachment("k", "1", AttachmentType.KLIP, "/klip", 1))
        repo.addAttachment(Attachment("f2", "1", AttachmentType.FOTO, "/foto-baru", 30))
        repo.addAttachment(Attachment("f1", "1", AttachmentType.FOTO, "/foto-lama", 20))

        assertEquals("/foto-lama", repo.getCase("1")?.attachmentPath)
        assertEquals("/foto-lama", repo.observeCases().first().single().attachmentPath)
    }

    @Test
    fun assessmentFields_roundTripLewatCodec() = runBlocking {
        val original = MaternalNeonatalAssessment(sbp = 165, tempC = 37.5, babyBreathing = null)
        repo.upsertCase(case("1"))
        repo.saveAssessmentFields("1", original.toFieldMap())
        val back = assessmentFromFields(EmergencyCategory.IBU_BAYI, repo.getAssessmentFields("1"))
        assertEquals(original.toFieldMap(), back.toFieldMap())
    }

    /** Trigger SQLite menggagalkan penulisan isian "gcs" SETELAH kasus dan isian "sbp" ditulis. */
    private fun failOnGcs() = db.openHelper.writableDatabase.execSQL(
        "CREATE TRIGGER gagal_gcs BEFORE INSERT ON assessment_field WHEN NEW.`key` = 'gcs' " +
            "BEGIN SELECT RAISE(ABORT, 'gagal simulasi'); END",
    )

    private fun trySave(block: suspend () -> Unit) {
        val error = runCatching { runBlocking { block() } }.exceptionOrNull()
        assertTrue("harus gagal karena trigger: $error", error is SQLiteConstraintException)
    }

    @Test
    fun saveCaseWithFields_gagalDiTengah_tidakAdaYangTersimpan() = runBlocking {
        val fields = linkedMapOf<String, String?>("sbp" to "85", "gcs" to "12")
        failOnGcs()
        trySave { repo.saveCaseWithFields(case("1"), fields) }
        assertTrue(repo.observeCases().first().isEmpty())
        assertTrue(repo.getAssessmentFields("1").isEmpty())

        db.openHelper.writableDatabase.execSQL("DROP TRIGGER gagal_gcs")
        repo.saveCaseWithFields(case("1"), fields)
        assertEquals(1, repo.observeCases().first().size)
        assertEquals(fields, repo.getAssessmentFields("1"))
    }

    @Test
    fun saveAssessmentFields_gagalDiTengah_isianLamaTetapAda() = runBlocking {
        repo.saveCaseWithFields(case("1"), mapOf("sbp" to "120"))
        failOnGcs()
        trySave { repo.saveAssessmentFields("1", linkedMapOf("sbp" to "85", "gcs" to "12")) }
        assertEquals(mapOf("sbp" to "120"), repo.getAssessmentFields("1"))
    }

    @Test
    fun deleteCase_cascadeKeDataAnak() = runBlocking {
        repo.upsertCase(case("1"))
        repo.saveAssessmentFields("1", mapOf("gcs" to "12"))
        repo.addAttachment(Attachment("a1", "1", AttachmentType.FOTO, "/p", 1, uploadState = SyncState.MENUNGGU))
        repo.addContactAttempt("1", ContactAttempt(ChannelType.VIDEO_CALL, ContactAttemptStatus.GAGAL, 1))

        repo.deleteCase("1")

        assertNull(repo.getCase("1"))
        assertTrue(repo.getAssessmentFields("1").isEmpty())
        assertTrue(repo.observeAttachments("1").first().isEmpty())
        assertTrue(repo.getContactAttempts("1").isEmpty())
    }

    @Test
    fun arsip_hanyaKasusDibalas_danIsiTetap() = runBlocking {
        repo.upsertCase(case("1").copy(status = CaseStatus.TERKIRIM))
        assertEquals(false, repo.setArchived("1", true))
        repo.updateStatus("1", CaseStatus.DIBALAS, SyncState.BERHASIL)
        val before = repo.getCase("1")
        assertTrue(repo.setArchived("1", true))
        assertEquals(before?.copy(archived = true), repo.getCase("1"))
        assertTrue(repo.setArchived("1", false))
        assertEquals(before, repo.getCase("1"))
    }
}
