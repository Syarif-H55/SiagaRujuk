package com.kukakang.siagarujuk.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kukakang.siagarujuk.domain.model.Faskes
import com.kukakang.siagarujuk.domain.model.FaskesType
import com.kukakang.siagarujuk.domain.model.LogAction
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FaskesRow(val faskes: Faskes, val userCount: Int)

/** Isian dialog tambah/ubah. */
data class FaskesDraft(
    /** null = faskes baru. */
    val id: String? = null,
    val name: String = "",
    val type: FaskesType = FaskesType.PUSKESMAS,
    val address: String = "",
    val active: Boolean = true,
    val error: String? = null,
    val isSaving: Boolean = false,
)

data class FaskesManagementUiState(
    val isLoading: Boolean = true,
    val rows: List<FaskesRow> = emptyList(),
    /** null = dialog tertutup. */
    val draft: FaskesDraft? = null,
)

sealed interface FaskesManagementEvent {
    data object AddClicked : FaskesManagementEvent
    data class EditClicked(val faskes: Faskes) : FaskesManagementEvent
    data class DraftChanged(val draft: FaskesDraft) : FaskesManagementEvent
    data object Dismissed : FaskesManagementEvent
    data object SaveClicked : FaskesManagementEvent
}

class FaskesManagementViewModel(
    private val accounts: AccountRepository,
    private val log: suspend (LogAction, detail: String) -> Unit,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(FaskesManagementUiState())
    val uiState: StateFlow<FaskesManagementUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(accounts.observeFaskes(), accounts.observeUsers()) { faskes, users ->
                val counts = users.groupingBy { it.faskesId }.eachCount()
                faskes.map { FaskesRow(it, counts[it.id] ?: 0) }
            }.collect { rows -> _uiState.update { it.copy(isLoading = false, rows = rows) } }
        }
    }

    fun onEvent(event: FaskesManagementEvent) {
        if (_uiState.value.draft?.isSaving == true) return
        when (event) {
            FaskesManagementEvent.AddClicked -> _uiState.update { it.copy(draft = FaskesDraft()) }
            is FaskesManagementEvent.EditClicked -> _uiState.update {
                val f = event.faskes
                it.copy(draft = FaskesDraft(f.id, f.name, f.type, f.address, f.active))
            }
            is FaskesManagementEvent.DraftChanged -> _uiState.update { it.copy(draft = event.draft.copy(error = null)) }
            FaskesManagementEvent.Dismissed -> _uiState.update { it.copy(draft = null) }
            FaskesManagementEvent.SaveClicked -> save()
        }
    }

    private fun save() {
        val draft = _uiState.value.draft ?: return
        _uiState.update { it.copy(draft = draft.copy(isSaving = true, error = null)) }
        viewModelScope.launch {
            val error = try {
                save(draft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Gagal menyimpan, silakan coba lagi"
            }
            _uiState.update { it.copy(draft = error?.let { text -> draft.copy(error = text) }) }
        }
    }

    /** @return pesan kesalahan, atau null bila tersimpan. */
    private suspend fun save(draft: FaskesDraft): String? {
        val name = draft.name.trim()
        if (name.isEmpty()) return "Nama wajib diisi"
        val existing = accounts.observeFaskes().first()
        if (existing.any { it.id != draft.id && it.name.equals(name, ignoreCase = true) }) return "Nama sudah dipakai"
        val old = existing.firstOrNull { it.id == draft.id }
        // Petugas harus di puskesmas dan dokter di rumah sakit; jenis tidak boleh berubah di bawah mereka.
        if (old != null && old.type != draft.type && accounts.observeUsers().first().any { it.faskesId == old.id }) {
            return "Jenis tidak bisa diubah karena masih dipakai akun"
        }
        accounts.saveFaskes(Faskes(old?.id ?: newId(), name, draft.type, draft.address.trim(), draft.active))
        log(
            if (old == null) LogAction.FASKES_DITAMBAH else LogAction.FASKES_DIUBAH,
            if (draft.active) name else "$name (nonaktif)",
        )
        return null
    }

    companion object {
        fun factory(accounts: AccountRepository, log: suspend (LogAction, String) -> Unit): ViewModelProvider.Factory =
            viewModelFactory { initializer { FaskesManagementViewModel(accounts, log) } }
    }
}
