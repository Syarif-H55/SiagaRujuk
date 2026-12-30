package com.kukakang.siagarujuk.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.R
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.ui.components.SecondaryButton
import com.kukakang.siagarujuk.ui.components.SectionTitle
import com.kukakang.siagarujuk.ui.components.SettingsAction
import com.kukakang.siagarujuk.ui.components.SiagaCard
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.SimulationBanner
import com.kukakang.siagarujuk.ui.components.TriageIcon
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.components.style
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.AdminDashboardEvent
import com.kukakang.siagarujuk.viewmodel.AdminDashboardUiState

/** Tujuan menu dari dasbor. */
class AdminMenu(
    val onUsers: () -> Unit,
    val onFaskes: () -> Unit,
    val onCases: () -> Unit,
    val onLogs: () -> Unit,
)

@Composable
fun AdminDashboardScreen(
    state: AdminDashboardUiState,
    onEvent: (AdminDashboardEvent) -> Unit,
    menu: AdminMenu,
    onOpenSettings: () -> Unit,
) {
    if (state.showDeleteConfirmation) DeleteDialog(onEvent)

    Scaffold(topBar = { SiagaTopBar("Dasbor admin") { SettingsAction(onOpenSettings) } }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SimulationBanner()
            if (state.isLoading) return@Column
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            ) {
                Text("${state.total} kasus aktif", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${state.archived} kasus di arsip",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(IntrinsicSize.Min),
                ) {
                    TriageLevel.entries.forEach { level ->
                        TriageTile(level, state.byTriage[level] ?: 0, Modifier.weight(1f).fillMaxHeight())
                    }
                }

                SectionTitle("Kelola")
                MenuCard(R.drawable.ic_people, "Pengguna", "Akun petugas, dokter, dan admin", menu.onUsers)
                MenuCard(R.drawable.ic_hospital, "Faskes", "Puskesmas dan rumah sakit rujukan", menu.onFaskes)
                MenuCard(R.drawable.ic_folder, "Kasus", "Cari, saring, dan arsipkan", menu.onCases)
                MenuCard(R.drawable.ic_history, "Log aktivitas", "Siapa melakukan apa dan kapan", menu.onLogs)

                CountCard("Kasus per kategori", EmergencyCategory.entries.map { it.label() to (state.byCategory[it] ?: 0) })
                CountCard(
                    "Kasus per status",
                    CaseStatus.entries.filter { it != CaseStatus.DRAFT }.map { it.label() to (state.byStatus[it] ?: 0) },
                )

                SectionTitle("Data uji")
                state.message?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                SecondaryButton("Muat data contoh", { onEvent(AdminDashboardEvent.LoadSamples) }, !state.isBusy)
                SecondaryButton("Hapus semua data uji", { onEvent(AdminDashboardEvent.DeleteRequested) }, !state.isBusy)
            }
        }
    }
}

@Composable
private fun TriageTile(level: TriageLevel, count: Int, modifier: Modifier) {
    val style = level.style()
    Surface(
        color = style.background,
        contentColor = style.foreground,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.clearAndSetSemantics { contentDescription = "Triase ${level.name} ${style.label}: $count kasus" },
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TriageIcon(level, size = 24)
            Text("$count", style = MaterialTheme.typography.headlineMedium)
            Text(style.label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun MenuCard(@DrawableRes icon: Int, title: String, description: String, onClick: () -> Unit) {
    SiagaCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(painterResource(R.drawable.ic_chevron), contentDescription = null)
        }
    }
}

/** Batang satu warna berdasar nol; angkanya selalu tertulis, jadi warna tidak membawa makna sendiri. */
@Composable
private fun CountCard(title: String, rows: List<Pair<String, Int>>) {
    val max = rows.maxOf { it.second }.coerceAtLeast(1)
    SiagaCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        rows.forEach { (label, count) ->
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics { contentDescription = "$label: $count" },
            ) {
                Row {
                    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text("$count", style = MaterialTheme.typography.titleSmall)
                }
                Box(
                    Modifier
                        .fillMaxWidth(count.toFloat() / max)
                        .height(8.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun DeleteDialog(onEvent: (AdminDashboardEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(AdminDashboardEvent.DeleteCancelled) },
        title = { Text("Hapus semua data uji?") },
        text = {
            Text(
                "Semua kasus, lampiran, dan balasan di perangkat ini dihapus, termasuk arsip dan yang belum terkirim. " +
                    "Tindakan ini tidak bisa dibatalkan. Akun, faskes, dan log tetap tersimpan.",
            )
        },
        confirmButton = {
            TextButton(onClick = { onEvent(AdminDashboardEvent.DeleteConfirmed) }) {
                Text("Hapus", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(AdminDashboardEvent.DeleteCancelled) }) { Text("Batal") }
        },
    )
}

@Preview(showBackground = true, heightDp = 1300)
@Composable
private fun AdminDashboardPreview() {
    SiagaRujukTheme {
        AdminDashboardScreen(
            state = AdminDashboardUiState(
                isLoading = false,
                total = 10,
                byTriage = mapOf(TriageLevel.MERAH to 4, TriageLevel.KUNING to 4, TriageLevel.HIJAU to 2),
                byCategory = mapOf(EmergencyCategory.STROKE to 2, EmergencyCategory.TRAUMA to 3),
                byStatus = mapOf(CaseStatus.TERKIRIM to 7, CaseStatus.DIBALAS to 3),
            ),
            onEvent = {},
            menu = AdminMenu({}, {}, {}, {}),
            onOpenSettings = {},
        )
    }
}
