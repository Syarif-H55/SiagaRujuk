package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.ui.components.BottomActions
import com.kukakang.siagarujuk.ui.components.MutedText
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.SectionCard
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.TriageCard
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.CaseFormEvent
import com.kukakang.siagarujuk.viewmodel.CaseFormFields
import com.kukakang.siagarujuk.viewmodel.CaseFormUiState
import com.kukakang.siagarujuk.viewmodel.FieldKind
import com.kukakang.siagarujuk.viewmodel.FormField
import com.kukakang.siagarujuk.viewmodel.FormSection

/**
 * Formulir kasus baru. Stateless: seluruh state dari [CaseFormUiState], aksi lewat [onEvent].
 * Kartu triase di atas diperbarui setiap kali isian berubah.
 */
@Composable
fun CaseFormScreen(
    state: CaseFormUiState,
    onEvent: (CaseFormEvent) -> Unit,
    onSaved: (caseId: String) -> Unit,
    onBack: () -> Unit,
) {
    val savedId = state.savedCaseId
    LaunchedEffect(savedId) {
        if (savedId != null) onSaved(savedId)
    }

    Scaffold(
        topBar = { SiagaTopBar("Kasus ${state.category.label()}", onBack) },
        bottomBar = {
            BottomActions {
                // Isian yang salah bisa berada di luar layar.
                val notice = state.saveError ?: "Periksa isian yang ditandai merah".takeIf { state.hasBlockingErrors }
                notice?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
                }
                PrimaryButton(
                    text = if (state.isSaving) "Menyimpan…" else "Simpan & Kirim",
                    onClick = { onEvent(CaseFormEvent.Submit) },
                    enabled = !state.isSaving,
                    modifier = Modifier.testTag("submit_button"),
                )
            }
        },
        modifier = Modifier.imePadding(),
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Di luar area gulir agar level triase selalu terlihat saat mengisi.
            TriageCard(
                level = state.triageLevel,
                isDataIncomplete = state.isDataIncomplete,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
            FormBody(state, onEvent)
        }
    }
}

@Composable
private fun FormBody(state: CaseFormUiState, onEvent: (CaseFormEvent) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MutedText("Prototipe simulasi, bukan pengganti penilaian klinis dan SPGDT/119")
        if (state.isDataIncomplete) {
            Text(
                "Belum diisi: " + state.missingFieldLabels.joinToString(", "),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        FormSection.entries.forEach { section ->
            SectionCard(section.title()) {
                if (section == FormSection.PASIEN) PatientInputs(state, onEvent)
                state.fields.filter { it.section == section }.forEach { field ->
                    FormFieldInput(
                        field = field,
                        value = state.values[field.key],
                        error = state.fieldErrors[field.key],
                        onValueChange = { onEvent(CaseFormEvent.FieldChanged(field.key, it)) },
                    )
                }
                if (section == FormSection.TANDA_VITAL) VitalErrors(state.vitalErrors)
            }
        }
    }
}

private fun FormSection.title() = when (this) {
    FormSection.PASIEN -> "Pasien"
    FormSection.TANDA_VITAL -> "Tanda vital"
    FormSection.GEJALA -> "Gejala"
}

@Composable
private fun PatientInputs(state: CaseFormUiState, onEvent: (CaseFormEvent) -> Unit) {
    OutlinedTextField(
        value = state.alias,
        onValueChange = { onEvent(CaseFormEvent.AliasChanged(it)) },
        label = { Text("Alias pasien (mis. Pasien A-01)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("field_alias"),
    )
    OutlinedTextField(
        value = state.complaint,
        onValueChange = { onEvent(CaseFormEvent.ComplaintChanged(it)) },
        label = { Text("Keluhan utama") },
        modifier = Modifier.fillMaxWidth().testTag("field_complaint"),
    )
}

@Composable
private fun VitalErrors(errors: List<String>) {
    if (errors.isEmpty()) return
    Column(modifier = Modifier.testTag("vital_errors")) {
        Text(
            "Periksa isian berikut sebelum menyimpan:",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.titleSmall,
        )
        errors.forEach {
            Text("• $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormFieldInput(
    field: FormField,
    value: String?,
    error: String?,
    onValueChange: (String?) -> Unit,
) {
    val tag = Modifier.testTag("field_${field.key}")
    when (field.kind) {
        FieldKind.INTEGER, FieldKind.DECIMAL, FieldKind.TIME_OF_DAY -> OutlinedTextField(
            value = value.orEmpty(),
            onValueChange = { onValueChange(it) },
            label = { Text(field.label) },
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(
                keyboardType = when (field.kind) {
                    FieldKind.INTEGER -> KeyboardType.Number
                    FieldKind.DECIMAL -> KeyboardType.Decimal
                    else -> KeyboardType.Text
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(tag),
        )

        FieldKind.CHECKBOX -> {
            val checked = value.toBoolean()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = checked,
                        role = Role.Checkbox,
                        onValueChange = { onValueChange(it.toString()) },
                    )
                    .then(tag),
            ) {
                Checkbox(checked = checked, onCheckedChange = null)
                Text(field.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp))
            }
        }

        FieldKind.CHOICE -> Column(modifier = tag) {
            Text(field.label, style = MaterialTheme.typography.bodyLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                field.options.forEach { option ->
                    FilterChip(
                        selected = value == option.value,
                        onClick = { onValueChange(option.value) },
                        label = { Text(option.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun CaseFormPreview() {
    SiagaRujukTheme {
        CaseFormScreen(
            state = CaseFormUiState(
                category = EmergencyCategory.STROKE,
                fields = CaseFormFields.forCategory(EmergencyCategory.STROKE),
                values = CaseFormFields.initialValues(EmergencyCategory.STROKE),
                missingFieldLabels = listOf("Jam terakhir terlihat normal"),
            ),
            onEvent = {},
            onSaved = {},
            onBack = {},
        )
    }
}
