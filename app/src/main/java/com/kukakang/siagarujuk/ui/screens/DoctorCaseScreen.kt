package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.ui.components.AttachmentPanel
import com.kukakang.siagarujuk.ui.components.CaseFindings
import com.kukakang.siagarujuk.ui.components.CaseHeader
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.ReplyCard
import com.kukakang.siagarujuk.ui.components.SectionTitle
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.viewmodel.DoctorCaseEvent
import com.kukakang.siagarujuk.viewmodel.DoctorCaseUiState

/** Detail kasus sisi dokter. Formulir balasan hilang setelah kasus dibalas. */
@Composable
fun DoctorCaseScreen(
    state: DoctorCaseUiState,
    onEvent: (DoctorCaseEvent) -> Unit,
    onBack: () -> Unit,
) {
    val case = state.case
    val reply = state.reply
    Scaffold(
        topBar = { SiagaTopBar("Kasus masuk", onBack) },
        bottomBar = {
            if (case != null && reply == null) {
                Surface(tonalElevation = 3.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Di dekat tombol agar kegagalan selalu terlihat tanpa menggulir.
                        state.message?.let {
                            Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                        }
                        PrimaryButton(
                            text = if (state.isSending) "Mengirim…" else "Kirim balasan",
                            enabled = state.canSend,
                            onClick = { onEvent(DoctorCaseEvent.Send) },
                        )
                    }
                }
            }
        },
        modifier = Modifier.imePadding(),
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
            CaseFindings(case, state.findings)
            AttachmentPanel(state.attachments, initiallyExpanded = true)
            if (state.pendingAttachments > 0) {
                Text(
                    "${state.pendingAttachments} lampiran masih dikirim petugas",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            if (reply != null) {
                state.message?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                SectionTitle("Balasan")
                ReplyCard(reply)
            } else {
                ReplyForm(state, onEvent)
            }
        }
    }
}

@Composable
private fun ReplyForm(state: DoctorCaseUiState, onEvent: (DoctorCaseEvent) -> Unit) {
    SectionTitle("Keputusan (wajib)")
    Column(modifier = Modifier.selectableGroup()) {
        DoctorDecision.entries.forEach { decision ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = state.decision == decision,
                        enabled = !state.isSending,
                        role = Role.RadioButton,
                        onClick = { onEvent(DoctorCaseEvent.DecisionChanged(decision)) },
                    ),
            ) {
                RadioButton(selected = state.decision == decision, onClick = null)
                Text(decision.label(), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    OutlinedTextField(
        value = state.advice,
        onValueChange = { onEvent(DoctorCaseEvent.AdviceChanged(it)) },
        label = { Text("Saran") },
        enabled = !state.isSending,
        minLines = 3,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("advice"),
    )
}
