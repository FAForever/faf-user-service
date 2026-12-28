package com.faforever.userservice.backend.url

import com.faforever.userservice.config.FafProperties
import io.vertx.core.http.HttpServerRequest
import io.vertx.core.net.HostAndPort
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.Optional

class RequestDomainTest {

    private val fafProperties = mock(FafProperties::class.java)
    private val request = mock(HttpServerRequest::class.java)

    init {
        `when`(fafProperties.domain()).thenReturn("faforever.com")
        `when`(fafProperties.regions()).thenReturn(Optional.of(listOf("eu", "ru")))
    }

    @ParameterizedTest
    @CsvSource(
        "user.ru.faforever.com, ru.faforever.com",
        "USER.RU.faforever.com, ru.faforever.com",
        "user.faforever.com, faforever.com",
        "user.xx.faforever.com, faforever.com",
        "user.ru.example.org, faforever.com",
        "user.ru.faforever.com.example.org, faforever.com",
        "localhost, faforever.com",
    )
    fun `the domain follows the host of the request`(host: String, expected: String) {
        `when`(request.authority()).thenReturn(HostAndPort.create(host, 443))

        assertThat(RequestDomain(fafProperties, request).name, equalTo(expected))
    }

    @Test
    fun `the domain is the main one without a host or without regions`() {
        assertThat(RequestDomain(fafProperties, request).name, equalTo("faforever.com"))

        `when`(request.authority()).thenReturn(HostAndPort.create("user.ru.faforever.com", 443))
        `when`(fafProperties.regions()).thenReturn(Optional.empty())
        assertThat(RequestDomain(fafProperties, request).name, equalTo("faforever.com"))
    }
}
