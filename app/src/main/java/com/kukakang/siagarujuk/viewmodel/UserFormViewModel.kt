package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.Faskes
import com.kukakang.siagarujuk.domain.model.FaskesType
import com.kukakang.siagarujuk.domain.model.LogAction
import com.kukakang.siagarujuk.domain.model.UserAccount
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import com.kukakang.siagarujuk.domain.usecase.normalizeUserId
import com.kukakang.siagarujuk.util.PasswordHasher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Faskes yang wajib untuk peran ini; null = tidak terhubung ke faskes. */
val UserRole.requiredFaskesType: FaskesType?
    get() = when (this) {
        UserRole.PETUGAS -> FaskesType.PUSKESMAS
        UserRole.DOKTER -> FaskesType.RUMAH_SAKIT
        UserRole.ADMIN -> null
    }

data class UserFormUiState(
    val isNew: Boolean,
    val isLoading: Boolean = !isNew,
    val userId: String = "",
    val name: String = "",
    val role: UserRole = UserRole.PETUGAS,
    val faskesId: String? = null,
    /** Kosong saat mengubah akun = password lama dipertahankan. */
    val password: String = "",
    val active: Boolean = true,
    val allFaskes: List<Faskes> = emptyList(),
    val userIdError: String? = null,
    val nameError: String? = null,
    val faskesError: String? = null,
    val passwordError: String? = null,
    val message: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
) {
    /** Faskes aktif yang cocok dengan peran, ditambah pilihan sekarang walau sudah nonaktif. */
    val faskesOptions: List<Faskes>
        get() = allFaskes.filter { it.type == role.requiredFaskesType && (it.active || it.id == faskesId) }

    val hasErrors: Boolean get() = listOfNotNull(userIdError, nameError, faskesError, passwordError).isNotEmpty()
}

sealed interface UserFormEvent {
    data class UserIdChanged(val value: String) : UserFormEvent
    data class NameChanged(val value: String) : UserFormEvent
    data class RoleChanged(val role: UserRole) : UserFormEvent
    data class FaskesChanged(val faskesId: String) : UserFormEvent
    data class PasswordChanged(val value: String) : UserFormEvent
    data class ActiveChanged(val active: Boolean) : UserFormEvent
    data object Submit : UserFormEvent
}

/** Tambah ([userId] null) atau ubah pengguna. */
class UserFormViewModel(
    private val userId: String?,
    private val accounts: AccountRepository,
    private val hasher: PasswordHasher,
    private val log: suspend (LogAction, detail: String) -> Unit,
    private val now: () -> Long = System::currentTimeMillis,
    private val hashDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(UserFormUiState(isNew = userId == null))
    val uiState: StateFlow<UserFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val faskes = accounts.observeFaskes().first()
            val user = userId?.let { accounts.getUser(it) }
            _uiState.update { state ->
                when {
                    state.isNew -> state.copy(allFaskes = faskes)
                    user == null -> state.copy(message = "Pengguna tidak ditemukan")
                    else -> state.copy(
                        isLoading = false,
                        userId = user.id,
                        name = user.name,
                        role = user.role,
                        faskesId = user.faskesId,
                        active = user.active,
                        allFaskes = faskes,
                    )
                }
            }
        }
    }

    fun onEvent(event: UserFormEvent) {
        val state = _uiState.value
        if (state.isLoading || state.isSaving || state.isSaved) return
        when (event) {
            // ID menjadi kunci riwayat kasus dan log, jadi tidak bisa diubah setelah dibuat.
            is UserFormEvent.UserIdChanged ->
                if (state.isNew) _uiState.update { it.copy(userId = event.value, userIdError = null) }
            is UserFormEvent.NameChanged -> _uiState.update { it.copy(name = event.value, nameError = null) }
            is UserFormEvent.RoleChanged -> if (state.role != event.role) {
                _uiState.update { it.copy(role = event.role, faskesId = null, faskesError = null, message = null) }
            }
            is UserFormEvent.FaskesChanged ->
                _uiState.update { it.copy(faskesId = event.faskesId, faskesError = null) }
            is UserFormEvent.PasswordChanged ->
                _uiState.update { it.copy(password = event.value, passwordError = null) }
            is UserFormEvent.ActiveChanged -> _uiState.update { it.copy(active = event.active, message = null) }
            UserFormEvent.Submit -> submit()
        }
    }

    private fun validate(state: UserFormUiState): UserFormUiState = state.copy(
        userIdError = if (!state.isNew || ID_PATTERN.matches(normalizeUserId(state.userId))) {
            null
        } else {
            "3–20 karakter: huruf, angka, atau tanda hubung"
        },
        nameError = if (state.name.isBlank()) "Nama wajib diisi" else null,
        faskesError = if (state.role.requiredFaskesType != null && state.faskesOptions.none { it.id == state.faskesId }) {
            "Pilih faskes"
        } else {
            null
        },
        passwordError = if ((state.isNew || state.password.isNotEmpty()) && state.password.length < MIN_PASSWORD) {
            "Minimal $MIN_PASSWORD karakter"
        } else {
            null
        },
        message = null,
    )

    private fun submit() {
        val state = validate(_uiState.value)
        _uiState.value = state
        if (state.hasErrors) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = try {
                save(state)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.copy(message = "Gagal menyimpan, silakan coba lagi")
            }
            _uiState.value = result.copy(isSaving = false)
        }
    }

    private suspend fun save(state: UserFormUiState): UserFormUiState {
        val user = UserAccount(
            id = normalizeUserId(state.userId),
            name = state.name.trim(),
            role = state.role,
            faskesId = state.faskesId.takeIf { state.role.requiredFaskesType != null },
            active = state.active,
            createdAtEpochMs = now(),
        )
        val password = state.password.takeIf { it.isNotEmpty() }
            ?.let { withContext(hashDispatcher) { hasher.hash(it) } }
        if (state.isNew) {
            // Password akun baru selalu ada karena sudah lolos validate().
            if (!accounts.addUser(user, requireNotNull(password))) {
                return state.copy(userIdError = "ID Pegawai sudah dipakai")
            }
            log(LogAction.PENGGUNA_DITAMBAH, "${user.id} (${user.role.name})")
        } else {
            if (!accounts.updateUser(user, password)) {
                return state.copy(message = "Admin aktif terakhir tidak bisa dinonaktifkan atau diubah perannya")
            }
            val notes = listOfNotNull(
                user.role.name,
                if (user.active) null else "nonaktif",
                password?.let { "password diatur ulang" },
            )
            log(LogAction.PENGGUNA_DIUBAH, "${user.id} (${notes.joinToString()})")
        }
        return state.copy(password = "", isSaved = true)
    }

    companion object {
        const val MIN_PASSWORD = 6
        private val ID_PATTERN = Regex("[A-Z0-9-]{3,20}")

        fun factory(
            userId: String?,
            accounts: AccountRepository,
            hasher: PasswordHasher,
            log: suspend (LogAction, String) -> Unit,
        ): ViewModelProvider.Factory =
            viewModelFactory { initializer { UserFormViewModel(userId, accounts, hasher, log) } }
    }
}
