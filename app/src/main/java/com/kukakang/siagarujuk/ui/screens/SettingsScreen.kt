package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.data.prefs.UserPrefs
import com.kukakang.siagarujuk.data.prefs.UserPrefsDataStore
import com.kukakang.siagarujuk.data.remote.NetworkMode
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.SettingsEvent
import com.kukakang.siagarujuk.viewmodel.SettingsUiState

private fun NetworkMode.label() = when (this) {
    NetworkMode.NORMAL -> "Normal"
    NetworkMode.LEMAH -> "Lemah"
    NetworkMode.OFFLINE -> "Offline"
}

private fun NetworkMode.description() = when (this) {
    NetworkMode.NORMAL -> "Pengiriman cepat dan selalu berhasil."
    NetworkMode.LEMAH -> "Pengiriman lambat dan sering gagal, terutama lampiran besar. Video call gagal."
    NetworkMode.OFFLINE -> "Tidak ada yang terkirim. Kasus menunggu di antrean."
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onChangeRole: () -> Unit,
    onBack: () -> Unit,
) {
    if (state.showDeleteConfirmation) DeleteDialog(onEvent)

    Scaffold(topBar = { SiagaTopBar("Pengaturan", onBack) }) { padding ->
        val prefs = state.prefs ?: return@Scaffold
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = prefs.dataSaver,
                        role = Role.Switch,
                        onValueChange = { onEvent(SettingsEvent.DataSaverChanged(it)) },
                    ),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mode hemat data", style = MaterialTheme.typography.titleMedium)
                    Text("Foto dan klip direkam lebih kecil.", style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = prefs.dataSaver, onCheckedChange = null)
            }

            ChoiceRow(
                title = "Batas durasi klip",
                options = (UserPrefsDataStore.MIN_CLIP_MINUTES..UserPrefsDataStore.MAX_CLIP_MINUTES).toList(),
                selected = prefs.clipLimitMinutes,
                label = { "$it menit" },
                onSelected = { onEvent(SettingsEvent.ClipLimitChanged(it)) },
            )
            ChoiceRow(
                title = "Simulasi jaringan",
                options = NetworkMode.entries,
                selected = prefs.networkMode,
                label = { it.label() },
                onSelected = { onEvent(SettingsEvent.NetworkModeChanged(it)) },
            )
            Text(prefs.networkMode.description(), style = MaterialTheme.typography.bodyMedium)

            SecondaryButton("Muat data contoh", { onEvent(SettingsEvent.LoadSamples) }, enabled = !state.isBusy)
            SecondaryButton("Hapus semua data uji", { onEvent(SettingsEvent.DeleteRequested) }, enabled = !state.isBusy)
            state.message?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            SecondaryButton("Ganti peran", onChangeRole)
        }
    }
}

@Composable
private fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelected: (T) -> Unit,
) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelected(option) },
                    label = { Text(label(option), style = MaterialTheme.typography.bodyLarge) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

@Composable
private fun DeleteDialog(onEvent: (SettingsEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(SettingsEvent.DeleteCancelled) },
        title = { Text("Hapus semua data uji?") },
        text = {
            Text(
                "Semua kasus, lampiran, dan balasan di perangkat ini dihapus, termasuk yang belum terkirim. " +
                    "Tindakan ini tidak bisa dibatalkan. Pengaturan tetap tersimpan.",
            )
        },
        confirmButton = {
            TextButton(onClick = { onEvent(SettingsEvent.DeleteConfirmed) }) {
                Text("Hapus", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(SettingsEvent.DeleteCancelled) }) { Text("Batal") }
        },
    )
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun SettingsPreview() {
    SiagaRujukTheme {
        SettingsScreen(
            state = SettingsUiState(prefs = UserPrefs(UserRole.PETUGAS, false, 2, true)),
            onEvent = {},
            onChangeRole = {},
            onBack = {},
        )
    }
}
