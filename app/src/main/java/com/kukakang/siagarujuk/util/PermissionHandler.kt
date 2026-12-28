package com.kukakang.siagarujuk.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Satu pintu izin runtime. M4: notifikasi. Kamera dan mikrofon menyusul di M5. */
object PermissionHandler {

    /** Sebelum Android 13 notifikasi tidak memerlukan izin runtime. */
    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun canNotify(context: Context): Boolean =
        hasNotificationPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    /**
     * Meminta izin notifikasi satu kali bila [shouldAsk]. Penolakan tidak memblokir apa pun:
     * kasus tetap dikirim, hanya tanpa notifikasi.
     */
    @Composable
    fun RequestNotificationPermission(shouldAsk: Boolean, onAsked: () -> Unit) {
        val context = LocalContext.current
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
        LaunchedEffect(shouldAsk) {
            if (!shouldAsk) return@LaunchedEffect
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission(context)) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onAsked()
        }
    }
}
