package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.LogAction
import com.kukakang.siagarujuk.ui.components.EmptyMessage
import com.kukakang.siagarujuk.ui.components.SiagaCard
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.formatDateTime
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.components.style
import com.kukakang.siagarujuk.viewmodel.ActivityLogUiState

private fun LogAction.label(): String = when (this) {
    LogAction.MASUK -> "Masuk"
    LogAction.KELUAR -> "Keluar"
    LogAction.KASUS_DIBUAT -> "Membuat kasus"
    LogAction.BALASAN_DIKIRIM -> "Membalas kasus"
    LogAction.KASUS_DIARSIPKAN -> "Mengarsipkan kasus"
    LogAction.KASUS_DIPULIHKAN -> "Memulihkan kasus"
    LogAction.PENGGUNA_DITAMBAH -> "Menambah pengguna"
    LogAction.PENGGUNA_DIUBAH -> "Mengubah pengguna"
    LogAction.FASKES_DITAMBAH -> "Menambah faskes"
    LogAction.FASKES_DIUBAH -> "Mengubah faskes"
    LogAction.DATA_CONTOH_DIMUAT -> "Memuat data contoh"
    LogAction.DATA_UJI_DIHAPUS -> "Menghapus semua data uji"
}

@Composable
fun ActivityLogScreen(state: ActivityLogUiState, onBack: () -> Unit) {
    Scaffold(topBar = { SiagaTopBar("Log aktivitas", onBack) }) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag("log_list"),
        ) {
            if (!state.isLoading && state.rows.isEmpty()) item(key = "kosong") { EmptyMessage("Belum ada aktivitas") }
            items(state.rows, key = { it.log.id }) { row ->
                SiagaCard {
                    Text(row.log.action.label(), style = MaterialTheme.typography.titleMedium)
                    if (row.log.detail.isNotBlank()) Text(row.log.detail, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        listOfNotNull(row.actorName, row.log.actorId, formatDateTime(row.log.atEpochMs)).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
