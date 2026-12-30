package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.data.SampleData
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.ui.components.CaseCard
import com.kukakang.siagarujuk.ui.components.EmptyMessage
import com.kukakang.siagarujuk.ui.components.FilterRow
import com.kukakang.siagarujuk.ui.components.MutedText
import com.kukakang.siagarujuk.ui.components.NetworkIndicator
import com.kukakang.siagarujuk.ui.components.SectionTitle
import com.kukakang.siagarujuk.ui.components.SettingsAction
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.SimulationBanner
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.components.style
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.DoctorInboxEvent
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
    onEvent: (DoctorInboxEvent) -> Unit,
    onOpenCase: (caseId: String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    Scaffold(
        topBar = {
            SiagaTopBar("Kotak masuk") { SettingsAction(onOpenSettings) }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SimulationBanner()
            state.network?.let { NetworkIndicator(it, Modifier.padding(horizontal = 16.dp)) }
            if (state.isLoading) return@Column
            if (state.waiting.isEmpty() && state.replied.isEmpty()) {
                EmptyMessage("Belum ada kasus masuk")
                return@Column
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.testTag("inbox_list"),
            ) {
                item(key = "ringkasan") { Summary(state, onEvent) }
                if (state.visibleWaiting.isEmpty() && state.visibleReplied.isEmpty()) {
                    item(key = "kosong") { EmptyMessage("Tidak ada kasus yang cocok") }
                }
                items(state.visibleWaiting, key = { it.id }) { InboxRow(it, onClick = { onOpenCase(it.id) }) }
                if (state.visibleReplied.isNotEmpty()) {
                    item(key = "judul-dibalas") { SectionTitle("Sudah dibalas (${state.visibleReplied.size})") }
                    items(state.visibleReplied, key = { it.id }) { InboxRow(it, onClick = { onOpenCase(it.id) }) }
                }
            }
        }
    }
}

@Composable
private fun Summary(state: DoctorInboxUiState, onEvent: (DoctorInboxEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (state.waiting.isEmpty()) "Semua kasus sudah dibalas" else "${state.waiting.size} kasus menunggu balasan",
            style = MaterialTheme.typography.headlineSmall,
        )
        // Angka pada saringan hanya menghitung yang masih menunggu.
        FilterRow(
            options = TriageLevel.entries,
            selected = state.triage,
            label = { level -> "${level.style().label} (${state.waiting.count { it.case.triageLevel == level }})" },
            onSelected = { onEvent(DoctorInboxEvent.TriageChanged(it)) },
        )
    }
}

@Composable
private fun InboxRow(item: InboxItem, onClick: () -> Unit) {
    val case = item.case
    CaseCard(case, onClick, badge = { if (item.isNew) NewBadge() }) {
        if (case.complaint.isNotBlank()) {
            Text(case.complaint, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text(
            if (case.status == CaseStatus.DIBALAS) "Sudah dibalas" else "Menunggu ${formatWaiting(item.waitingMinutes)}",
            style = MaterialTheme.typography.titleMedium,
        )
        item.origin?.let { MutedText(it) }
    }
}

@Composable
private fun NewBadge() {
    Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
        Text("baru", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(4.dp))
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
            onEvent = {},
            onOpenCase = {},
            onOpenSettings = {},
        )
    }
}
