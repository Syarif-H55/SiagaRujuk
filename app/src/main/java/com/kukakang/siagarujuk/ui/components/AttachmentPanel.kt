package com.kukakang.siagarujuk.ui.components

import android.graphics.Bitmap
import android.media.MediaPlayer
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.util.PhotoCompressor
import com.kukakang.siagarujuk.viewmodel.formatCountdown
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PHOTO_MAX_SIDE_PX = 1080

fun AttachmentType.label(): String = when (this) {
    AttachmentType.FOTO -> "Foto"
    AttachmentType.KLIP -> "Klip video"
    AttachmentType.VOICE_NOTE -> "Voice note"
}

/** Daftar lampiran yang bisa dilipat; dipakai petugas dan dokter. */
@Composable
fun AttachmentPanel(
    attachments: List<Attachment>,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    /** Status unggah hanya berguna bagi petugas. */
    showUploadState: Boolean = false,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .heightIn(min = 48.dp)
                .testTag("attachment_toggle"),
        ) {
            Text("Lampiran (${attachments.size})", style = MaterialTheme.typography.titleMedium)
            Text(
                if (expanded) "Tutup ▲" else "Buka ▼",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.testTag("attachment_list")) {
                if (attachments.isEmpty()) Text("Belum ada lampiran", style = MaterialTheme.typography.bodyLarge)
                attachments.forEach { attachment ->
                    key(attachment.id) { AttachmentCard(attachment, showUploadState) }
                }
            }
        }
    }
}

@Composable
private fun AttachmentCard(attachment: Attachment, showUploadState: Boolean) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val duration = attachment.durationMs?.let { " · ${formatCountdown(it)}" }.orEmpty()
            Text(attachment.type.label() + duration, style = MaterialTheme.typography.titleSmall)
            if (showUploadState) {
                Text(attachment.uploadState.label(), style = MaterialTheme.typography.bodyMedium)
            }
            when (attachment.type) {
                AttachmentType.FOTO -> Photo(attachment.path)
                AttachmentType.KLIP -> ClipPlayer(attachment.path)
                AttachmentType.VOICE_NOTE -> VoicePlayer(attachment.path)
            }
        }
    }
}

@Composable
private fun Photo(path: String) {
    var failed by remember(path) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) { PhotoCompressor.decodeUpright(File(path), PHOTO_MAX_SIDE_PX) }
        failed = value == null
    }
    bitmap?.let {
        Image(
            it.asImageBitmap(),
            contentDescription = "Foto lampiran",
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp),
        )
    }
    if (failed) UnreadableFile()
}

@Composable
private fun ClipPlayer(path: String) {
    var playing by remember(path) { mutableStateOf(false) }
    var failed by remember(path) { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { playing = false }
    if (playing) {
        AndroidView(
            factory = { context ->
                VideoView(context).apply {
                    setOnCompletionListener { playing = false }
                    setOnErrorListener { _, _, _ ->
                        playing = false
                        failed = true
                        true
                    }
                    setVideoPath(path)
                    start()
                }
            },
            onRelease = { it.stopPlayback() },
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp),
        )
    }
    PlayButton(playing) {
        failed = false
        playing = !playing
    }
    if (failed) UnreadableFile()
}

@Composable
private fun VoicePlayer(path: String) {
    var player by remember(path) { mutableStateOf<MediaPlayer?>(null) }
    var failed by remember(path) { mutableStateOf(false) }
    fun stop() {
        player?.release()
        player = null
    }
    DisposableEffect(path) { onDispose { stop() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stop() }
    PlayButton(playing = player != null) {
        if (player != null) {
            stop()
        } else {
            val created = MediaPlayer()
            // prepare() boleh sinkron: berkasnya lokal dan kecil.
            val started = runCatching {
                created.setDataSource(path)
                created.setOnCompletionListener { stop() }
                created.prepare()
                created.start()
            }.isSuccess
            failed = !started
            if (started) player = created else created.release()
        }
    }
    if (failed) UnreadableFile()
}

@Composable
private fun PlayButton(playing: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(if (playing) "■ Berhenti" else "▶ Putar")
    }
}

@Composable
private fun UnreadableFile() {
    Text(
        "Berkas tidak bisa dibuka",
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}
