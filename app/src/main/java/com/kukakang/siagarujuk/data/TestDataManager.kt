package com.kukakang.siagarujuk.data

import com.kukakang.siagarujuk.domain.repository.AttachmentStorage
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository

/** "Muat data contoh" dan "Hapus semua data uji" di Pengaturan. */
class TestDataManager(
    private val repository: ConsultationRepository,
    private val storage: AttachmentStorage,
    private val requestSync: () -> Unit,
    private val cancelWork: suspend () -> Unit,
    /** Menjalankan blok saat tidak ada pengiriman yang sedang berjalan. */
    private val whileSyncIdle: suspend (suspend () -> Unit) -> Unit,
    private val clearNotifications: () -> Unit,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** @return jumlah kasus yang ditambahkan; yang sudah ada tidak disentuh. */
    suspend fun loadSamples(): Int {
        val missing = SampleData.cases(now()).filter { repository.getCase(it.case.id) == null }
        missing.forEach { repository.saveCaseWithFields(it.case, it.fields) }
        if (missing.isNotEmpty()) requestSync()
        return missing.size
    }

    suspend fun deleteAll() {
        cancelWork()
        whileSyncIdle {
            repository.deleteAllCases()
            storage.deleteAll()
        }
        clearNotifications()
    }
}
