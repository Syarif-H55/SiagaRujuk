package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.R
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.ui.components.CircleIcon
import com.kukakang.siagarujuk.ui.components.MutedText
import com.kukakang.siagarujuk.ui.components.SiagaCard
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.icon
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme

@Composable
fun CategorySelectScreen(
    onCategorySelected: (EmergencyCategory) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(topBar = { SiagaTopBar("Pilih kategori", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EmergencyCategory.entries.forEach { category ->
                SiagaCard(onClick = { onCategorySelected(category) }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.heightIn(min = 64.dp),
                    ) {
                        CircleIcon(category.icon())
                        Column(modifier = Modifier.weight(1f)) {
                            Text(category.label(), style = MaterialTheme.typography.titleLarge)
                            MutedText(category.hint())
                        }
                        Icon(painterResource(R.drawable.ic_chevron), contentDescription = null)
                    }
                }
            }
        }
    }
}

private fun EmergencyCategory.hint() = when (this) {
    EmergencyCategory.STROKE -> "Wajah mencong, lengan lemah, bicara pelo"
    EmergencyCategory.NYERI_DADA -> "Nyeri atau tertekan di dada, sesak napas"
    EmergencyCategory.TRAUMA -> "Kecelakaan, jatuh, perdarahan, patah tulang"
    EmergencyCategory.IBU_BAYI -> "Kehamilan, persalinan, bayi baru lahir"
}

@Preview(showBackground = true)
@Composable
private fun CategorySelectPreview() {
    SiagaRujukTheme { CategorySelectScreen(onCategorySelected = {}, onBack = {}) }
}
