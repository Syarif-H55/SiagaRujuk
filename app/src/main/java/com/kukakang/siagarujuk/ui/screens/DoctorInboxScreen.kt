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
import androidx.compose.material3.Badge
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
import com.kukakang.siagarujuk.data.SampleData
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.ui.components.NetworkIndicator
import com.kukakang.siagarujuk.ui.components.SectionTitle
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.SimulationBanner
import com.kukakang.siagarujuk.ui.components.TriageChip
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.DoctorInboxUiState
import com.kukakang.siagarujuk.viewmodel.InboxItem

/** Mis. "5 menit", "2 jam 10 menit", "3 hari". */
internal fun formatWaiting(minutes: Long): String = when {
    minutes < 1 -> "kurang dari 1 menit"
    minutes < 60 -> "$minutes menit"
    minutes < 24 * 60 -> "${minutes / 60} jam" + if (minutes % 60 > 0) " ${minutes % 60} menit" else ""
    else -> "${minutes / (24 * 60)} hari"
}

@Composable
fun DoctorInboxScreen(
    state: DoctorInboxUiState,
    onOpenCase: (caseId: String) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            SiagaTopBar("Kotak masuk", onBack) {
                TextButton(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Pengaturan")
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SimulationBanner()
            state.network?.let { NetworkIndicator(it) }
            if (state.isLoading) return@Column
            if (state.waiting.isEmpty() && state.replied.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada kasus masuk", style = MaterialTheme.typography.titleMedium)
                }
                return@Column
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.testTag("inbox_list"),
            ) {
                item(key = "judul-menunggu") { SectionTitle("Menunggu balasan (${state.waiting.size})") }
                items(state.waiting, key = { it.id }) { InboxRow(it, onClick = { onOpenCase(it.id) }) }
                if (state.replied.isNotEmpty()) {
                    item(key = "judul-dibalas") { SectionTitle("Sudah dibalas (${state.replied.size})") }
                    items(state.replied, key = { it.id }) { InboxRow(it, onClick = { onOpenCase(it.id) }) }
                }
            }
        }
    }
}

@Composable
private fun InboxRow(item: InboxItem, onClick: () -> Unit) {
    val case = item.case
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TriageChip(case.triageLevel)
                Text(
                    case.category.label(),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (item.isNew) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text("baru", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(4.dp))
                    }
                }
            }
            Text(case.alias, style = MaterialTheme.typography.bodyLarge)
            if (case.complaint.isNotBlank()) {
                Text(case.complaint, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            }
            Text(
                if (case.status == CaseStatus.DIBALAS) {
                    "Sudah dibalas"
                } else {
                    "Menunggu ${formatWaiting(item.waitingMinutes)}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DoctorInboxPreview() {
    SiagaRujukTheme {
        DoctorInboxScreen(
            state = DoctorInboxUiState(
                isLoading = false,
                waiting = SampleData.cases(0).take(3).map { InboxItem(it.case.copy(status = CaseStatus.TERKIRIM), 5) },
            ),
            onOpenCase = {},
            onOpenSettings = {},
            onBack = {},
        )
    }
}
