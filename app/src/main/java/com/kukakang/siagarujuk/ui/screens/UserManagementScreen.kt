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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.ui.components.EmptyMessage
import com.kukakang.siagarujuk.ui.components.FilterRow
import com.kukakang.siagarujuk.ui.components.NeutralBadge
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.SearchField
import com.kukakang.siagarujuk.ui.components.SiagaCard
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.components.style
import com.kukakang.siagarujuk.viewmodel.UserManagementEvent
import com.kukakang.siagarujuk.viewmodel.UserManagementUiState
import com.kukakang.siagarujuk.viewmodel.UserRow

@Composable
fun UserManagementScreen(
    state: UserManagementUiState,
    onEvent: (UserManagementEvent) -> Unit,
    onAdd: () -> Unit,
    onOpenUser: (userId: String) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = { SiagaTopBar("Pengguna", onBack) },
        bottomBar = { Box(Modifier.navigationBarsPadding().padding(16.dp)) { PrimaryButton("Tambah pengguna", onAdd) } },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag("user_list"),
        ) {
            item(key = "saringan") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchField(state.query, { onEvent(UserManagementEvent.QueryChanged(it)) }, "Cari nama atau ID")
                    FilterRow(
                        UserRole.entries, state.role, { it.label() },
                        { onEvent(UserManagementEvent.RoleChanged(it)) }, allLabel = "Semua peran",
                    )
                }
            }
            if (!state.isLoading && state.users.isEmpty()) item(key = "kosong") { EmptyMessage("Tidak ada pengguna yang cocok") }
            items(state.users, key = { it.user.id }) { row -> UserCard(row, onClick = { onOpenUser(row.user.id) }) }
        }
    }
}

@Composable
private fun UserCard(row: UserRow, onClick: () -> Unit) {
    SiagaCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(row.user.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (!row.user.active) NeutralBadge("Nonaktif")
        }
        Text("${row.user.role.label()} · ${row.user.id}", style = MaterialTheme.typography.bodyLarge)
        row.faskesName?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
