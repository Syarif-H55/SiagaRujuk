package com.kukakang.siagarujuk

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.work.Configuration
import androidx.work.DelegatingWorkerFactory
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import androidx.work.await
import com.kukakang.siagarujuk.data.TestDataManager
import com.kukakang.siagarujuk.data.local.AppAttachmentStorage
import com.kukakang.siagarujuk.data.local.AppDatabase
import com.kukakang.siagarujuk.data.prefs.UserPrefsDataStore
import com.kukakang.siagarujuk.data.remote.ModeAwareRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.NetworkMode
import com.kukakang.siagarujuk.data.remote.toStatus
import com.kukakang.siagarujuk.data.repository.RoomConsultationRepository
import com.kukakang.siagarujuk.domain.channel.ChannelResult
import com.kukakang.siagarujuk.domain.channel.TextNoteChannel
import com.kukakang.siagarujuk.domain.channel.VideoCallChannel
import com.kukakang.siagarujuk.domain.channel.VideoClipChannel
import com.kukakang.siagarujuk.domain.channel.VoiceNoteChannel
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.domain.model.worstNetwork
import com.kukakang.siagarujuk.domain.repository.AttachmentStorage
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import com.kukakang.siagarujuk.domain.usecase.ContactChainUseCase
import com.kukakang.siagarujuk.notification.NotificationHelper
import com.kukakang.siagarujuk.util.NetworkMonitor
import com.kukakang.siagarujuk.viewmodel.SettingsActions
import com.kukakang.siagarujuk.worker.CaseSyncer
import com.kukakang.siagarujuk.worker.DoctorReplyFetcher
import com.kukakang.siagarujuk.worker.DoctorReplySender
import com.kukakang.siagarujuk.worker.DoctorReplyWorker
import com.kukakang.siagarujuk.worker.DoctorReplyWorkerFactory
import com.kukakang.siagarujuk.worker.SyncWorker
import com.kukakang.siagarujuk.worker.SyncWorkerFactory
import com.kukakang.siagarujuk.worker.isAwaitingReply
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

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

    private val networkMonitor: NetworkMonitor = NetworkMonitor(context)

    /** Jaringan perangkat digabung dengan mode simulasi dari Pengaturan. */
    val networkCondition: Flow<NetworkCondition> =
        combine(networkMonitor.status, userPrefs.prefs.map { it.networkMode.toStatus() }, ::worstNetwork)

    private val remote = ModeAwareRemoteConsultationService(currentMode = { userPrefs.prefs.first().networkMode })

    private val notifications = NotificationHelper(context)

    private suspend fun isDoctorActive() = userPrefs.prefs.first().role == UserRole.DOKTER

    val caseSyncer: CaseSyncer = CaseSyncer(
        repository = consultationRepository,
        remote = remote,
        notifier = notifications,
        onCaseSent = { scheduleReply(it, ExistingWorkPolicy.KEEP) },
        isDoctorActive = ::isDoctorActive,
    )

    val replyFetcher: DoctorReplyFetcher =
        DoctorReplyFetcher(consultationRepository, remote, notifications, isPaused = ::isDoctorActive)

    val replySender: DoctorReplySender = DoctorReplySender(
        repository = consultationRepository,
        remote = remote,
        notifier = notifications,
        isOffline = { networkCondition.first().status == NetworkStatus.OFFLINE },
        cancelSimulatedReply = { DoctorReplyWorker.cancel(context, it) },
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

    private val testData = TestDataManager(
        repository = consultationRepository,
        storage = attachmentStorage,
        requestSync = ::requestSync,
        cancelWork = {
            WorkManager.getInstance(context).cancelUniqueWork(SyncWorker.UNIQUE_NAME).await()
            DoctorReplyWorker.cancelAll(context)
        },
        whileSyncIdle = caseSyncer::whileIdle,
        clearNotifications = notifications::clearAll,
    )

    val settingsActions = SettingsActions(
        setDataSaver = userPrefs::setDataSaver,
        setClipLimit = userPrefs::setClipLimitMinutes,
        setNetworkMode = ::changeNetworkMode,
        loadSamples = testData::loadSamples,
        deleteAll = testData::deleteAll,
    )

    /**
     * Ganti peran aktif. Balasan simulasi dijeda selama peran Dokter dan dijadwalkan lagi saat
     * kembali ke Petugas. [announceWaiting] = ringkas kasus yang sudah menunggu dalam satu notifikasi.
     */
    suspend fun changeRole(role: UserRole, announceWaiting: Boolean = true) {
        val changed = userPrefs.prefs.first().role != role
        userPrefs.setRole(role)
        if (role == UserRole.DOKTER) {
            DoctorReplyWorker.cancelAll(context)
            val waiting = consultationRepository.observeCases().first().count { it.isAwaitingReply }
            if (changed && announceWaiting && waiting > 0) notifications.casesWaiting(waiting)
        } else {
            notifications.clearCasesWaiting()
            scheduleReplies(ExistingWorkPolicy.KEEP)
        }
    }

    /** Antrean dan balasan langsung dicoba lagi, tanpa menunggu jeda ulang dari mode sebelumnya. */
    private suspend fun changeNetworkMode(mode: NetworkMode) {
        if (userPrefs.prefs.first().networkMode == mode) return
        userPrefs.setNetworkMode(mode)
        requestSync()
        scheduleReplies(ExistingWorkPolicy.REPLACE)
    }

    /** Kasus yang sudah terkirim tetapi belum dibalas, mis. bila aplikasi mati tepat setelah mengirim. */
    suspend fun scheduleReplies(policy: ExistingWorkPolicy) =
        consultationRepository.observeCases().first()
            .filter { it.isAwaitingReply }
            .forEach { scheduleReply(it.id, policy) }

    private suspend fun scheduleReply(caseId: String, policy: ExistingWorkPolicy) {
        if (!isDoctorActive()) DoctorReplyWorker.schedule(context, caseId, remote.replyDelayMs(), policy)
    }

    /** Tersambung hanya bila mode simulasi Normal DAN jaringan perangkat Online. // SIMULASI */
    private suspend fun connectVideoCall(): ChannelResult {
        delay(VIDEO_CALL_DELAY_MS)
        return if (networkCondition.first().status == NetworkStatus.ONLINE) {
            ChannelResult.Success
        } else {
            ChannelResult.Failure("Sinyal tidak cukup untuk video call")
        }
    }

    private suspend fun sendRecording(caseId: String, type: AttachmentType): ChannelResult {
        // Layanan simulasi tidak memakai jaringan, jadi kondisi offline diperiksa di sini.
        val result = if (networkCondition.first().status == NetworkStatus.OFFLINE) {
            ChannelResult.Failure("Tidak ada jaringan; rekaman menunggu di antrean")
        } else {
            caseSyncer.sendAttachmentNow(caseId, type)
        }
        if (result is ChannelResult.Failure) requestSync()
        return result
    }

    private companion object {
        const val VIDEO_CALL_DELAY_MS = 1_500L
    }
}

class SiagaRujukApplication : Application(), Configuration.Provider {

    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(
                DelegatingWorkerFactory().apply {
                    addFactory(SyncWorkerFactory { container.caseSyncer })
                    addFactory(DoctorReplyWorkerFactory { container.replyFetcher })
                },
            )
            .build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SyncWorker.ensureScheduled(this)
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            container.scheduleReplies(ExistingWorkPolicy.KEEP)
        }
    }
}
