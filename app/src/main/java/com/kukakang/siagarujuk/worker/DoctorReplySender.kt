package com.kukakang.siagarujuk.worker

import com.kukakang.siagarujuk.data.remote.RemoteConsultationService
import com.kukakang.siagarujuk.data.remote.RemoteResult
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import java.util.UUID

enum class SendReplyOutcome {
    TERKIRIM,
    GAGAL,

    /** Balasan lain lebih dulu tersimpan; maksimal satu balasan per kasus. */
    SUDAH_DIBALAS,
}

/** Mengirim balasan yang ditulis dokter dan menggantikan balasan simulasi yang tertunda. */
class DoctorReplySender(
    private val repository: ConsultationRepository,
    private val remote: RemoteConsultationService,
    private val notifier: SyncNotifier,
    private val isOffline: suspend () -> Boolean,
    private val cancelSimulatedReply: suspend (caseId: String) -> Unit,
    /** ID Pegawai dokter yang sedang masuk. */
    private val currentDoctorId: suspend () -> String? = { null },
    private val onSent: suspend (ConsultationCase) -> Unit = {},
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend fun send(caseId: String, decision: DoctorDecision, advice: String): SendReplyOutcome {
        val case = repository.getCase(caseId) ?: return SendReplyOutcome.GAGAL
        if (!case.isAwaitingReply) return SendReplyOutcome.SUDAH_DIBALAS
        val reply = DoctorReply(UUID.randomUUID().toString(), caseId, decision, advice.trim(), now(), currentDoctorId())

        // Layanan simulasi tidak memakai jaringan, jadi kondisi offline diperiksa di sini.
        if (isOffline() || remote.sendReply(caseId, reply) != RemoteResult.Success) return SendReplyOutcome.GAGAL
        cancelSimulatedReply(caseId)
        if (!repository.saveDoctorReply(reply)) return SendReplyOutcome.SUDAH_DIBALAS
        // Satu tindakan dokter = satu notifikasi, juga untuk data contoh.
        notifier.caseReplied(case)
        onSent(case)
        return SendReplyOutcome.TERKIRIM
    }
}
