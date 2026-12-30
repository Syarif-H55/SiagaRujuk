package com.kukakang.siagarujuk.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.kukakang.siagarujuk.ui.components.BottomActions
import com.kukakang.siagarujuk.ui.components.CaseFindings
import com.kukakang.siagarujuk.ui.components.CaseHeader
import com.kukakang.siagarujuk.ui.components.MutedText
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.ReplyCard
import com.kukakang.siagarujuk.ui.components.SecondaryButton
import com.kukakang.siagarujuk.ui.components.SectionCard
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.StatusTimeline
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
                BottomActions {
                    PrimaryButton(
                        text = if (state.contactFinished) "Lihat riwayat kontak" else "Lanjutkan hubungi dokter",
                        onClick = onContact,
                    )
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
            CaseHeader(case, state.directory.originOf(case))
            // Balasan adalah hal yang paling ditunggu, jadi tampil sebelum linimasa.
            state.replies.forEach { ReplyCard(it, state.directory.authorOf(it)) }
            SectionCard("Status") {
                StatusTimeline(case)
                if (state.replies.isEmpty()) MutedText("Belum ada balasan dokter")
            }

            AttachmentPanel(state.attachments, showUploadState = true)

            SectionCard("Ringkasan") { CaseFindings(case, state.findings) }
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
