package com.kukakang.siagarujuk.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.kukakang.siagarujuk.MainActivity
import com.kukakang.siagarujuk.R
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.components.style
import com.kukakang.siagarujuk.util.PermissionHandler
import com.kukakang.siagarujuk.worker.SyncNotifier

/** Notifikasi status kirim dan balasan dokter. Diketuk = membuka detail kasusnya. */
class NotificationHelper(private val context: Context) : SyncNotifier {

    private val manager = NotificationManagerCompat.from(context)

    init {
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_ID, "Status kirim kasus", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(INBOX_CHANNEL_ID, "Kasus baru untuk dokter", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(REPLY_CHANNEL_ID, "Balasan dokter", NotificationManager.IMPORTANCE_HIGH),
            ),
        )
    }

    override fun caseSent(case: ConsultationCase) = showCase(case, CHANNEL_ID, "Kasus terkirim")

    override fun caseFailed(case: ConsultationCase) =
        showCase(case, CHANNEL_ID, "Belum terkirim, akan dicoba lagi")

    override fun caseReplied(case: ConsultationCase) =
        showCase(case, REPLY_CHANNEL_ID, "Dokter membalas kasus ${case.alias}")

    override fun caseArrived(case: ConsultationCase) =
        showCase(case, INBOX_CHANNEL_ID, "Kasus baru masuk: ${case.triageLevel.style().label}", UserRole.DOKTER)

    /** Kasus yang sudah menunggu saat peran berganti ke Dokter. */
    fun casesWaiting(count: Int) = show(
        tag = WAITING_TAG,
        channel = INBOX_CHANNEL_ID,
        title = "$count kasus menunggu",
        text = "Buka kotak masuk dokter (simulasi)",
        role = UserRole.DOKTER,
        caseId = null,
    )

    fun clearCasesWaiting() = manager.cancel(WAITING_TAG, NOTIFICATION_ID)

    /** Satu notifikasi yang diperbarui di tempat; hanya berbunyi saat pertama muncul. */
    override fun samplesChanged(samples: List<ConsultationCase>) {
        if (samples.isEmpty()) return
        val sent = samples.count { it.status != CaseStatus.DRAFT && it.status != CaseStatus.ANTRE }
        val replied = samples.count { it.status == CaseStatus.DIBALAS }
        show(
            tag = SAMPLES_TAG,
            channel = CHANNEL_ID,
            title = "Data contoh (simulasi)",
            text = "$sent dari ${samples.size} terkirim, $replied dibalas dokter",
            role = null,
            caseId = null,
        )
    }

    fun clearAll() = manager.cancelAll()

    /** Satu notifikasi per kasus: yang terbaru menggantikan yang lama. */
    private fun showCase(case: ConsultationCase, channel: String, title: String, role: UserRole = UserRole.PETUGAS) = show(
        tag = case.id,
        channel = channel,
        title = title,
        text = "${case.alias} · ${case.category.label()} (simulasi)",
        role = role,
        caseId = case.id,
    )

    @SuppressLint("MissingPermission") // Diperiksa lewat PermissionHandler.
    private fun show(tag: String, channel: String, title: String, text: String, role: UserRole?, caseId: String?) {
        if (!PermissionHandler.canNotify(context)) return
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent(tag, role, caseId))
            .setOnlyAlertOnce(caseId == null)
            .setAutoCancel(true)
            .build()
        manager.notify(tag, NOTIFICATION_ID, notification)
    }

    /** [role] = sisi yang dibuka; null = hanya membuka aplikasi. */
    private fun openIntent(tag: String, role: UserRole?, caseId: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            // Data membedakan PendingIntent tiap kasus dan peran; tanpa ini semuanya membuka layar yang sama.
            .setData(Uri.fromParts("siagarujuk", tag, role?.name))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_CASE_ID, caseId)
            .putExtra(EXTRA_ROLE, role?.name)
        return PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val CHANNEL_ID = "status_kirim"
        const val REPLY_CHANNEL_ID = "balasan_dokter"
        const val INBOX_CHANNEL_ID = "kasus_baru"
        const val EXTRA_ROLE = "role"
        const val EXTRA_CASE_ID = "caseId"
        private const val WAITING_TAG = "kasus-menunggu"
        private const val SAMPLES_TAG = "data-contoh"
        private const val NOTIFICATION_ID = 1
    }
}
