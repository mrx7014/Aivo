package com.mrx7014.aivo.core.crypto

interface SecretCipher {
    fun encrypt(plaintext: String): String
    fun decrypt(ciphertext: String): String
}

object SecretRedactor {
    private val patterns = listOf(
        Regex("""(?i)(Authorization:\s*Bearer\s+)[^\s"']+"""),
        Regex("""(?i)(Bearer\s+)[A-Za-z0-9._\-]{12,}"""),
        Regex("""\b(sk-[A-Za-z0-9_\-]{12,})"""),
        Regex("""\b(nvapi-[A-Za-z0-9_\-]{12,})"""),
        Regex("""\b(gsk_[A-Za-z0-9_\-]{12,})"""),
        Regex("""\b(AIza[0-9A-Za-z_\-]{20,})"""),
        Regex("""\b(tvly-[A-Za-z0-9_\-]{12,})"""),
        Regex("""\b(BSA[A-Za-z0-9_\-]{16,})"""),
        Regex("""(?i)(api[_-]?key["']?\s*[:=]\s*["']?)[^\s"',}]+""")
    )

    fun redact(input: String, knownSecrets: Collection<String> = emptyList()): String {
        var result = input
        for (secret in knownSecrets) {
            if (secret.length >= 6) {
                result = result.replace(secret, "[REDACTED]")
            }
        }
        result = result.replace(patterns[0], "$1[REDACTED]")
        result = result.replace(patterns[1], "$1[REDACTED]")
        for (i in 2..7) {
            result = result.replace(patterns[i], "[REDACTED]")
        }
        result = result.replace(patterns[8], "$1[REDACTED]")
        return result
    }
}
