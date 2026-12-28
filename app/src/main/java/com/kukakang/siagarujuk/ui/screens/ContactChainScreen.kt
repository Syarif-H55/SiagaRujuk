package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttempt
import com.kukakang.siagarujuk.domain.model.ContactAttemptStatus
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.ui.components.NetworkIndicator
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.components.style
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.ContactChainEvent
import com.kukakang.siagarujuk.viewmodel.ContactChainUiState
import com.kukakang.siagarujuk.viewmodel.requiredAttachment

private fun ChannelType.label() = when (this) {
    ChannelType.VIDEO_CALL -> "Video call (simulasi)"
    ChannelType.VIDEO_CLIP -> "Klip video"
    ChannelType.VOICE_NOTE -> "Voice note"
    ChannelType.TEXT -> "Catatan teks"
}

private fun ChannelType.actionLabel() = when (this) {
    ChannelType.VIDEO_CALL -> "Mulai video call"
    ChannelType.VIDEO_CLIP -> "Rekam klip video"
    ChannelType.VOICE_NOTE -> "Rekam voice note"
    ChannelType.TEXT -> "Kirim catatan teks"
}

/** Tahap menghubungi dokter, dari yang terkaya sampai teks. Bisa ditinggalkan kapan saja. */
@Composable
fun ContactChainScreen(
    state: ContactChainUiState,
    onEvent: (ContactChainEvent) -> Unit,
    onCapture: (AttachmentType) -> Unit,
    onDone: () -> Unit,
) {
    Scaffold(
        topBar = { SiagaTopBar("Hubungi dokter", onDone) },
        bottomBar = { if (!state.isLoading) ContactActions(state, onEvent, onCapture, onDone) },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            state.network?.let { NetworkIndicator(it) }
            val case = state.case
            if (case == null) {
                if (!state.isLoading) Text("Kasus tidak ditemukan", style = MaterialTheme.typography.titleMedium)
                return@Column
            }

            val sent = case.syncState == SyncState.BERHASIL
            StageCard(
                tag = "stage_DATA",
                glyph = if (sent) "✓" else "…",
                title = "Data terkirim",
                status = if (sent) "Berhasil" else case.syncState.label(),
                detail = if (sent) null else "Data sudah aman di antrean dan dikirim otomatis.",
            )
            state.stages.forEach { stage -> ChannelStage(stage, state, case) }

            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
            }
            SecondaryButton(
                text = if (state.photoCount == 0) "Tambah foto" else "Tambah foto (${state.photoCount} tersimpan)",
                onClick = { onCapture(AttachmentType.FOTO) },
            )
        }
    }
}

@Composable
private fun ChannelStage(stage: ChannelType, state: ContactChainUiState, case: ConsultationCase) {
    val attempt = state.attempts[stage]
    val isCurrent = state.current == stage
    val (glyph, status) = when {
        state.running == stage -> "…" to if (stage == ChannelType.VIDEO_CALL) "Menghubungi…" else "Mengirim…"
        attempt?.status == ContactAttemptStatus.BERHASIL -> "✓" to
            // Teks selalu diterima antrean, tetapi belum tentu sudah sampai.
            if (stage == ChannelType.TEXT && case.syncState != SyncState.BERHASIL) {
                "Masuk antrean, dikirim otomatis saat ada sinyal"
            } else {
                "Berhasil"
            }
        attempt?.status == ContactAttemptStatus.GAGAL -> "✕" to "Gagal"
        attempt?.status == ContactAttemptStatus.DILEWATI -> "»" to "Dilewati"
        isCurrent -> "●" to "Tahap sekarang"
        state.succeededVia != null -> "–" to "Tidak diperlukan"
        else -> "○" to "Belum dimulai"
    }
    val detail = attempt?.reason
        ?: if (stage == ChannelType.TEXT && isCurrent) "Ringkasan yang dikirim: ${case.noteText()}" else null
    StageCard("stage_${stage.name}", glyph, stage.label(), status, detail, highlighted = isCurrent)
}

private fun ConsultationCase.noteText() = listOf(
    alias,
    category.label(),
    "Triase ${triageLevel.style().label}",
    complaint.ifBlank { "keluhan belum diisi" },
).joinToString(" · ")

@Composable
private fun StageCard(
    tag: String,
    glyph: String,
    title: String,
    status: String,
    detail: String?,
    highlighted: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) colors.primaryContainer else colors.surfaceVariant,
            contentColor = if (highlighted) colors.onPrimaryContainer else colors.onSurfaceVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Text(glyph, style = MaterialTheme.typography.headlineSmall)
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(status, style = MaterialTheme.typography.bodyLarge)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ContactActions(
    state: ContactChainUiState,
    onEvent: (ContactChainEvent) -> Unit,
    onCapture: (AttachmentType) -> Unit,
    onDone: () -> Unit,
) {
    Surface(tonalElevation = 3.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
            val current = state.current
            if (current == null) {
                PrimaryButton("Selesai", onDone)
                return@Column
            }
            val attachment = current.requiredAttachment
            PrimaryButton(
                text = if (state.running != null) "Mohon tunggu…" else current.actionLabel(),
                enabled = state.running == null,
                onClick = {
                    if (attachment == null || state.hasRecordingFor(current)) {
                        onEvent(ContactChainEvent.RunStage)
                    } else {
                        onCapture(attachment)
                    }
                },
            )
            // Teks adalah tahap terakhir yang selalu berhasil, jadi tidak perlu dilewati.
            if (current != ChannelType.TEXT) {
                SecondaryButton("Lewati tahap ini", onClick = { onEvent(ContactChainEvent.SkipStage) })
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 1000)
@Composable
private fun ContactChainPreview() {
    SiagaRujukTheme {
        ContactChainScreen(
            state = ContactChainUiState(
                stages = ChannelType.entries,
                isLoading = false,
                case = ConsultationCase(
                    id = "1",
                    alias = "Pasien A-01",
                    category = EmergencyCategory.STROKE,
                    complaint = "Wajah mencong",
                    triageLevel = TriageLevel.MERAH,
                    status = CaseStatus.ANTRE,
                    createdAtEpochMs = 0,
                ),
                attempts = mapOf(
                    ChannelType.VIDEO_CALL to
                        ContactAttempt(ChannelType.VIDEO_CALL, ContactAttemptStatus.GAGAL, 0, "Sinyal lemah"),
                ),
            ),
            onEvent = {},
            onCapture = {},
            onDone = {},
        )
    }
}
