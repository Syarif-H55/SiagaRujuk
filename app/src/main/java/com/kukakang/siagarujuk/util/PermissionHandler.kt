package com.kukakang.siagarujuk.util

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kukakang.siagarujuk.domain.model.AttachmentType

/** Keadaan izin kamera/mikrofon untuk satu layar. */
class CapturePermissions(
    val granted: Set<String>,
    /** Ditolak permanen: Android tidak lagi menampilkan dialog, jadi arahkan ke pengaturan. */
    private val blocked: Set<String>,
    private val ask: (String) -> Unit,
    private val openSettings: () -> Unit,
) {
    fun actionLabel(permission: String): String = if (permission in blocked) "Buka pengaturan" else "Coba lagi"

    fun request(permission: String) = if (permission in blocked) openSettings() else ask(permission)
}

/** Satu pintu izin runtime: notifikasi, kamera, dan mikrofon. */
object PermissionHandler {

    /** Sebelum Android 13 notifikasi tidak memerlukan izin runtime. */
    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun permissionsFor(type: AttachmentType): List<String> = when (type) {
        AttachmentType.FOTO -> listOf(Manifest.permission.CAMERA)
        AttachmentType.KLIP -> listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        AttachmentType.VOICE_NOTE -> listOf(Manifest.permission.RECORD_AUDIO)
    }

    /** Meminta izin untuk [type] sekali saat layar dibuka, lalu memantau hasilnya. */
    @Composable
    fun rememberCapturePermissions(type: AttachmentType): CapturePermissions {
        val context = LocalContext.current
        val needed = remember(type) { permissionsFor(type) }
        fun currentlyGranted() = needed.filter { isGranted(context, it) }.toSet()

        var granted by remember { mutableStateOf(currentlyGranted()) }
        var blocked by rememberSaveable { mutableStateOf(emptySet<String>()) }
        var asked by rememberSaveable { mutableStateOf(false) }
        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { result ->
            granted = currentlyGranted()
            val activity = context.findActivity()
            val nowBlocked = result.filter { (permission, ok) ->
                !ok && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
            }.keys
            blocked = blocked - result.keys + nowBlocked
        }

        LaunchedEffect(Unit) {
            val missing = needed - granted
            if (!asked && missing.isNotEmpty()) {
                asked = true
                launcher.launch(missing.toTypedArray())
            }
        }
        // Izin bisa berubah saat petugas kembali dari pengaturan.
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = currentlyGranted() }

        return CapturePermissions(
            granted = granted,
            blocked = blocked,
            ask = { launcher.launch(arrayOf(it)) },
            openSettings = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    ),
                )
            },
        )
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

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
