package com.kukakang.siagarujuk.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.ui.components.PrimaryButton
import com.kukakang.siagarujuk.ui.components.SectionTitle
import com.kukakang.siagarujuk.ui.components.SiagaTopBar
import com.kukakang.siagarujuk.ui.components.label
import com.kukakang.siagarujuk.ui.components.style
import com.kukakang.siagarujuk.viewmodel.UserFormEvent
import com.kukakang.siagarujuk.viewmodel.UserFormUiState
import com.kukakang.siagarujuk.viewmodel.requiredFaskesType

@Composable
fun UserFormScreen(
    state: UserFormUiState,
    onEvent: (UserFormEvent) -> Unit,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(state.isSaved) { if (state.isSaved) onSaved() }
    val enabled = !state.isSaving && !state.isLoading

    Scaffold(
        topBar = { SiagaTopBar(if (state.isNew) "Tambah pengguna" else "Ubah pengguna", onBack) },
        bottomBar = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.navigationBarsPadding().padding(16.dp),
            ) {
                // Isian yang salah bisa berada di luar layar.
                val notice = state.message ?: "Periksa isian yang ditandai merah".takeIf { state.hasErrors }
                notice?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
                }
                PrimaryButton(if (state.isSaving) "Menyimpan…" else "Simpan", { onEvent(UserFormEvent.Submit) }, enabled = enabled)
            }
        },
        modifier = Modifier.imePadding(),
    ) { padding ->
        if (state.isLoading) return@Scaffold
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            LabeledField(
                value = state.userId,
                onValueChange = { onEvent(UserFormEvent.UserIdChanged(it)) },
                label = "ID Pegawai (mis. PTG-002)",
                error = state.userIdError,
                hint = if (state.isNew) "Kode internal, bukan NIK. Tidak bisa diubah nanti." else "ID tidak bisa diubah.",
                enabled = enabled && state.isNew,
                keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                modifier = Modifier.testTag("user_id"),
            )
            LabeledField(
                value = state.name,
                onValueChange = { onEvent(UserFormEvent.NameChanged(it)) },
                label = "Nama",
                error = state.nameError,
                enabled = enabled,
                keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.testTag("user_name"),
            )

            SectionTitle("Peran")
            RadioList(UserRole.entries, state.role, { it.label() }, enabled) { onEvent(UserFormEvent.RoleChanged(it)) }

            if (state.role.requiredFaskesType != null) {
                SectionTitle("Faskes")
                if (state.faskesOptions.isEmpty()) Text("Belum ada faskes aktif yang cocok. Tambahkan di menu Faskes.")
                RadioList(
                    state.faskesOptions, state.faskesOptions.firstOrNull { it.id == state.faskesId },
                    { if (it.active) it.name else "${it.name} (nonaktif)" }, enabled,
                ) { onEvent(UserFormEvent.FaskesChanged(it.id)) }
                state.faskesError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }

            SectionTitle("Akses")
            LabeledField(
                value = state.password,
                onValueChange = { onEvent(UserFormEvent.PasswordChanged(it)) },
                label = if (state.isNew) "Password" else "Password baru",
                error = state.passwordError,
                hint = if (state.isNew) "Minimal 6 karakter." else "Kosongkan bila tidak diganti.",
                enabled = enabled,
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Password),
                isPassword = true,
                modifier = Modifier.testTag("user_password"),
            )
            SwitchRow("Akun aktif", state.active, enabled) { onEvent(UserFormEvent.ActiveChanged(it)) }
        }
    }
}

@Composable
internal fun LabeledField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    hint: String? = null,
    enabled: Boolean = true,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    isPassword: Boolean = false,
) {
    val support = error ?: hint
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = support?.let { { Text(it) } },
        isError = error != null,
        enabled = enabled,
        singleLine = true,
        keyboardOptions = keyboard,
        visualTransformation = if (isPassword) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun <T> RadioList(options: List<T>, selected: T?, label: (T) -> String, enabled: Boolean, onSelected: (T) -> Unit) {
    Column(modifier = Modifier.selectableGroup()) {
        options.forEach { option ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(option == selected, enabled = enabled, role = Role.RadioButton, onClick = { onSelected(option) }),
            ) {
                RadioButton(selected = option == selected, onClick = null, enabled = enabled)
                Text(label(option), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
internal fun SwitchRow(text: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
