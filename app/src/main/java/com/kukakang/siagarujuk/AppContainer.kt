package com.kukakang.siagarujuk

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.work.Configuration
import com.kukakang.siagarujuk.data.local.AppDatabase
import com.kukakang.siagarujuk.data.prefs.UserPrefsDataStore
import com.kukakang.siagarujuk.data.remote.NetworkMode
import com.kukakang.siagarujuk.data.remote.createService
import com.kukakang.siagarujuk.data.repository.RoomConsultationRepository
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import com.kukakang.siagarujuk.notification.NotificationHelper
import com.kukakang.siagarujuk.util.NetworkMonitor
import com.kukakang.siagarujuk.worker.CaseSyncer
import com.kukakang.siagarujuk.worker.SyncWorker
import com.kukakang.siagarujuk.worker.SyncWorkerFactory

/** DI manual: satu instance dependensi untuk seluruh aplikasi. */
class AppContainer(private val context: Context) {

    private val database: AppDatabase = Room
        .databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
        // Belum ada data nyata (prototipe simulasi): perubahan skema boleh menghapus tabel.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    val consultationRepository: ConsultationRepository =
        RoomConsultationRepository(database.consultationDao())

    val userPrefs: UserPrefsDataStore = UserPrefsDataStore(context)

    val networkMonitor: NetworkMonitor = NetworkMonitor(context)

    val caseSyncer: CaseSyncer = CaseSyncer(
        repository = consultationRepository,
        remote = DEFAULT_NETWORK_MODE.createService(),
        notifier = NotificationHelper(context),
    )

    /** Dipanggil setelah kasus baru tersimpan. */
    fun requestSync() = SyncWorker.sendNow(context)

    private companion object {
        /** Pilihan mode lewat layar Pengaturan menyusul di M6. */
        val DEFAULT_NETWORK_MODE = NetworkMode.NORMAL
    }
}

class SiagaRujukApplication : Application(), Configuration.Provider {

    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(SyncWorkerFactory { container.caseSyncer })
            .build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SyncWorker.ensureScheduled(this)
    }
}
