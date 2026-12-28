package com.kukakang.siagarujuk.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock

/** Perekam voice note (AAC). Berhenti sendiri saat batas durasi tercapai. */
class VoiceRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var startedAt = 0L
    private var onFinished: (Long) -> Unit = {}
    private var onError: () -> Unit = {}

    val elapsedMs: Long get() = if (recorder == null) 0 else SystemClock.elapsedRealtime() - startedAt

    fun start(path: String, maxDurationMs: Long, onFinished: (durationMs: Long) -> Unit, onError: () -> Unit) {
        this.onFinished = onFinished
        this.onError = onError
        val created = newRecorder()
        try {
            created.setAudioSource(MediaRecorder.AudioSource.MIC)
            created.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            created.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            created.setAudioEncodingBitRate(32_000)
            created.setAudioSamplingRate(16_000)
            created.setMaxDuration(maxDurationMs.toInt())
            created.setOutputFile(path)
            created.setOnInfoListener { _, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) stop()
            }
            created.setOnErrorListener { _, _, _ -> stop() }
            created.prepare()
            created.start()
            startedAt = SystemClock.elapsedRealtime()
            recorder = created
        } catch (e: Exception) {
            // Mikrofon dipakai aplikasi lain, izin dicabut, atau penyimpanan penuh.
            created.release()
            onError()
        }
    }

    /** Aman dipanggil berulang; hanya panggilan pertama yang melaporkan hasil. */
    fun stop() {
        val current = recorder ?: return
        val duration = elapsedMs
        recorder = null
        val valid = runCatching { current.stop() }.isSuccess
        current.release()
        // stop() gagal bila belum ada suara yang terekam (terlalu pendek).
        if (valid) onFinished(duration) else onError()
    }

    private fun newRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
}
