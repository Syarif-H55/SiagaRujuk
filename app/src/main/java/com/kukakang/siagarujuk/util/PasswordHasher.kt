package com.kukakang.siagarujuk.util

import com.kukakang.siagarujuk.domain.model.PasswordHash
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Hash password satu arah (PBKDF2) dengan salt acak per akun. Lambat dengan sengaja: jangan di main thread. */
class PasswordHasher(private val iterations: Int = DEFAULT_ITERATIONS) {

    fun hash(password: String): PasswordHash {
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        return PasswordHash(encode(derive(password, salt)), encode(salt))
    }

    fun verify(password: String, stored: PasswordHash): Boolean {
        val decoder = Base64.getDecoder()
        return MessageDigest.isEqual(derive(password, decoder.decode(stored.salt)), decoder.decode(stored.hash))
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(bytes: ByteArray) = Base64.getEncoder().encodeToString(bytes)

    private companion object {
        /** Kompromi untuk ponsel kelas bawah. Mengubahnya membuat password lama tidak cocok. */
        const val DEFAULT_ITERATIONS = 100_000
        const val SALT_BYTES = 16
        const val KEY_BITS = 256
    }
}
