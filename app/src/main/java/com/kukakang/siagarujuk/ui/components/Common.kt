package com.kukakang.siagarujuk.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.R
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.FaskesType
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.UserRole
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun EmergencyCategory.label(): String = when (this) {
    EmergencyCategory.STROKE -> "Stroke"
    EmergencyCategory.NYERI_DADA -> "Nyeri Dada"
    EmergencyCategory.TRAUMA -> "Trauma"
    EmergencyCategory.IBU_BAYI -> "Ibu & Bayi"
}

@DrawableRes
fun EmergencyCategory.icon(): Int = when (this) {
    EmergencyCategory.STROKE -> R.drawable.ic_stroke
    EmergencyCategory.NYERI_DADA -> R.drawable.ic_heart
    EmergencyCategory.TRAUMA -> R.drawable.ic_trauma
    EmergencyCategory.IBU_BAYI -> R.drawable.ic_maternal
}

fun CaseStatus.label(): String = when (this) {
    CaseStatus.DRAFT -> "Draf"
    CaseStatus.ANTRE -> "Antre"
    CaseStatus.TERKIRIM -> "Terkirim"
    CaseStatus.DIBACA -> "Dibaca"
    CaseStatus.DIBALAS -> "Dibalas"
}

fun SyncState.label(): String = when (this) {
    SyncState.MENUNGGU -> "Menunggu dikirim"
    SyncState.MENGIRIM -> "Mengirim…"
    SyncState.BERHASIL -> "Berhasil terkirim"
    SyncState.GAGAL -> "Gagal, akan dicoba lagi"
}

fun UserRole.label(): String = when (this) {
    UserRole.PETUGAS -> "Petugas"
    UserRole.DOKTER -> "Dokter"
    UserRole.ADMIN -> "Admin"
}

fun FaskesType.label(): String = when (this) {
    FaskesType.PUSKESMAS -> "Puskesmas"
    FaskesType.RUMAH_SAKIT -> "Rumah sakit"
}

/** Mis. "30 Des 2026, 14.05" menurut zona waktu perangkat. */
fun formatDateTime(epochMs: Long): String = DATE_TIME.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))

private val DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID"))

/** Banner tetap: data simulasi. */
@Composable
fun SimulationBanner(
    modifier: Modifier = Modifier,
    text: String = "Prototipe simulasi — data bukan pasien nyata",
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** Tombol utama: tinggi minimal 56dp (UI_AND_SEED: tombol besar). */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

/** App bar standar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiagaTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        actions = actions,
        navigationIcon = {
            if (onBack != null) {
                ActionIcon(R.drawable.ic_back, "Kembali", onBack)
            }
        },
    )
}
