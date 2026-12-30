package com.kukakang.siagarujuk

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.work.Configuration
import androidx.work.DelegatingWorkerFactory
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import androidx.work.await
import com.kukakang.siagarujuk.data.DemoAccounts
import com.kukakang.siagarujuk.data.TestDataManager
import com.kukakang.siagarujuk.data.local.AppAttachmentStorage
import com.kukakang.siagarujuk.data.local.AppDatabase
import com.kukakang.siagarujuk.data.prefs.UserPrefsDataStore
import com.kukakang.siagarujuk.data.remote.ModeAwareRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.NetworkMode
import com.kukakang.siagarujuk.data.remote.toStatus
import com.kukakang.siagarujuk.data.repository.RoomAccountRepository
import com.kukakang.siagarujuk.data.repository.RoomConsultationRepository
import com.kukakang.siagarujuk.domain.channel.ChannelResult
import com.kukakang.siagarujuk.domain.channel.TextNoteChannel
import com.kukakang.siagarujuk.domain.channel.VideoCallChannel
import com.kukakang.siagarujuk.domain.channel.VideoClipChannel
import com.kukakang.siagarujuk.domain.channel.VoiceNoteChannel
import com.kukakang.siagarujuk.domain.model.ActivityLog
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.LogAction
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import com.kukakang.siagarujuk.domain.model.UserAccount
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.domain.model.worstNetwork
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import com.kukakang.siagarujuk.domain.repository.AttachmentStorage
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import com.kukakang.siagarujuk.domain.usecase.ContactChainUseCase
import com.kukakang.siagarujuk.domain.usecase.LoginResult
import com.kukakang.siagarujuk.domain.usecase.LoginUseCase
import com.kukakang.siagarujuk.notification.NotificationHelper
import com.kukakang.siagarujuk.util.NetworkMonitor
import com.kukakang.siagarujuk.util.PasswordHasher
import com.kukakang.siagarujuk.viewmodel.SettingsActions
import com.kukakang.siagarujuk.viewmodel.TestDataActions
import com.kukakang.siagarujuk.viewmodel.UserProfile
import com.kukakang.siagarujuk.worker.CaseSyncer
import com.kukakang.siagarujuk.worker.DoctorReplyFetcher
import com.kukakang.siagarujuk.worker.DoctorReplySender
import com.kukakang.siagarujuk.worker.DoctorReplyWorker
import com.kukakang.siagarujuk.worker.DoctorReplyWorkerFactory
import com.kukakang.siagarujuk.worker.SyncWorker
import com.kukakang.siagarujuk.worker.SyncWorkerFactory
import com.kukakang.siagarujuk.worker.isAwaitingReply
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Status masuk pengguna. */
sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val user: UserAccount) : SessionState
}

/** DI manual: satu instance dependensi untuk seluruh aplikasi. */
class AppContainer(private val context: Context, private val appScope: CoroutineScope) {

    private val database: AppDatabase = Room
        .databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
        // Belum ada data nyata (prototipe simulasi): perubahan skema boleh menghapus tabel.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    val consultationRepository: ConsultationRepository =
        RoomConsultationRepository(database.consultationDao())

    val accountRepository: AccountRepository = RoomAccountRepository(database.accountDao())

    val userPrefs: UserPrefsDataStore = UserPrefsDataStore(context)
    val notificationAsked: Flow<Boolean> = userPrefs.prefs.map { it.notificationAsked }

    val passwordHasher = PasswordHasher()

    private val checkLogin = LoginUseCase(accountRepository, passwordHasher)

    /** Akun demo harus siap sebelum login pertama diperiksa. */
    private val demoAccountsReady = appScope.async(start = CoroutineStart.LAZY) {
        DemoAccounts.seedIfEmpty(accountRepository, passwordHasher, System.currentTimeMillis())
    }

    /** Mengikuti database: akun yang dinonaktifkan langsung keluar. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val session: Flow<SessionState> = userPrefs.prefs.map { it.userId }.distinctUntilChanged().flatMapLatest { id ->
        if (id == null) {
            flowOf(SessionState.LoggedOut)
        } else {
            accountRepository.observeUser(id).map { user ->
                if (user != null && user.active) SessionState.LoggedIn(user) else SessionState.LoggedOut
            }
        }
    }.distinctUntilChanged()

    val profile: Flow<UserProfile?> = combine(session, accountRepository.observeFaskes()) { session, faskes ->
        (session as? SessionState.LoggedIn)?.user?.let { user ->
            UserProfile(user, faskes.firstOrNull { it.id == user.faskesId }?.name)
        }
    }

    suspend fun currentUser(): UserAccount? = (session.first() as? SessionState.LoggedIn)?.user

    private val networkMonitor: NetworkMonitor = NetworkMonitor(context)

    /** Jaringan perangkat digabung dengan mode simulasi dari Pengaturan. */
    val networkCondition: Flow<NetworkCondition> =
        combine(networkMonitor.status, userPrefs.prefs.map { it.networkMode.toStatus() }, ::worstNetwork)

    private val remote = ModeAwareRemoteConsultationService(currentMode = { userPrefs.prefs.first().networkMode })

    private val notifications = NotificationHelper(context)

    private suspend fun isDoctorActive() = currentUser()?.role == UserRole.DOKTER

    /** Balasan simulasi hanya berjalan saat petugas masuk, agar tidak mendahului dokter. */
    private suspend fun isReplyPaused() = currentUser()?.role != UserRole.PETUGAS

    val caseSyncer: CaseSyncer = CaseSyncer(
        repository = consultationRepository,
        remote = remote,
        notifier = notifications,
        onCaseSent = { scheduleReply(it, ExistingWorkPolicy.KEEP) },
        isDoctorActive = ::isDoctorActive,
    )

    val replyFetcher: DoctorReplyFetcher =
        DoctorReplyFetcher(consultationRepository, remote, notifications, isPaused = ::isReplyPaused)

    val replySender: DoctorReplySender = DoctorReplySender(
        repository = consultationRepository,
        remote = remote,
        notifier = notifications,
        isOffline = { networkCondition.first().status == NetworkStatus.OFFLINE },
        cancelSimulatedReply = { DoctorReplyWorker.cancel(context, it) },
        currentDoctorId = { currentUser()?.id },
        onSent = { log(LogAction.BALASAN_DIKIRIM, it.alias) },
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

    val testDataActions = TestDataActions(
        loadSamples = {
            testData.loadSamples().also { if (it > 0) log(LogAction.DATA_CONTOH_DIMUAT, "$it kasus") }
        },
        deleteAll = {
            testData.deleteAll()
            log(LogAction.DATA_UJI_DIHAPUS)
        },
    )

    val settingsActions = SettingsActions(
        setDataSaver = userPrefs::setDataSaver,
        setClipLimit = userPrefs::setClipLimitMinutes,
        setNetworkMode = ::changeNetworkMode,
        logout = ::logout,
    )

    suspend fun prepareDemoAccounts() = demoAccountsReady.await()

    /** Periksa akun lalu mulai sesi; layar berpindah lewat [session]. */
    suspend fun login(userId: String, password: String): LoginResult {
        prepareDemoAccounts()
        val result = checkLogin(userId, password)
        if (result is LoginResult.Success) startSession(result.user)
        return result
    }

    /** Untuk dokter, kasus yang sudah menunggu diringkas dalam satu notifikasi. */
    private suspend fun startSession(user: UserAccount) {
        userPrefs.setUserId(user.id)
        log(LogAction.MASUK, actorId = user.id)
        when (user.role) {
            UserRole.PETUGAS -> scheduleReplies(ExistingWorkPolicy.KEEP)
            UserRole.DOKTER -> {
                val waiting = consultationRepository.observeCases().first().count { it.isAwaitingReply }
                if (waiting > 0) notifications.casesWaiting(waiting)
            }
            UserRole.ADMIN -> Unit
        }
    }

    private suspend fun logout() {
        log(LogAction.KELUAR)
        userPrefs.setUserId(null)
        DoctorReplyWorker.cancelAll(context)
        // Notifikasi milik akun ini tidak boleh tersisa untuk pengguna berikutnya.
        notifications.clearAll()
    }

    suspend fun logAction(action: LogAction, detail: String) = log(action, detail)

    suspend fun logCaseCreated(case: ConsultationCase) = log(LogAction.KASUS_DIBUAT, case.alias)

    /** Log hanya pelengkap: kegagalannya tidak boleh menggagalkan tindakan utama. */
    private suspend fun log(action: LogAction, detail: String = "", actorId: String? = null) {
        try {
            val actor = actorId ?: currentUser()?.id ?: return
            accountRepository.addLog(ActivityLog(System.currentTimeMillis(), actor, action, detail))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("SiagaRujuk", "Log aktivitas gagal disimpan", e)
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
        if (!isReplyPaused()) DoctorReplyWorker.schedule(context, caseId, remote.replyDelayMs(), policy)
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
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        container = AppContainer(this, appScope)
        SyncWorker.ensureScheduled(this)
        appScope.launch {
            container.prepareDemoAccounts()
            container.scheduleReplies(ExistingWorkPolicy.KEEP)
        }
    }
}
