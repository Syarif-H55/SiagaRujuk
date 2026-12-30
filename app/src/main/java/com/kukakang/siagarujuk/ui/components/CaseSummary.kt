package com.kukakang.siagarujuk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.R
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel

fun DoctorDecision.label(): String = when (this) {
    DoctorDecision.RUJUK -> "Rujuk"
    DoctorDecision.OBSERVASI -> "Observasi di puskesmas"
    DoctorDecision.PERLU_DATA_TAMBAHAN -> "Perlu data tambahan"
}

/** Chip triase, ikon, dan nama kategori. */
@Composable
fun CaseTags(case: ConsultationCase, trailing: @Composable () -> Unit = {}) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        TriageChip(case.triageLevel)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(painterResource(case.category.icon()), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(case.category.label(), style = MaterialTheme.typography.titleMedium)
        }
        trailing()
    }
}

/** Kartu kasus untuk daftar petugas dan dokter; MERAH bergaris tepi tebal. */
@Composable
fun CaseCard(
    case: ConsultationCase,
    onClick: () -> Unit,
    badge: @Composable () -> Unit = {},
    details: @Composable ColumnScope.() -> Unit,
) {
    SiagaCard(
        onClick = onClick,
        accent = case.triageLevel.accent(),
        emphasized = case.triageLevel == TriageLevel.MERAH && case.status != CaseStatus.DIBALAS,
    ) {
        CaseTags(case, badge)
        Text(case.alias, style = MaterialTheme.typography.titleLarge)
        details()
    }
}

@Composable
fun MutedText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Kepala detail kasus; [origin] = petugas dan faskes asal. */
@Composable
fun CaseHeader(case: ConsultationCase, origin: String) {
    SiagaCard(accent = case.triageLevel.accent()) {
        CaseTags(case)
        Text(case.alias, style = MaterialTheme.typography.headlineSmall)
        MutedText("$origin\n${formatDateTime(case.createdAtEpochMs)}")
    }
}

private val TIMELINE = listOf(CaseStatus.ANTRE, CaseStatus.TERKIRIM, CaseStatus.DIBACA, CaseStatus.DIBALAS)

/** Linimasa Antre → Terkirim → Dibaca → Dibalas; tegak agar tetap terbaca pada huruf besar. */
@Composable
fun StatusTimeline(case: ConsultationCase) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.testTag("status_timeline")) {
        TIMELINE.forEachIndexed { index, step ->
            val reached = step <= case.status
            val current = step == case.status
            // Selama belum sampai, jelaskan keadaan pengirimannya.
            val note = if (current && case.syncState != SyncState.BERHASIL) " · ${case.syncState.label()}" else ""
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .clearAndSetSemantics {
                        contentDescription = step.label() + note + if (reached) ", selesai" else ", belum"
                    },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (reached) colors.primary else Color.Transparent,
                        contentColor = colors.onPrimary,
                        border = if (reached) null else BorderStroke(2.dp, colors.outline),
                        modifier = Modifier.size(24.dp),
                    ) {
                        if (reached) {
                            Icon(painterResource(R.drawable.ic_check), null, modifier = Modifier.padding(4.dp))
                        }
                    }
                    if (index < TIMELINE.lastIndex) {
                        val passed = step < case.status
                        Box(
                            Modifier
                                .width(2.dp)
                                .weight(1f)
                                .background(if (passed) colors.primary else colors.outlineVariant),
                        )
                    }
                }
                Text(
                    step.label() + note,
                    style = if (current) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                    color = if (reached) colors.onSurface else colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = if (index < TIMELINE.lastIndex) 12.dp else 0.dp),
                )
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
fun CaseFindings(case: ConsultationCase, findings: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(case.complaint.ifBlank { "Keluhan belum diisi" }, style = MaterialTheme.typography.bodyLarge)
        findings.forEach { (label, value) ->
            HorizontalDivider()
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.semantics(mergeDescendants = true) {},
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(2f),
                )
                Text(
                    value,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun ReplyCard(reply: DoctorReply, author: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doctor_reply"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Balasan dokter", style = MaterialTheme.typography.labelLarge)
            Text(reply.decision.label(), style = MaterialTheme.typography.titleLarge)
            if (reply.advice.isNotBlank()) Text(reply.advice, style = MaterialTheme.typography.bodyLarge)
            Text("$author · ${formatDateTime(reply.createdAtEpochMs)}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
