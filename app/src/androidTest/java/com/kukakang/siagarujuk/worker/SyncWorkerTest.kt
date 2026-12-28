package com.kukakang.siagarujuk.worker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker.Result
import androidx.work.NetworkType
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.kukakang.siagarujuk.data.local.AppDatabase
import com.kukakang.siagarujuk.data.remote.FakeNetworkConfig
import com.kukakang.siagarujuk.data.remote.FakeRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.OfflineRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.RemoteConsultationService
import com.kukakang.siagarujuk.data.repository.RoomConsultationRepository
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** [SyncWorker] sungguhan + Room in-memory, dengan layanan Offline dan Fake. */
@RunWith(AndroidJUnit4::class)
class SyncWorkerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: AppDatabase
    private lateinit var repo: RoomConsultationRepository
    private val silent = object : SyncNotifier {
        override fun caseSent(case: ConsultationCase) = Unit
        override fun caseFailed(case: ConsultationCase) = Unit
    }

    @Before
    fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repo = RoomConsultationRepository(db.consultationDao())
        add("hijau", TriageLevel.HIJAU, 1)
        add("merah", TriageLevel.MERAH, 2)
        repo.addAttachment(Attachment("foto", "merah", AttachmentType.FOTO, "/foto", 1))
    }

    @After
    fun tearDown() = db.close()

    private suspend fun add(id: String, level: TriageLevel, createdAt: Long) = repo.saveCaseWithFields(
        ConsultationCase(
            id = id,
            alias = id,
            category = EmergencyCategory.TRAUMA,
            complaint = "",
            triageLevel = level,
            status = CaseStatus.ANTRE,
            createdAtEpochMs = createdAt,
        ),
        mapOf("gcs" to "15"),
    )

    private suspend fun run(remote: RemoteConsultationService): Result {
        val syncer = CaseSyncer(repo, remote, silent)
        return TestListenableWorkerBuilder<SyncWorker>(context)
            .setWorkerFactory(SyncWorkerFactory { syncer })
            .build()
            .doWork()
    }

    @Test
    fun offlineLaluFake_tetapAntreLaluTersinkron() = runBlocking {
        assertEquals(listOf("merah", "hijau"), repo.getUnsentCases().map { it.id })
        assertEquals(emptyList<Attachment>(), repo.getUnsentAttachments())

        assertEquals(Result.retry(), run(OfflineRemoteConsultationService()))
        repo.observeCases().first().forEach {
            assertEquals(CaseStatus.ANTRE to SyncState.GAGAL, it.status to it.syncState)
        }

        val fake = FakeRemoteConsultationService(FakeNetworkConfig(minDelayMs = 0, maxDelayMs = 0))
        assertEquals(Result.success(), run(fake))
        repo.observeCases().first().forEach {
            assertEquals(CaseStatus.TERKIRIM to SyncState.BERHASIL, it.status to it.syncState)
        }
        assertEquals(SyncState.BERHASIL, repo.observeAttachments("merah").first().single().uploadState)
    }

    @Test
    fun balasanDokter_tersimpanDanStatusDibalas() = runBlocking {
        repo.updateStatus("merah", CaseStatus.TERKIRIM, SyncState.BERHASIL)
        val fake = FakeRemoteConsultationService()
        val worker = TestListenableWorkerBuilder<DoctorReplyWorker>(context)
            .setInputData(workDataOf(DoctorReplyWorker.KEY_CASE_ID to "merah"))
            .setWorkerFactory(DoctorReplyWorkerFactory { DoctorReplyFetcher(repo, fake, silent) })
            .build()
        assertEquals(Result.success(), worker.doWork())
        assertEquals(CaseStatus.DIBALAS, repo.getCase("merah")?.status)
        assertEquals(1, repo.getDoctorReplies("merah").size)
    }

    @Test
    fun permintaan_wajibAdaJaringan() {
        assertEquals(NetworkType.CONNECTED, SyncWorker.request().workSpec.constraints.requiredNetworkType)
    }
}
