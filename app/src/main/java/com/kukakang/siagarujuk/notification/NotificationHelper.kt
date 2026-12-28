package com.kukakang.siagarujuk.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.kukakang.siagarujuk.R
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.util.PermissionHandler
import com.kukakang.siagarujuk.worker.SyncNotifier

/** Notifikasi status kirim. Notifikasi balasan dokter menyusul di M6. */
class NotificationHelper(private val context: Context) : SyncNotifier {

    private val manager = NotificationManagerCompat.from(context)

    init {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Status kirim kasus", NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    override fun caseSent(case: ConsultationCase) = show(case, "Kasus terkirim")

    override fun caseFailed(case: ConsultationCase) = show(case, "Belum terkirim, akan dicoba lagi")

    /** Satu notifikasi per kasus: "terkirim" menggantikan "belum terkirim". */
    @SuppressLint("MissingPermission") // Diperiksa lewat PermissionHandler.
    private fun show(case: ConsultationCase, title: String) {
        if (!PermissionHandler.canNotify(context)) return
        val openApp = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("${case.alias} · ${case.category.label()} (simulasi)")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(case.id, NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "status_kirim"
        private const val NOTIFICATION_ID = 1
    }
}
