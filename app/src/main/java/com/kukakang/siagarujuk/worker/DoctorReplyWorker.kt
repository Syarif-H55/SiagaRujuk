package com.kukakang.siagarujuk.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.await
import androidx.work.workDataOf
import com.kukakang.siagarujuk.data.remote.RemoteConsultationService
import com.kukakang.siagarujuk.data.remote.ReplyResult
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import java.util.concurrent.TimeUnit

/** Status kasus yang sudah sampai ke dokter tetapi belum dibalas. */
val ConsultationCase.isAwaitingReply: Boolean
    get() = status == CaseStatus.TERKIRIM || status == CaseStatus.DIBACA

/** Mengambil balasan dokter simulasi untuk satu kasus. Tanpa ketergantungan Android. */
class DoctorReplyFetcher(
    private val repository: ConsultationRepository,
    private val remote: RemoteConsultationService,
    private val notifier: SyncNotifier,
    /** Selama dokter sungguhan (peran Dokter) aktif, balasan simulasi tidak boleh mendahului. */
    private val isPaused: suspend () -> Boolean = { false },
) {
    /** @return false bila perlu dicoba lagi. */
    suspend fun fetch(caseId: String): Boolean {
        // Dijadwalkan lagi saat peran kembali ke Petugas.
        if (isPaused()) return true
        val case = repository.getCase(caseId)?.takeIf { it.isAwaitingReply } ?: return true
        return when (val result = remote.requestReply(case, repository.getAssessmentFields(caseId))) {
            is ReplyResult.Failure -> false
            is ReplyResult.Received -> {
                // false = kasus dihapus atau sudah dibalas sementara itu; jangan beri tahu lagi.
                if (repository.saveDoctorReply(result.reply)) {
                    notifier.notifyAbout(case, repository) { caseReplied(it) }
                }
                true
            }
        }
    }
}

/**
 * Mengambil balasan di latar belakang. Waktu tunggunya memakai jadwal WorkManager, bukan `delay`
 * di dalam worker, agar balasan tetap datang walau proses aplikasi mati selama menunggu.
 */
class DoctorReplyWorker(
    context: Context,
    params: WorkerParameters,
    private val fetcher: DoctorReplyFetcher,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val caseId = inputData.getString(KEY_CASE_ID) ?: return Result.failure()
        return if (fetcher.fetch(caseId)) Result.success() else Result.retry()
    }

    companion object {
        const val TAG = "balasan-dokter"
        const val KEY_CASE_ID = "caseId"

        fun schedule(context: Context, caseId: String, delayMs: Long, policy: ExistingWorkPolicy) {
            val request = OneTimeWorkRequestBuilder<DoctorReplyWorker>()
                .setInputData(workDataOf(KEY_CASE_ID to caseId))
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.LINEAR, SyncWorker.BACKOFF_SECONDS, TimeUnit.SECONDS)
                .addTag(TAG)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(uniqueName(caseId), policy, request)
        }

        suspend fun cancel(context: Context, caseId: String) {
            WorkManager.getInstance(context).cancelUniqueWork(uniqueName(caseId)).await()
        }

        suspend fun cancelAll(context: Context) {
            WorkManager.getInstance(context).cancelAllWorkByTag(TAG).await()
        }

        private fun uniqueName(caseId: String) = "$TAG-$caseId"
    }
}

/** Menyuntikkan [DoctorReplyFetcher] ke [DoctorReplyWorker] (DI manual). */
class DoctorReplyWorkerFactory(private val fetcher: () -> DoctorReplyFetcher) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == DoctorReplyWorker::class.java.name) {
            DoctorReplyWorker(appContext, workerParameters, fetcher())
        } else {
            null
        }
}
