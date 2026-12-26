package com.mrx7014.aivo.core.crypto

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class SaltedHash(
    val hashBase64: String,
    val saltBase64: String
)

enum class SecurityQuestion(val id: String) {
    FATHER_NAME("father_name"),
    PET_NAME("pet_name"),
    BIRTH_CITY("birth_city"),
    FIRST_SCHOOL("first_school"),
    BEST_FRIEND("best_friend"),
    FAVORITE_FOOD("favorite_food"),
    FAVORITE_MOVIE("favorite_movie"),
    DREAM_PLACE("dream_place");

    companion object {
        fun fromId(id: String?): SecurityQuestion =
            entries.firstOrNull { it.id == id } ?: FATHER_NAME

        fun randomExcluding(currentId: String? = null): SecurityQuestion {
            val pool = entries.filterNot { it.id == currentId }.ifEmpty { entries }
            return pool.random()
        }
    }
}

/**
 * Salted PBKDF2WithHmacSHA256 hasher for the Uncensored section password and recovery question answer.
 * Never persists raw passwords or answers.
 */
object UncensoredPasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val secureRandom = SecureRandom()

    fun hashPassword(password: String): SaltedHash {
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val derived = deriveKey(password.trim().toCharArray(), salt)
        return SaltedHash(
            hashBase64 = Base64.getEncoder().encodeToString(derived),
            saltBase64 = Base64.getEncoder().encodeToString(salt)
        )
    }

    fun verifyPassword(candidate: String, storedHashBase64: String, storedSaltBase64: String): Boolean {
        if (storedHashBase64.isBlank() || storedSaltBase64.isBlank()) return false
        val salt = runCatching { Base64.getDecoder().decode(storedSaltBase64) }.getOrNull() ?: return false
        val expected = runCatching { Base64.getDecoder().decode(storedHashBase64) }.getOrNull() ?: return false
        val actual = deriveKey(candidate.trim().toCharArray(), salt)
        return MessageDigest.isEqual(actual, expected)
    }

    fun hashAnswer(answer: String): SaltedHash = hashPassword(normalizeAnswer(answer))

    fun verifyAnswer(candidate: String, storedHashBase64: String, storedSaltBase64: String): Boolean =
        verifyPassword(normalizeAnswer(candidate), storedHashBase64, storedSaltBase64)

    fun normalizeAnswer(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    private fun deriveKey(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
