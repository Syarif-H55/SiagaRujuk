package com.kukakang.siagarujuk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.ui.theme.TriaseHijauBg
import com.kukakang.siagarujuk.ui.theme.TriaseHijauFg
import com.kukakang.siagarujuk.ui.theme.TriaseKuningBg
import com.kukakang.siagarujuk.ui.theme.TriaseKuningFg
import com.kukakang.siagarujuk.ui.theme.TriaseMerahBg
import com.kukakang.siagarujuk.ui.theme.TriaseMerahFg

/** Tampilan per level: warna + ikon + teks (tidak pernah warna saja). */
data class TriageStyle(
    val background: Color,
    val foreground: Color,
    val label: String,
    val glyph: String,
)

fun TriageLevel.style(): TriageStyle = when (this) {
    TriageLevel.MERAH -> TriageStyle(TriaseMerahBg, TriaseMerahFg, "SEGERA", "!!")
    TriageLevel.KUNING -> TriageStyle(TriaseKuningBg, TriaseKuningFg, "CEPAT", "!")
    TriageLevel.HIJAU -> TriageStyle(TriaseHijauBg, TriaseHijauFg, "STABIL", "✓")
}

/** Warna garis kartu; versi terang dipakai pada tema gelap agar tetap terlihat. */
@Composable
fun TriageLevel.accent(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) style().background else style().foreground

/** Ikon triase berbentuk lingkaran berisi simbol; punya contentDescription. */
@Composable
fun TriageIcon(level: TriageLevel, modifier: Modifier = Modifier, size: Int = 40) {
    val style = level.style()
    // Mengikuti lingkaran, bukan ukuran huruf perangkat, agar simbol tidak terpotong.
    val glyphSize = with(LocalDensity.current) { (size / 2).dp.toSp() }
    Box(
        modifier = modifier
            .size(size.dp)
            .semantics { contentDescription = "Ikon triase ${level.name} ${style.label}" },
        contentAlignment = Alignment.Center,
    ) {
        Surface(shape = CircleShape, color = style.foreground, modifier = Modifier.size(size.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = style.glyph,
                    color = style.background,
                    fontWeight = FontWeight.Bold,
                    fontSize = glyphSize,
                    lineHeight = glyphSize,
                )
            }
        }
    }
}

/**
 * Kartu triase hidup di atas formulir, tidak ikut tergulir sehingga dibuat ringkas. Lencana
 * "Data belum lengkap" muncul bila ada isian wajib kosong; level triase sendiri tidak diubah.
 */
@Composable
fun TriageCard(
    level: TriageLevel,
    isDataIncomplete: Boolean,
    modifier: Modifier = Modifier,
) {
    val style = level.style()
    Surface(
        color = style.background,
        contentColor = style.foreground,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("triage_card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            TriageIcon(level)
            // Turun baris sendiri pada ukuran huruf besar.
            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Column {
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.testTag("triage_label"),
                    )
                    Text("${level.name} · simulasi", style = MaterialTheme.typography.labelMedium)
                }
                // Penanda data, BUKAN bagian dari level triase.
                if (isDataIncomplete) IncompleteBadge(color = style.foreground)
            }
        }
    }
}

@Composable
private fun IncompleteBadge(color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White,
        contentColor = color,
        border = BorderStroke(1.dp, color),
        modifier = Modifier.testTag("incomplete_badge"),
    ) {
        Text(
            text = "Data belum lengkap",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

/** Chip triase kecil untuk daftar kasus. */
@Composable
fun TriageChip(level: TriageLevel, modifier: Modifier = Modifier) {
    val style = level.style()
    Surface(
        color = style.background,
        contentColor = style.foreground,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            TriageIcon(level, size = 20)
            Text(style.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}
