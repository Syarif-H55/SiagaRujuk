package com.kukakang.siagarujuk.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.view.video.AudioConfig
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kukakang.siagarujuk.R
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.SecondaryButton
import com.kukakang.siagarujuk.ui.components.SiagaCard
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.util.PermissionHandler
import com.kukakang.siagarujuk.util.PhotoCompressor
import com.kukakang.siagarujuk.util.VoiceRecorder
import com.kukakang.siagarujuk.viewmodel.CaptureEvent
import com.kukakang.siagarujuk.viewmodel.CapturePhase
import com.kukakang.siagarujuk.viewmodel.CaptureUiState
import com.kukakang.siagarujuk.viewmodel.formatCountdown
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val PREVIEW_MAX_SIDE_PX = 1080

/** Jalan keluar bila lampiran tidak bisa atau tidak ingin diambil. */
data class CaptureExits(
    val onBack: () -> Unit,
    val onUseVoiceNote: () -> Unit,
    val onSkipToText: () -> Unit,
)

/** Mengambil foto, klip, atau voice note. Izin yang ditolak selalu menyisakan jalan lanjut. */
@Composable
fun CaptureScreen(
    state: CaptureUiState,
    onEvent: (CaptureEvent) -> Unit,
    onSaved: () -> Unit,
    exits: CaptureExits,
) {
    LaunchedEffect(state.phase) {
        if (state.phase == CapturePhase.TERSIMPAN) onSaved()
    }
    KeepScreenOn(state.phase == CapturePhase.MEREKAM)

    val permissions = PermissionHandler.rememberCapturePermissions(state.type)
    val main = if (state.type == AttachmentType.VOICE_NOTE) Manifest.permission.RECORD_AUDIO else Manifest.permission.CAMERA

    Scaffold(topBar = { SiagaTopBar(state.type.title(), exits.onBack) }) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
        ) {
            when {
                state.phase == CapturePhase.MEMUAT || state.phase == CapturePhase.TERSIMPAN -> Unit
                state.phase == CapturePhase.TINJAU || state.phase == CapturePhase.MENYIMPAN ->
                    ReviewPanel(state, onEvent)
                main !in permissions.granted -> CaptureUnavailablePanel(
                    type = state.type,
                    reason = deniedReason(state.type),
                    retryLabel = permissions.actionLabel(main),
                    onRetry = { permissions.request(main) },
                    exits = exits,
                )
                state.type == AttachmentType.VOICE_NOTE -> VoicePanel(state, onEvent)
                else -> CameraPanel(
                    state = state,
                    onEvent = onEvent,
                    withAudio = Manifest.permission.RECORD_AUDIO in permissions.granted,
                    microphoneLabel = permissions.actionLabel(Manifest.permission.RECORD_AUDIO),
                    onRequestMicrophone = { permissions.request(Manifest.permission.RECORD_AUDIO) },
                    exits = exits,
                )
            }
        }
    }
}

private fun AttachmentType.title() = when (this) {
    AttachmentType.FOTO -> "Foto"
    AttachmentType.KLIP -> "Klip video"
    AttachmentType.VOICE_NOTE -> "Voice note"
}

private fun deniedReason(type: AttachmentType) = when (type) {
    AttachmentType.FOTO -> "Izin kamera belum diberikan, jadi foto tidak bisa diambil."
    AttachmentType.KLIP -> "Izin kamera belum diberikan, jadi klip video tidak bisa direkam."
    AttachmentType.VOICE_NOTE -> "Izin mikrofon belum diberikan, jadi voice note tidak bisa direkam."
}

/** Penjelasan + alternatif saat izin ditolak atau perangkat tidak punya kamera. */
@Composable
fun CaptureUnavailablePanel(
    type: AttachmentType,
    reason: String,
    retryLabel: String?,
    onRetry: () -> Unit,
    exits: CaptureExits,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("capture_unavailable"),
    ) {
        SiagaCard {
            Text(reason, style = MaterialTheme.typography.titleMedium)
            Text(
                "Data kasus tidak terpengaruh dan tetap dikirim tanpa lampiran ini.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (type == AttachmentType.FOTO) {
            PrimaryButton("Kembali tanpa foto", exits.onBack)
        } else {
            if (type == AttachmentType.KLIP) PrimaryButton("Pakai voice note", exits.onUseVoiceNote)
            SecondaryButton("Lewati ke catatan teks", exits.onSkipToText)
        }
        if (retryLabel != null) SecondaryButton(retryLabel, onRetry)
    }
}

@Composable
private fun CameraPanel(
    state: CaptureUiState,
    onEvent: (CaptureEvent) -> Unit,
    withAudio: Boolean,
    microphoneLabel: String,
    onRequestMicrophone: () -> Unit,
    exits: CaptureExits,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isClip = state.type == AttachmentType.KLIP
    val controller = remember { LifecycleCameraController(context) }
    var ready by remember { mutableStateOf(false) }
    var cameraMissing by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf<Recording?>(null) }

    DisposableEffect(controller, lifecycleOwner) {
        var disposed = false
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            cameraMissing = true
        } else {
            controller.initializationFuture.addListener({
                if (!disposed) {
                    val bound = runCatching {
                        controller.initializationFuture.get()
                        controller.cameraSelector = listOf(
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                        ).first(controller::hasCamera)
                        controller.setEnabledUseCases(
                            if (isClip) CameraController.VIDEO_CAPTURE else CameraController.IMAGE_CAPTURE,
                        )
                        if (isClip) {
                            val quality = if (state.dataSaver) Quality.SD else Quality.HD
                            controller.videoCaptureQualitySelector =
                                QualitySelector.from(quality, FallbackStrategy.lowerQualityOrHigherThan(quality))
                        }
                        controller.bindToLifecycle(lifecycleOwner)
                    }.isSuccess
                    ready = bound
                    cameraMissing = !bound
                }
            }, ContextCompat.getMainExecutor(context))
        }
        onDispose {
            disposed = true
            recording?.stop()
            controller.unbind()
        }
    }

    if (cameraMissing) {
        CaptureUnavailablePanel(
            type = state.type,
            reason = "Kamera tidak tersedia di perangkat ini.",
            retryLabel = null,
            onRetry = {},
            exits = exits,
        )
        return
    }

    val busy = state.phase == CapturePhase.MEREKAM
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                PreviewView(it).apply {
                    // TextureView: tetap berada di dalam batas layoutnya saat navigasi beranimasi.
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    this.controller = controller
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                // Pratinjau mengisi area dan bisa meluber menutupi hitung mundur.
                .clip(RoundedCornerShape(16.dp))
                .testTag("camera_preview"),
        )
        if (isClip) Countdown(state)
        if (isClip && !withAudio) {
            Text(
                "Klip direkam tanpa suara karena izin mikrofon belum diberikan.",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!busy) {
                TextButton(onClick = onRequestMicrophone, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(microphoneLabel)
                }
            }
        }
        ErrorText(state.error)
        when {
            !isClip -> PrimaryButton(
                text = if (busy) "Mengambil foto…" else "Ambil foto",
                enabled = ready && !busy,
                onClick = {
                    onEvent(CaptureEvent.Started)
                    controller.takePhoto(context, state.outputPath, onEvent)
                },
            )
            busy -> PrimaryButton("Berhenti", onClick = { recording?.stop() })
            else -> PrimaryButton(
                text = "Mulai merekam",
                enabled = ready,
                onClick = {
                    onEvent(CaptureEvent.Started)
                    recording = controller.recordClip(context, state, withAudio, onEvent)
                },
            )
        }
    }
}

private fun LifecycleCameraController.takePhoto(context: Context, path: String, onEvent: (CaptureEvent) -> Unit) {
    val failed = CaptureEvent.Failed("Foto gagal diambil, silakan coba lagi.")
    val callback = object : ImageCapture.OnImageSavedCallback {
        override fun onImageSaved(results: ImageCapture.OutputFileResults) = onEvent(CaptureEvent.Finished(null))

        override fun onError(exception: ImageCaptureException) = onEvent(failed)
    }
    try {
        takePicture(
            ImageCapture.OutputFileOptions.Builder(File(path)).build(),
            ContextCompat.getMainExecutor(context),
            callback,
        )
    } catch (e: IllegalStateException) {
        onEvent(failed)
    }
}

@SuppressLint("MissingPermission") // withAudio hanya true bila izin mikrofon sudah diberikan.
private fun LifecycleCameraController.recordClip(
    context: Context,
    state: CaptureUiState,
    withAudio: Boolean,
    onEvent: (CaptureEvent) -> Unit,
): Recording? {
    val failed = CaptureEvent.Failed("Klip gagal direkam, silakan coba lagi.")
    val file = File(state.outputPath)
    return try {
        startRecording(
            FileOutputOptions.Builder(file).setDurationLimitMillis(state.limitMs).build(),
            if (withAudio) AudioConfig.create(true) else AudioConfig.AUDIO_DISABLED,
            ContextCompat.getMainExecutor(context),
        ) { event ->
            val elapsedMs = event.recordingStats.recordedDurationNanos / 1_000_000
            when (event) {
                is VideoRecordEvent.Status -> onEvent(CaptureEvent.Progress(elapsedMs))
                is VideoRecordEvent.Finalize -> onEvent(
                    if (event.isUsable() && file.length() > 0) CaptureEvent.Finished(elapsedMs) else failed,
                )
                else -> Unit
            }
        }
    } catch (e: IllegalStateException) {
        onEvent(failed)
        null
    }
}

/** Batas durasi atau aplikasi berpindah ke latar tetap menghasilkan klip yang utuh. */
private fun VideoRecordEvent.Finalize.isUsable(): Boolean = when (error) {
    VideoRecordEvent.Finalize.ERROR_NONE,
    VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED,
    VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE,
    -> true
    else -> false
}

@Composable
private fun VoicePanel(state: CaptureUiState, onEvent: (CaptureEvent) -> Unit) {
    val context = LocalContext.current
    val recorder = remember { VoiceRecorder(context.applicationContext) }
    val busy = state.phase == CapturePhase.MEREKAM

    DisposableEffect(recorder) { onDispose { recorder.stop() } }
    // Android membisukan mikrofon aplikasi di latar, jadi rekaman dihentikan dan disimpan.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { recorder.stop() }
    LaunchedEffect(busy) {
        while (busy) {
            onEvent(CaptureEvent.Progress(recorder.elapsedMs))
            delay(250)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_mic),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(96.dp),
                )
                Text(
                    if (busy) "Sedang merekam. Sebutkan kondisi pasien." else "Tekan tombol untuk mulai merekam suara.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Countdown(state)
        ErrorText(state.error)
        if (busy) {
            PrimaryButton("Berhenti", onClick = recorder::stop)
        } else {
            PrimaryButton(
                text = "Mulai merekam",
                onClick = {
                    onEvent(CaptureEvent.Started)
                    recorder.start(
                        path = state.outputPath,
                        maxDurationMs = state.limitMs,
                        onFinished = { onEvent(CaptureEvent.Finished(it)) },
                        onError = { onEvent(CaptureEvent.Failed("Voice note gagal direkam atau terlalu pendek.")) },
                    )
                },
            )
        }
    }
}

@Composable
private fun ReviewPanel(state: CaptureUiState, onEvent: (CaptureEvent) -> Unit) {
    val saving = state.phase == CapturePhase.MENYIMPAN
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (state.type == AttachmentType.FOTO) {
                PhotoPreview(state.outputPath)
            } else {
                Text(
                    "Durasi rekaman ${formatCountdown(state.elapsedMs)}",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        }
        PrimaryButton(
            text = if (saving) "Menyimpan…" else "Pakai",
            enabled = !saving,
            onClick = { onEvent(CaptureEvent.Use) },
        )
        SecondaryButton("Ulangi", onClick = { onEvent(CaptureEvent.Retake) }, enabled = !saving)
    }
}

@Composable
private fun PhotoPreview(path: String) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) { PhotoCompressor.decodeUpright(File(path), PREVIEW_MAX_SIDE_PX) }
    }
    bitmap?.let {
        Image(it.asImageBitmap(), contentDescription = "Foto yang baru diambil", modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun Countdown(state: CaptureUiState) {
    Text(
        text = "Sisa waktu ${formatCountdown(state.remainingMs)}",
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().testTag("countdown"),
    )
}

@Composable
private fun ErrorText(message: String?) {
    if (message != null) {
        Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Tanpa ini layar bisa mati dan menghentikan rekaman sebelum batas 2 menit. */
@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}
