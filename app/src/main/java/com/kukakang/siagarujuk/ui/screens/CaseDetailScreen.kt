package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.TriageChip
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.viewmodel.CaseDetailUiState

fun DoctorDecision.label(): String = when (this) {
    DoctorDecision.RUJUK -> "Rujuk"
    DoctorDecision.OBSERVASI -> "Observasi di puskesmas"
    DoctorDecision.PERLU_DATA_TAMBAHAN -> "Perlu data tambahan"
}

/** Versi dasar: ringkasan, status, dan balasan. Lampiran dan salin ringkasan menyusul. */
@Composable
fun CaseDetailScreen(
    state: CaseDetailUiState,
    onContact: () -> Unit,
    onBack: () -> Unit,
) {
    val case = state.case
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TriageChip(case.triageLevel)
                Text(case.category.label(), style = MaterialTheme.typography.titleMedium)
            }
            Text(case.alias, style = MaterialTheme.typography.headlineSmall)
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

            SectionTitle("Ringkasan")
            Text(case.complaint.ifBlank { "Keluhan belum diisi" }, style = MaterialTheme.typography.bodyLarge)
            state.findings.forEach { (label, value) ->
                Text("$label: $value", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun ReplyCard(reply: DoctorReply) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doctor_reply"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(reply.decision.label(), style = MaterialTheme.typography.titleMedium)
            Text(reply.advice, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
