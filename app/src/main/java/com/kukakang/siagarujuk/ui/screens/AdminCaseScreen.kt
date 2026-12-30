package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.ui.components.CaseFindings
import com.kukakang.siagarujuk.ui.components.EmptyMessage
import com.kukakang.siagarujuk.ui.components.FilterRow
import com.kukakang.siagarujuk.ui.components.ReplyCard
import com.kukakang.siagarujuk.ui.components.SearchField
import com.kukakang.siagarujuk.ui.components.SiagaCard
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.TriageChip
import com.kukakang.siagarujuk.ui.components.formatDateTime
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.components.style
import com.kukakang.siagarujuk.viewmodel.AdminCaseEvent
import com.kukakang.siagarujuk.viewmodel.AdminCaseRow
import com.kukakang.siagarujuk.viewmodel.AdminCaseUiState
import com.kukakang.siagarujuk.viewmodel.CaseContent
import com.kukakang.siagarujuk.viewmodel.CaseFilter

@Composable
fun AdminCaseScreen(state: AdminCaseUiState, onEvent: (AdminCaseEvent) -> Unit, onBack: () -> Unit) {
    val filter = state.filter
    fun change(new: CaseFilter) = onEvent(AdminCaseEvent.FilterChanged(new))

    Scaffold(topBar = { SiagaTopBar("Kelola kasus", onBack) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = if (filter.showArchived) 1 else 0) {
                listOf(false to "Aktif", true to "Arsip").forEach { (archived, label) ->
                    Tab(
                        selected = filter.showArchived == archived,
                        onClick = { change(filter.copy(showArchived = archived)) },
                        text = { Text(label, style = MaterialTheme.typography.titleMedium) },
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).testTag("admin_case_list"),
            ) {
                item(key = "saringan") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SearchField(filter.query, { change(filter.copy(query = it)) }, "Cari alias pasien")
                        FilterRow(
                            TriageLevel.entries, filter.triage, { it.style().label },
                            { change(filter.copy(triage = it)) }, allLabel = "Semua triase",
                        )
                        FilterRow(
                            CaseStatus.entries.filter { it != CaseStatus.DRAFT }, filter.status, { it.label() },
                            { change(filter.copy(status = it)) }, allLabel = "Semua status",
                        )
                    }
                }
                if (!state.isLoading && state.rows.isEmpty()) {
                    item(key = "kosong") { EmptyMessage(if (filter.showArchived) "Arsip kosong" else "Tidak ada kasus yang cocok") }
                }
                items(state.rows, key = { it.case.id }) { row ->
                    AdminCaseCard(row, state.opened?.takeIf { it.caseId == row.case.id }, onEvent)
                }
            }
            state.message?.let {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AdminCaseCard(row: AdminCaseRow, opened: CaseContent?, onEvent: (AdminCaseEvent) -> Unit) {
    val case = row.case
    SiagaCard(accent = case.triageLevel.style().foreground) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TriageChip(case.triageLevel)
            Text(case.category.label(), style = MaterialTheme.typography.titleMedium)
        }
        Text(case.alias, style = MaterialTheme.typography.titleLarge)
        Text(
            "${case.status.label()} · ${formatDateTime(case.createdAtEpochMs)}",
            style = MaterialTheme.typography.bodyMedium,
        )
        val origin = if (case.createdBy == null) "Data contoh" else listOfNotNull(row.creatorName, row.faskesName).joinToString(" · ")
        Text(origin, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (opened != null) {
            HorizontalDivider()
            CaseFindings(case, opened.findings)
            opened.replies.forEach { ReplyCard(it) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onEvent(AdminCaseEvent.ContentToggled(case)) }) {
                Text(if (opened == null) "Lihat isi" else "Tutup isi")
            }
            if (row.canArchive) {
                TextButton(onClick = { onEvent(AdminCaseEvent.ArchiveChanged(case, !case.archived)) }) {
                    Text(if (case.archived) "Pulihkan" else "Arsipkan")
                }
            }
        }
    }
}
