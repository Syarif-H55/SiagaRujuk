package com.kukakang.siagarujuk.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukakang.siagarujuk.data.local.AppDatabase
import com.kukakang.siagarujuk.data.repository.RoomConsultationRepository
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
}
