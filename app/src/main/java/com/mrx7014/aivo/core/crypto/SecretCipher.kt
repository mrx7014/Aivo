package com.mrx7014.aivo.core.crypto

interface SecretCipher {
    fun encrypt(plaintext: String): String
    fun decrypt(ciphertext: String): String
}

object SecretRedactor {
    private val prefixPatterns = listOf(
        Regex("""(?i)(Authorization:\s*Bearer\s+)[^\s"']+"""),
        Regex("""(?i)(Bearer\s+)[A-Za-z0-9._\-]{12,}"""),
        Regex("""(?i)(api[_-]?key["']?\s*[:=]\s*["']?)[^\s"',}]+"""),
        Regex("""(?i)(x-goog-api-key["']?\s*[:=]\s*["']?)[^\s"',}]+"""),
        Regex("""(?i)(passphrase["']?\s*[:=]\s*["']?)[^\s"',}]+""")
    )

    private val tokenPatterns = listOf(
        Regex("""\b(sk-[A-Za-z0-9_\-]{12,})"""),
        Regex("""\b(nvapi-[A-Za-z0-9_\-]{12,})"""),
        Regex("""\b(gsk_[A-Za-z0-9_\-]{12,})"""),
        Regex("""\b(AIza[0-9A-Za-z_\-]{20,})"""),
        Regex("""\b(hf_[A-Za-z0-9]{16,})"""),
        Regex("""\b(ghp_[A-Za-z0-9]{20,})"""),
        Regex("""\b(github_pat_[A-Za-z0-9_]{20,})"""),
        Regex("""\b(tvly-[A-Za-z0-9_\-]{12,})"""),
        Regex("""\b(BSA[A-Za-z0-9_\-]{16,})""")
    )

    fun redact(input: String, knownSecrets: Collection<String> = emptyList()): String {
        var result = input
        for (secret in knownSecrets) {
            if (secret.length >= 6) {
                result = result.replace(secret, "[REDACTED]")
            }
        }
        for (pattern in prefixPatterns) {
            result = result.replace(pattern, "$1[REDACTED]")
        }
        for (pattern in tokenPatterns) {
            result = result.replace(pattern, "[REDACTED]")
        }
        return result
    }
}
