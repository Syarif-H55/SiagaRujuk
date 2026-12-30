package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.ui.components.BottomActions
import com.kukakang.siagarujuk.ui.components.CaseCard
import com.kukakang.siagarujuk.ui.components.EmptyMessage
import com.kukakang.siagarujuk.ui.components.FilterRow
import com.kukakang.siagarujuk.ui.components.MutedText
import com.kukakang.siagarujuk.ui.components.NetworkIndicator
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.SettingsAction
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.SimulationBanner
import com.kukakang.siagarujuk.ui.components.formatDateTime
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.CaseListEvent
import com.kukakang.siagarujuk.viewmodel.CaseListUiState
import com.kukakang.siagarujuk.viewmodel.ReplyFilter

@Composable
fun HomeScreen(
    state: CaseListUiState,
    onEvent: (CaseListEvent) -> Unit,
    onNewCase: () -> Unit,
    onOpenCase: (caseId: String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    Scaffold(
        topBar = {
            SiagaTopBar("Kasus") { SettingsAction(onOpenSettings) }
        },
        bottomBar = {
            BottomActions { PrimaryButton(text = "Kasus Baru", onClick = onNewCase) }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SimulationBanner()
            state.network?.let { NetworkIndicator(it, Modifier.padding(horizontal = 16.dp)) }
            if (!state.isLoading && state.cases.isEmpty()) {
                EmptyMessage("Belum ada kasus")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.testTag("case_list"),
                ) {
                    if (!state.isLoading) item(key = "ringkasan") { Summary(state, onEvent) }
                    if (!state.isLoading && state.visibleCases.isEmpty()) {
                        item(key = "kosong") { EmptyMessage("Tidak ada kasus yang cocok") }
                    }
                    items(state.visibleCases, key = { it.id }) { case -> CaseRow(case, onClick = { onOpenCase(case.id) }) }
                }
            }
        }
    }
}

@Composable
private fun CaseRow(case: ConsultationCase, onClick: () -> Unit) {
    CaseCard(case, onClick) {
        Text(
            // Setelah sampai, status kasus sudah menjelaskan pengirimannya.
            text = case.status.label() + if (case.syncState == SyncState.BERHASIL) "" else " · ${case.syncState.label()}",
            style = MaterialTheme.typography.titleMedium,
            color = if (case.status == CaseStatus.DIBALAS) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        MutedText(formatDateTime(case.createdAtEpochMs))
    }
}

@Composable
private fun Summary(state: CaseListUiState, onEvent: (CaseListEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (state.waitingCount == 0) "Semua kasus sudah dibalas" else "${state.waitingCount} kasus menunggu balasan",
            style = MaterialTheme.typography.headlineSmall,
        )
        FilterRow(
            options = ReplyFilter.entries,
            selected = state.filter,
            label = {
                when (it) {
                    ReplyFilter.MENUNGGU -> "Menunggu (${state.waitingCount})"
                    ReplyFilter.DIBALAS -> "Dibalas (${state.repliedCount})"
                }
            },
            onSelected = { onEvent(CaseListEvent.FilterChanged(it)) },
            allLabel = "Semua (${state.cases.size})",
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomePreview() {
    SiagaRujukTheme {
        HomeScreen(
            state = CaseListUiState(
                cases = listOf(
                    ConsultationCase(
                        id = "1",
                        alias = "Pasien A-01",
                        category = EmergencyCategory.STROKE,
                        complaint = "Wajah mencong",
                        triageLevel = TriageLevel.MERAH,
                        status = CaseStatus.ANTRE,
                        createdAtEpochMs = 0,
                    ),
                ),
                isLoading = false,
                network = NetworkCondition(NetworkStatus.ONLINE),
            ),
            onEvent = {},
            onNewCase = {},
            onOpenCase = {},
            onOpenSettings = {},
        )
    }
}
