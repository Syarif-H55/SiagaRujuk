package com.kukakang.siagarujuk

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.work.Configuration
import com.kukakang.siagarujuk.data.local.AppAttachmentStorage
import com.kukakang.siagarujuk.data.local.AppDatabase
import com.kukakang.siagarujuk.data.prefs.UserPrefsDataStore
import com.kukakang.siagarujuk.data.remote.NetworkMode
import com.kukakang.siagarujuk.data.remote.createService
import com.kukakang.siagarujuk.data.repository.RoomConsultationRepository
import com.kukakang.siagarujuk.domain.channel.ChannelResult
import com.kukakang.siagarujuk.domain.channel.TextNoteChannel
import com.kukakang.siagarujuk.domain.channel.VideoCallChannel
import com.kukakang.siagarujuk.domain.channel.VideoClipChannel
import com.kukakang.siagarujuk.domain.channel.VoiceNoteChannel
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import com.kukakang.siagarujuk.domain.repository.AttachmentStorage
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import com.kukakang.siagarujuk.domain.usecase.ContactChainUseCase
import com.kukakang.siagarujuk.notification.NotificationHelper
import com.kukakang.siagarujuk.util.NetworkMonitor
import com.kukakang.siagarujuk.worker.CaseSyncer
import com.kukakang.siagarujuk.worker.SyncWorker
import com.kukakang.siagarujuk.worker.SyncWorkerFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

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

    val attachmentStorage: AttachmentStorage = AppAttachmentStorage(context)

    val contactChain: ContactChainUseCase = ContactChainUseCase(
        listOf(
            VideoCallChannel { connectVideoCall() },
            VideoClipChannel { sendRecording(it.id, AttachmentType.KLIP) },
            VoiceNoteChannel { sendRecording(it.id, AttachmentType.VOICE_NOTE) },
            TextNoteChannel(),
        ),
    )

    /** Dipanggil setelah kasus atau lampiran baru tersimpan. */
    fun requestSync() = SyncWorker.sendNow(context)

    /** Tersambung hanya bila mode simulasi Normal DAN jaringan perangkat Online. // SIMULASI */
    private suspend fun connectVideoCall(): ChannelResult {
        delay(VIDEO_CALL_DELAY_MS)
        val network = networkMonitor.status.first()
        return if (DEFAULT_NETWORK_MODE == NetworkMode.NORMAL && network == NetworkStatus.ONLINE) {
            ChannelResult.Success
        } else {
            ChannelResult.Failure("Sinyal tidak cukup untuk video call")
        }
    }

    private suspend fun sendRecording(caseId: String, type: AttachmentType): ChannelResult {
        // Layanan simulasi tidak memakai jaringan, jadi kondisi offline diperiksa di sini.
        val result = if (networkMonitor.status.first() == NetworkStatus.OFFLINE) {
            ChannelResult.Failure("Tidak ada jaringan; rekaman menunggu di antrean")
        } else {
            caseSyncer.sendAttachmentNow(caseId, type)
        }
        if (result is ChannelResult.Failure) requestSync()
        return result
    }

    private companion object {
        /** Pilihan mode lewat layar Pengaturan menyusul di M6. */
        val DEFAULT_NETWORK_MODE = NetworkMode.NORMAL
        const val VIDEO_CALL_DELAY_MS = 1_500L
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
