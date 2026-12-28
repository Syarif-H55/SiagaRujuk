package com.kukakang.siagarujuk.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.DoctorReply

fun DoctorDecision.label(): String = when (this) {
    DoctorDecision.RUJUK -> "Rujuk"
    DoctorDecision.OBSERVASI -> "Observasi di puskesmas"
    DoctorDecision.PERLU_DATA_TAMBAHAN -> "Perlu data tambahan"
}

@Composable
fun CaseHeader(case: ConsultationCase) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TriageChip(case.triageLevel)
            Text(case.category.label(), style = MaterialTheme.typography.titleMedium)
        }
        Text(case.alias, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
fun CaseFindings(case: ConsultationCase, findings: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Ringkasan")
        Text(case.complaint.ifBlank { "Keluhan belum diisi" }, style = MaterialTheme.typography.bodyLarge)
        findings.forEach { (label, value) ->
            Text("$label: $value", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun ReplyCard(reply: DoctorReply) {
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
            Text(reply.decision.label(), style = MaterialTheme.typography.titleMedium)
            if (reply.advice.isNotBlank()) Text(reply.advice, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
