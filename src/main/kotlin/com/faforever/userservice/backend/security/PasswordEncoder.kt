package com.faforever.userservice.backend.security

import jakarta.enterprise.context.ApplicationScoped
import java.security.MessageDigest
import java.util.HexFormat

/**
 * A pretty insecure SHA-256 password encoder.
 */
@ApplicationScoped
class PasswordEncoder {
    fun encode(rawPassword: CharSequence): String =
        HexFormat.of().formatHex(digest(rawPassword))

    fun matches(rawPassword: String, encodedPassword: String): Boolean =
        hashEquals(encodedPassword, encode(rawPassword))

    private fun digest(rawPassword: CharSequence): ByteArray =
        // MessageDigest is not thread-safe, so it must not be shared between requests
        MessageDigest.getInstance("SHA-256").digest(rawPassword.toString().toByteArray(Charsets.UTF_8))

    fun hashEquals(expected: String, actual: String): Boolean {
        if (expected.length != actual.length) {
            return false
        }

        var result = true
        // Constant time comparison to prevent against timing attacks.
        for (i in expected.indices) {
            result = result and (expected[i].code == actual[i].code)
        }
        return result
    }
}
