package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.ui.components.NetworkIndicator
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.SimulationBanner
import com.kukakang.siagarujuk.ui.components.TriageChip
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.CaseListUiState

@Composable
fun HomeScreen(
    state: CaseListUiState,
    onNewCase: () -> Unit,
    onOpenCase: (caseId: String) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            SiagaTopBar("Kasus", onBack) {
                TextButton(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Pengaturan")
                }
            }
        },
        bottomBar = {
            Box(modifier = Modifier.padding(16.dp)) {
                PrimaryButton(text = "Kasus Baru", onClick = onNewCase)
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SimulationBanner()
            state.network?.let { NetworkIndicator(it) }
            if (!state.isLoading && state.cases.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada kasus", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.testTag("case_list"),
                ) {
                    items(state.cases, key = { it.id }) { case -> CaseRow(case, onClick = { onOpenCase(case.id) }) }
                }
            }
        }
    }
}

@Composable
private fun CaseRow(case: ConsultationCase, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TriageChip(case.triageLevel)
                Text(case.category.label(), style = MaterialTheme.typography.titleMedium)
            }
            Text(case.alias, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "Status: ${case.status.label()} · ${case.syncState.label()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
            onNewCase = {},
            onOpenCase = {},
            onOpenSettings = {},
            onBack = {},
        )
    }
}
