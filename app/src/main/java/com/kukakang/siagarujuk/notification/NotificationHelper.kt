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
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.util.PermissionHandler
import com.kukakang.siagarujuk.worker.SyncNotifier

/** Notifikasi status kirim dan balasan dokter. Diketuk = membuka detail kasusnya. */
class NotificationHelper(private val context: Context) : SyncNotifier {

    private val manager = NotificationManagerCompat.from(context)

    init {
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_ID, "Status kirim kasus", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(REPLY_CHANNEL_ID, "Balasan dokter", NotificationManager.IMPORTANCE_HIGH),
            ),
        )
    }

    override fun caseSent(case: ConsultationCase) = showCase(case, CHANNEL_ID, "Kasus terkirim")

    override fun caseFailed(case: ConsultationCase) =
        showCase(case, CHANNEL_ID, "Belum terkirim, akan dicoba lagi")

    override fun caseReplied(case: ConsultationCase) =
        showCase(case, REPLY_CHANNEL_ID, "Dokter membalas kasus ${case.alias}")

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
            caseId = null,
        )
    }

    fun clearAll() = manager.cancelAll()

    /** Satu notifikasi per kasus: yang terbaru menggantikan yang lama. */
    private fun showCase(case: ConsultationCase, channel: String, title: String) = show(
        tag = case.id,
        channel = channel,
        title = title,
        text = "${case.alias} · ${case.category.label()} (simulasi)",
        caseId = case.id,
    )

    @SuppressLint("MissingPermission") // Diperiksa lewat PermissionHandler.
    private fun show(tag: String, channel: String, title: String, text: String, caseId: String?) {
        if (!PermissionHandler.canNotify(context)) return
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent(tag, caseId))
            .setOnlyAlertOnce(caseId == null)
            .setAutoCancel(true)
            .build()
        manager.notify(tag, NOTIFICATION_ID, notification)
    }

    private fun openIntent(tag: String, caseId: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            // Data membedakan PendingIntent tiap kasus; tanpa ini semuanya membuka kasus yang sama.
            .setData(Uri.fromParts("siagarujuk", tag, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_CASE_ID, caseId)
        return PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val CHANNEL_ID = "status_kirim"
        const val REPLY_CHANNEL_ID = "balasan_dokter"
        const val EXTRA_CASE_ID = "caseId"
        private const val SAMPLES_TAG = "data-contoh"
        private const val NOTIFICATION_ID = 1
    }
}
