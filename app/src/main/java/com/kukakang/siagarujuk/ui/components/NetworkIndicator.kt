package com.kukakang.siagarujuk.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.NetworkStatus

fun NetworkStatus.label(): String = when (this) {
    NetworkStatus.ONLINE -> "Online"
    NetworkStatus.LEMAH -> "Sinyal lemah"
    NetworkStatus.OFFLINE -> "Offline"
}

/** Status jaringan: ikon batang sinyal + teks. Warna netral agar tidak tertukar dengan triase. */
@Composable
fun NetworkIndicator(condition: NetworkCondition, modifier: Modifier = Modifier) {
    val status = condition.status
    val color = MaterialTheme.colorScheme.onSurface
    val filledBars = when (status) {
        NetworkStatus.ONLINE -> 3
        NetworkStatus.LEMAH -> 1
        NetworkStatus.OFFLINE -> 0
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("network_status"),
    ) {
        Canvas(Modifier.size(20.dp).semantics { contentDescription = "Ikon jaringan" }) {
            val barWidth = size.width / 4
            repeat(3) { i ->
                val height = size.height * (i + 1) / 3
                drawRect(
                    color = if (i < filledBars) color else color.copy(alpha = 0.25f),
                    topLeft = Offset(i * barWidth * 1.5f, size.height - height),
                    size = Size(barWidth, height),
                )
            }
            if (status == NetworkStatus.OFFLINE) {
                drawLine(color, Offset.Zero, Offset(size.width, size.height), strokeWidth = 2.dp.toPx())
            }
        }
        val source = if (condition.simulated) " (simulasi)" else ""
        Text("Jaringan: ${status.label()}$source", style = MaterialTheme.typography.bodyMedium, color = color)
    }
}
