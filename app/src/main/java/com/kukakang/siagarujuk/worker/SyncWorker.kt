package com.kukakang.siagarujuk.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Mengirim antrean kasus di latar belakang; hanya jalan saat ada jaringan, diulang bila gagal. */
class SyncWorker(
    context: Context,
    params: WorkerParameters,
    private val syncer: CaseSyncer,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result =
        if (syncer.syncAll()) Result.success() else Result.retry()

    companion object {
        const val UNIQUE_NAME = "kirim-antrean"
        const val BACKOFF_SECONDS = 30L

        fun request(): OneTimeWorkRequest = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.LINEAR, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()

        /** Ada kasus baru: ganti jadwal lama agar tidak ikut menunggu jeda ulang kasus sebelumnya. */
        fun sendNow(context: Context) = enqueue(context, ExistingWorkPolicy.REPLACE)

        /** Pastikan antrean terjadwal (mis. saat aplikasi dibuka) tanpa mengganggu yang berjalan. */
        fun ensureScheduled(context: Context) = enqueue(context, ExistingWorkPolicy.KEEP)

        private fun enqueue(context: Context, policy: ExistingWorkPolicy) {
            WorkManager.getInstance(context).enqueueUniqueWork(UNIQUE_NAME, policy, request())
        }
    }
}

/** Menyuntikkan [CaseSyncer] ke [SyncWorker] (DI manual). */
class SyncWorkerFactory(private val syncer: () -> CaseSyncer) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == SyncWorker::class.java.name) {
            SyncWorker(appContext, workerParameters, syncer())
        } else {
            null
        }
}
