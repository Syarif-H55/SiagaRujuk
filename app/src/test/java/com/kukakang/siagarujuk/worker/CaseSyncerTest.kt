package com.kukakang.siagarujuk.worker

import com.kukakang.siagarujuk.data.remote.OfflineRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.RemoteConsultationService
import com.kukakang.siagarujuk.data.remote.RemoteResult
import com.kukakang.siagarujuk.data.remote.ReplyResult
import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.channel.ChannelResult
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CaseSyncerTest {

    private val repo = InMemoryConsultationRepository()
    private val log = mutableListOf<String>()
    private val notifier = object : SyncNotifier {
        override fun caseSent(case: ConsultationCase) { log += "notif-terkirim ${case.id}" }
        override fun caseFailed(case: ConsultationCase) { log += "notif-gagal ${case.id}" }
        override fun caseArrived(case: ConsultationCase) { log += "notif-masuk ${case.id}" }
        override fun samplesChanged(samples: List<ConsultationCase>) {
            log += "ringkasan ${samples.count { it.status == CaseStatus.TERKIRIM }}/${samples.size}"
        }
    }

    /** Mencatat urutan kirim; id di [failing] gagal. */
    private inner class RecordingRemote(val failing: MutableSet<String> = mutableSetOf()) : RemoteConsultationService {
        val sent = mutableListOf<String>()
        val fields = mutableMapOf<String, Map<String, String?>>()
        var onSend: suspend (String) -> Unit = {}

        override suspend fun sendCase(case: ConsultationCase, fields: Map<String, String?>): RemoteResult {
            this.fields[case.id] = fields
            return record(case.id)
        }

        override suspend fun uploadAttachment(attachment: Attachment) = record(attachment.id)

        override suspend fun sendReply(caseId: String, reply: DoctorReply) = RemoteResult.Success

        override suspend fun replyDelayMs() = 0L

        override suspend fun requestReply(case: ConsultationCase, fields: Map<String, String?>) =
            ReplyResult.Failure("tidak dipakai")

        private suspend fun record(id: String): RemoteResult {
            sent += id
            onSend(id)
            return if (id in failing) RemoteResult.Failure("uji") else RemoteResult.Success
        }
    }

    private suspend fun addCase(
        id: String,
        level: TriageLevel = TriageLevel.HIJAU,
        createdAt: Long = 1,
        sync: SyncState = SyncState.MENUNGGU,
    ) = repo.saveCaseWithFields(
        ConsultationCase(
            id = id,
            alias = "Pasien $id",
            category = EmergencyCategory.TRAUMA,
            complaint = "",
            triageLevel = level,
            status = CaseStatus.ANTRE,
            syncState = sync,
            createdAtEpochMs = createdAt,
        ),
        mapOf("gcs" to "15"),
    )

    private suspend fun addPhoto(id: String, caseId: String) =
        repo.addAttachment(Attachment(id, caseId, AttachmentType.FOTO, "/$id", 1))

    private suspend fun stateOf(id: String) = repo.getCase(id)?.let { it.status to it.syncState }

    private suspend fun photoState(caseId: String) = repo.observeAttachments(caseId).first().single().uploadState

    @Test
    fun urutan_semuaDataKasusDulu_merahDulu_laluLampiran() = runTest {
        addCase("hijau", TriageLevel.HIJAU, createdAt = 1)
        addCase("merah-baru", TriageLevel.MERAH, createdAt = 9)
        addCase("merah-lama", TriageLevel.MERAH, createdAt = 5)
        addPhoto("foto", "merah-baru")
        val remote = RecordingRemote()

        assertTrue(CaseSyncer(repo, remote, notifier).syncAll())

        assertEquals(listOf("merah-lama", "merah-baru", "hijau", "foto"), remote.sent)
        assertEquals(mapOf("gcs" to "15"), remote.fields["hijau"])
        assertEquals(CaseStatus.TERKIRIM to SyncState.BERHASIL, stateOf("hijau"))
        assertEquals(SyncState.BERHASIL, photoState("merah-baru"))
    }

    @Test
    fun offline_kasusTetapAntre_lampiranTidakDicoba() = runTest {
        addCase("1")
        addPhoto("foto", "1")
        assertFalse(CaseSyncer(repo, OfflineRemoteConsultationService(), notifier).syncAll())
        assertEquals(CaseStatus.ANTRE to SyncState.GAGAL, stateOf("1"))
        assertEquals(SyncState.MENUNGGU, photoState("1"))
    }

    @Test
    fun gagalBerulangLaluBerhasil_notifikasiGagalHanyaSekali() = runTest {
        addCase("1")
        val remote = RecordingRemote(failing = mutableSetOf("1"))
        val syncer = CaseSyncer(repo, remote, notifier)
        assertFalse(syncer.syncAll())
        assertFalse(syncer.syncAll())
        remote.failing.clear()
        assertTrue(syncer.syncAll())
        assertEquals(listOf("notif-gagal 1", "notif-terkirim 1"), log)
        assertEquals(CaseStatus.TERKIRIM to SyncState.BERHASIL, stateOf("1"))
    }

    @Test
    fun satuKasusGagal_kasusLainTetapTerkirim() = runTest {
        addCase("a", createdAt = 1)
        addCase("b", createdAt = 2)
        assertFalse(CaseSyncer(repo, RecordingRemote(mutableSetOf("a")), notifier).syncAll())
        assertEquals(CaseStatus.ANTRE to SyncState.GAGAL, stateOf("a"))
        assertEquals(CaseStatus.TERKIRIM to SyncState.BERHASIL, stateOf("b"))
    }

    @Test
    fun lampiranGagal_kasusTetapTerkirim_hanyaLampiranDiulang() = runTest {
        addCase("1")
        addPhoto("foto", "1")
        val remote = RecordingRemote(mutableSetOf("foto"))
        val syncer = CaseSyncer(repo, remote, notifier)
        assertFalse(syncer.syncAll())
        assertEquals(CaseStatus.TERKIRIM to SyncState.BERHASIL, stateOf("1"))
        assertEquals(SyncState.GAGAL, photoState("1"))

        remote.failing.clear()
        assertTrue(syncer.syncAll())
        assertEquals(listOf("1", "foto", "foto"), remote.sent)
    }

    @Test
    fun mengirimYangTertinggal_dikirimUlang() = runTest {
        addCase("1", sync = SyncState.MENGIRIM)
        assertTrue(CaseSyncer(repo, RecordingRemote(), notifier).syncAll())
        assertEquals(CaseStatus.TERKIRIM to SyncState.BERHASIL, stateOf("1"))
    }

    @Test
    fun kasusMerahMasukSaatMengirim_didahulukan() = runTest {
        addCase("h1", createdAt = 1)
        addCase("h2", createdAt = 2)
        val remote = RecordingRemote()
        remote.onSend = { if (it == "h1") addCase("merah", TriageLevel.MERAH, createdAt = 3) }
        assertTrue(CaseSyncer(repo, remote, notifier).syncAll())
        assertEquals(listOf("h1", "merah", "h2"), remote.sent)
    }

    @Test
    fun dibatalkanSaatMengirim_statusDikembalikan() = runTest {
        addCase("1")
        val remote = RecordingRemote()
        remote.onSend = { CompletableDeferred<Unit>().await() }
        val job = launch { CaseSyncer(repo, remote, notifier).syncAll() }
        runCurrent()
        assertEquals(CaseStatus.ANTRE to SyncState.MENGIRIM, stateOf("1"))
        job.cancelAndJoin()
        assertEquals(CaseStatus.ANTRE to SyncState.MENUNGGU, stateOf("1"))
        assertTrue(log.isEmpty())
    }

    @Test
    fun layananMelemparPengecualian_dianggapGagal() = runTest {
        addCase("1")
        val remote = RecordingRemote()
        remote.onSend = { error("rusak") }
        assertFalse(CaseSyncer(repo, remote, notifier).syncAll())
        assertEquals(CaseStatus.ANTRE to SyncState.GAGAL, stateOf("1"))
    }

    @Test
    fun kirimSekarang_dataKasusDulu_laluRekaman_tidakTerkirimGanda() = runTest {
        addCase("1")
        addPhoto("foto", "1")
        val remote = RecordingRemote()
        val syncer = CaseSyncer(repo, remote, notifier)
        assertEquals(ChannelResult.Success, syncer.sendAttachmentNow("1", AttachmentType.FOTO))
        assertEquals(ChannelResult.Success, syncer.sendAttachmentNow("1", AttachmentType.FOTO))
        assertTrue(syncer.syncAll())
        assertEquals(listOf("1", "foto"), remote.sent)
    }

    @Test
    fun kirimSekarang_offline_gagalDanRekamanTetapAntre() = runTest {
        addCase("1")
        addPhoto("foto", "1")
        val offline = CaseSyncer(repo, OfflineRemoteConsultationService(), notifier)
        assertTrue(offline.sendAttachmentNow("1", AttachmentType.FOTO) is ChannelResult.Failure)
        assertEquals(SyncState.MENUNGGU, photoState("1"))
        assertTrue(CaseSyncer(repo, RecordingRemote(), notifier).syncAll())
        assertEquals(SyncState.BERHASIL, photoState("1"))
    }

    @Test
    fun kirimSekarang_terlaluLama_gagalDanStatusDikembalikan() = runTest {
        addCase("1")
        addPhoto("foto", "1")
        val remote = RecordingRemote()
        remote.onSend = { if (it == "foto") CompletableDeferred<Unit>().await() }
        val result = CaseSyncer(repo, remote, notifier).sendAttachmentNow("1", AttachmentType.FOTO)
        assertTrue(result is ChannelResult.Failure)
        assertEquals(CaseStatus.TERKIRIM to SyncState.BERHASIL, stateOf("1"))
        assertEquals(SyncState.MENUNGGU, photoState("1"))
    }

    @Test
    fun terkirim_memintaBalasan_gagalTidak() = runTest {
        addCase("a")
        addCase("b")
        val requested = mutableListOf<String>()
        CaseSyncer(repo, RecordingRemote(mutableSetOf("a")), notifier, onCaseSent = { requested += it }).syncAll()
        assertEquals(listOf("b"), requested)
    }

    @Test
    fun dataContoh_hanyaRingkasan_kasusBiasaTetapSatuPerSatu() = runTest {
        addCase("contoh-1", createdAt = 1)
        addCase("contoh-2", createdAt = 2)
        addCase("biasa", createdAt = 3)
        CaseSyncer(repo, RecordingRemote(), notifier).syncAll()
        assertEquals(listOf("ringkasan 1/2", "ringkasan 2/2", "notif-terkirim biasa"), log)
    }

    @Test
    fun antreanKosong_berhasil() = runTest {
        assertTrue(CaseSyncer(repo, OfflineRemoteConsultationService(), notifier).syncAll())
    }

    @Test
    fun peranDokter_mendapatKasusMasuk_bukanStatusKirim() = runTest {
        addCase("1")
        CaseSyncer(repo, RecordingRemote(), notifier, isDoctorActive = { true }).syncAll()
        assertEquals(listOf("notif-masuk 1"), log)
    }
}
