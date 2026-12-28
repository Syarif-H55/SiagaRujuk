package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme

@Composable
fun RoleSelectScreen(onRoleChosen: (UserRole) -> Unit) {
    Scaffold(topBar = { SiagaTopBar("Pilih peran") }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RoleCard(
                title = "Petugas Puskesmas",
                description = "Buat kasus gawat darurat dan kirim ke dokter rujukan.",
                onClick = { onRoleChosen(UserRole.PETUGAS) },
            )
            RoleCard(
                title = "Dokter Rujukan",
                description = "Terima kasus masuk dan kirim saran.",
                onClick = { onRoleChosen(UserRole.DOKTER) },
            )
            Text(
                text = "Data simulasi",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RoleCard(title: String, description: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(description, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RoleSelectPreview() {
    SiagaRujukTheme { RoleSelectScreen(onRoleChosen = {}) }
}
