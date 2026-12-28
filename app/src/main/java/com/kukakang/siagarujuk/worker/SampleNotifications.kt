package com.kukakang.siagarujuk.worker

import com.kukakang.siagarujuk.data.SampleData
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Baca lalu tampilkan harus berurutan agar ringkasan terakhir selalu yang terbaru. */
private val summaryMutex = Mutex()

/** Kasus biasa: satu notifikasi per kasus. Data contoh: digabung jadi satu ringkasan. */
internal suspend fun SyncNotifier.notifyAbout(
    case: ConsultationCase,
    repository: ConsultationRepository,
    notifySingle: SyncNotifier.(ConsultationCase) -> Unit,
) {
    if (!SampleData.isSample(case.id)) return notifySingle(case)
    summaryMutex.withLock {
        samplesChanged(repository.observeCases().first().filter { SampleData.isSample(it.id) })
    }
}
