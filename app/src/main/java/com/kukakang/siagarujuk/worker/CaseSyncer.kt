package com.kukakang.siagarujuk.worker

import com.kukakang.siagarujuk.data.remote.RemoteConsultationService
import com.kukakang.siagarujuk.data.remote.RemoteResult
import com.kukakang.siagarujuk.domain.channel.ChannelResult
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Pemberitahuan hasil kirim dan balasan. Diimplementasikan `NotificationHelper`. */
interface SyncNotifier {
    fun caseSent(case: ConsultationCase)

    fun caseFailed(case: ConsultationCase)

    fun caseReplied(case: ConsultationCase) = Unit

    /** Untuk dokter: kasus baru masuk. */
    fun caseArrived(case: ConsultationCase) = Unit

    /** Ringkasan untuk semua kasus "Muat data contoh", pengganti notifikasi satu per satu. */
    fun samplesChanged(samples: List<ConsultationCase>) = Unit
}

/**
 * Mengirim antrean: data SEMUA kasus dulu (kecil), baru lampiran. Tanpa ketergantungan Android
 * agar bisa diuji langsung; [SyncWorker] hanya pembungkusnya.
 */
class CaseSyncer(
    private val repository: ConsultationRepository,
    private val remote: RemoteConsultationService,
    private val notifier: SyncNotifier,
    /** Kasus sudah sampai: mulai menunggu balasan dokter. */
    private val onCaseSent: suspend (caseId: String) -> Unit = {},
    /** Peran aktif menentukan sudut pandang notifikasi: "terkirim" atau "kasus baru masuk". */
    private val isDoctorActive: suspend () -> Boolean = { false },
) {
    /** Pekerjaan lama yang sedang dibatalkan harus selesai merapikan status sebelum yang baru mulai. */
    private val mutex = Mutex()

    /** @return true bila seluruh antrean terkirim; false bila ada yang perlu dicoba lagi. */
    suspend fun syncAll(): Boolean = mutex.withLock {
        val casesOk = sendEach(repository::getUnsentCases, { it.id }, ::sendCase)
        val attachmentsOk = sendEach(repository::getUnsentAttachments, { it.id }, ::sendAttachment)
        casesOk && attachmentsOk
    }

    /** Menjalankan [block] saat tidak ada pengiriman yang berjalan. */
    suspend fun whileIdle(block: suspend () -> Unit) = mutex.withLock { block() }

    /**
     * Mengirim rekaman terbaru berjenis [type] SEKARANG untuk rantai kontak; data kasus tetap
     * didahulukan. Bila gagal, rekaman tetap di antrean dan dikirim [syncAll] kemudian.
     */
    suspend fun sendAttachmentNow(caseId: String, type: AttachmentType): ChannelResult =
        withTimeoutOrNull(SEND_NOW_TIMEOUT_MS) {
            mutex.withLock {
                val case = repository.getCase(caseId)
                val attachment = repository.observeAttachments(caseId).first().lastOrNull { it.type == type }
                when {
                    case == null || attachment == null -> ChannelResult.Failure("Belum ada rekaman")
                    // Bisa saja sudah lebih dulu dikirim SyncWorker.
                    attachment.uploadState == SyncState.BERHASIL -> ChannelResult.Success
                    case.status == CaseStatus.ANTRE && !sendCase(case) ->
                        ChannelResult.Failure("Data kasus belum terkirim; rekaman menunggu di antrean")
                    sendAttachment(attachment) -> ChannelResult.Success
                    else -> ChannelResult.Failure("Gagal terkirim; rekaman menunggu di antrean")
                }
            }
        } ?: ChannelResult.Failure("Pengiriman terlalu lama; rekaman menunggu di antrean")

    /** Antrean dibaca ulang tiap langkah agar kasus baru yang lebih gawat langsung didahulukan. */
    private suspend fun <T> sendEach(
        pending: suspend () -> List<T>,
        idOf: (T) -> String,
        send: suspend (T) -> Boolean,
    ): Boolean {
        val attempted = mutableSetOf<String>()
        var allSent = true
        while (true) {
            val next = pending().firstOrNull { idOf(it) !in attempted } ?: return allSent
            attempted += idOf(next)
            if (!send(next)) allSent = false
        }
    }

    private suspend fun sendCase(case: ConsultationCase): Boolean {
        val sent = attempt(
            mark = { repository.updateStatus(case.id, CaseStatus.ANTRE, it) },
            previous = case.syncState,
        ) { remote.sendCase(case, repository.getAssessmentFields(case.id)) }

        if (sent) {
            repository.updateStatus(case.id, CaseStatus.TERKIRIM, SyncState.BERHASIL)
            onCaseSent(case.id)
            val doctorActive = isDoctorActive()
            notifier.notifyAbout(case, repository) { if (doctorActive) caseArrived(it) else caseSent(it) }
        } else {
            repository.updateStatus(case.id, CaseStatus.ANTRE, SyncState.GAGAL)
            // Cukup sekali per kasus, bukan pada setiap percobaan ulang.
            if (case.syncState != SyncState.GAGAL) notifier.notifyAbout(case, repository) { caseFailed(it) }
        }
        return sent
    }

    private suspend fun sendAttachment(attachment: Attachment): Boolean {
        val sent = attempt(
            mark = { repository.updateAttachmentState(attachment.id, it) },
            previous = attachment.uploadState,
        ) { remote.uploadAttachment(attachment) }
        repository.updateAttachmentState(attachment.id, if (sent) SyncState.BERHASIL else SyncState.GAGAL)
        return sent
    }

    /** Tandai MENGIRIM lalu kirim. Bila pekerjaan dibatalkan, status [previous] dikembalikan. */
    private suspend fun attempt(
        mark: suspend (SyncState) -> Unit,
        previous: SyncState,
        send: suspend () -> RemoteResult,
    ): Boolean = try {
        mark(SyncState.MENGIRIM)
        send() == RemoteResult.Success
    } catch (e: CancellationException) {
        withContext(NonCancellable) { mark(previous) }
        throw e
    } catch (e: Exception) {
        false
    }

    private companion object {
        const val SEND_NOW_TIMEOUT_MS = 15_000L
    }
}
