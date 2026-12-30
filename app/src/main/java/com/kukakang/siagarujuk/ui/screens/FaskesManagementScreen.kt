package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.FaskesType
import com.kukakang.siagarujuk.ui.components.EmptyMessage
import com.kukakang.siagarujuk.ui.components.NeutralBadge
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.SiagaCard
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.components.style
import com.kukakang.siagarujuk.viewmodel.FaskesDraft
import com.kukakang.siagarujuk.viewmodel.FaskesManagementEvent
import com.kukakang.siagarujuk.viewmodel.FaskesManagementUiState

@Composable
fun FaskesManagementScreen(
    state: FaskesManagementUiState,
    onEvent: (FaskesManagementEvent) -> Unit,
    onBack: () -> Unit,
) {
    state.draft?.let { FaskesDialog(it, onEvent) }

    Scaffold(
        topBar = { SiagaTopBar("Faskes", onBack) },
        bottomBar = {
            Box(Modifier.navigationBarsPadding().padding(16.dp)) {
                PrimaryButton("Tambah faskes", { onEvent(FaskesManagementEvent.AddClicked) })
            }
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            if (!state.isLoading && state.rows.isEmpty()) item(key = "kosong") { EmptyMessage("Belum ada faskes") }
            items(state.rows, key = { it.faskes.id }) { row ->
                SiagaCard(onClick = { onEvent(FaskesManagementEvent.EditClicked(row.faskes)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(row.faskes.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (!row.faskes.active) NeutralBadge("Nonaktif")
                    }
                    Text("${row.faskes.type.label()} · ${row.userCount} akun", style = MaterialTheme.typography.bodyLarge)
                    if (row.faskes.address.isNotBlank()) {
                        Text(
                            row.faskes.address,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FaskesDialog(draft: FaskesDraft, onEvent: (FaskesManagementEvent) -> Unit) {
    fun change(new: FaskesDraft) = onEvent(FaskesManagementEvent.DraftChanged(new))
    val enabled = !draft.isSaving
    AlertDialog(
        onDismissRequest = { onEvent(FaskesManagementEvent.Dismissed) },
        title = { Text(if (draft.id == null) "Tambah faskes" else "Ubah faskes") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                LabeledField(
                    draft.name, { change(draft.copy(name = it)) }, "Nama faskes",
                    enabled = enabled, modifier = Modifier.testTag("faskes_name"),
                )
                RadioList(FaskesType.entries, draft.type, { it.label() }, enabled) { change(draft.copy(type = it)) }
                LabeledField(draft.address, { change(draft.copy(address = it)) }, "Alamat", enabled = enabled)
                SwitchRow("Aktif", draft.active, enabled) { change(draft.copy(active = it)) }
                draft.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(FaskesManagementEvent.SaveClicked) }, enabled = enabled) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(FaskesManagementEvent.Dismissed) }, enabled = enabled) { Text("Batal") }
        },
    )
}
