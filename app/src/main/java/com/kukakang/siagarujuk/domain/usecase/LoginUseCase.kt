package com.kukakang.siagarujuk.domain.usecase

import com.kukakang.siagarujuk.domain.model.UserAccount
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import com.kukakang.siagarujuk.util.PasswordHasher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface LoginResult {
    data class Success(val user: UserAccount) : LoginResult

    /** ID tidak dikenal atau password salah; sengaja tidak dibedakan. */
    data object WrongCredentials : LoginResult

    data object Inactive : LoginResult
}

/** Memeriksa ID Pegawai + password terhadap akun lokal. */
class LoginUseCase(
    private val accounts: AccountRepository,
    private val hasher: PasswordHasher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    suspend operator fun invoke(id: String, password: String): LoginResult {
        val userId = normalizeUserId(id)
        val user = accounts.getUser(userId)
        val stored = accounts.getPassword(userId)
        if (user == null || stored == null) return LoginResult.WrongCredentials
        val matches = withContext(dispatcher) { hasher.verify(password, stored) }
        return when {
            !matches -> LoginResult.WrongCredentials
            // Setelah password cocok, supaya status akun tidak bocor ke orang lain.
            !user.active -> LoginResult.Inactive
            else -> LoginResult.Success(user)
        }
    }
}

/** ID Pegawai tidak membedakan huruf besar dan kecil saat diketik. */
fun normalizeUserId(raw: String): String = raw.trim().uppercase(java.util.Locale.ROOT)
