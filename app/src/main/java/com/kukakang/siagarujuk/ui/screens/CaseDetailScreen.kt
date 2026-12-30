package com.kukakang.siagarujuk.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.ui.components.AttachmentPanel
import com.kukakang.siagarujuk.ui.components.CaseFindings
import com.kukakang.siagarujuk.ui.components.CaseHeader
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.ReplyCard
import com.kukakang.siagarujuk.ui.components.SectionTitle
import com.kukakang.siagarujuk.ui.components.SecondaryButton
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.util.toSummaryText
import com.kukakang.siagarujuk.viewmodel.CaseDetailUiState

/** Detail kasus sisi petugas: status, balasan, ringkasan, dan lampiran. */
@Composable
fun CaseDetailScreen(
    state: CaseDetailUiState,
    onContact: () -> Unit,
    onBack: () -> Unit,
) {
    val case = state.case
    val context = LocalContext.current
    Scaffold(
        topBar = { SiagaTopBar("Detail kasus", onBack) },
        bottomBar = {
            if (case != null) {
                Surface(tonalElevation = 3.dp) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        PrimaryButton(
                            text = if (state.contactFinished) "Lihat riwayat kontak" else "Lanjutkan hubungi dokter",
                            onClick = onContact,
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            if (case == null) {
                if (!state.isLoading) Text("Kasus tidak ditemukan", style = MaterialTheme.typography.titleMedium)
                return@Column
            }
            CaseHeader(case)
            Text(
                "Status: ${case.status.label()} · ${case.syncState.label()}",
                style = MaterialTheme.typography.bodyLarge,
            )

            SectionTitle("Balasan dokter")
            if (state.replies.isEmpty()) {
                Text("Belum ada balasan", style = MaterialTheme.typography.bodyLarge)
            } else {
                state.replies.forEach { ReplyCard(it) }
            }

            AttachmentPanel(state.attachments, showUploadState = true)

            CaseFindings(case, state.findings)
            val summary = case.toSummaryText(state.findings)
            var copied by remember(summary) { mutableStateOf(false) }
            SecondaryButton(
                text = if (copied) "Ringkasan disalin" else "Salin ringkasan",
                onClick = {
                    copyToClipboard(context, summary)
                    copied = true
                },
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("Ringkasan kasus", text))
}
