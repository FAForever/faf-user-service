package com.faforever.userservice.backend.security

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

class PasswordEncoderTest {
    private val passwordEncoder = PasswordEncoder()

    @Test
    fun encodesAsSha256Hex() {
        assertThat(
            passwordEncoder.encode("banana"),
            equalTo("b493d48364afe44d11c0165cf470a4164d1e2609911ef998be868d46ade3de4e"),
        )
    }

    @Test
    fun matchesCorrectPasswordsWhenUsedConcurrently() {
        val threads = 4
        val start = CountDownLatch(1)

        val mismatches = Executors.newFixedThreadPool(threads).use { executor ->
            val results = (1..threads).map { thread ->
                val password = "password-$thread"
                val encoded = passwordEncoder.encode(password)
                executor.submit(
                    Callable {
                        start.await()
                        (1..20_000).count { !passwordEncoder.matches(password, encoded) }
                    },
                )
            }
            start.countDown()
            results.sumOf { it.get() }
        }

        assertThat(mismatches, equalTo(0))
    }
}
