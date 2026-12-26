package com.faforever.userservice.backend.region

import com.faforever.userservice.config.FafProperties
import com.vaadin.flow.internal.CurrentInstance
import com.vaadin.flow.server.VaadinRequest
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.Optional

class RegionServiceTest {

    private val fafProperties = mock(FafProperties::class.java)
    private val service = RegionService(fafProperties)

    init {
        `when`(fafProperties.regions()).thenReturn(Optional.of(listOf("ru")))
    }

    @ParameterizedTest
    @CsvSource(
        "wss://ws.faforever.com, wss://ws.ru.faforever.com",
        "https://user.faforever.com/altcha/challenge, https://user.ru.faforever.com/altcha/challenge",
        "https://faforever.com/tos, https://ru.faforever.com/tos",
        "https://www.faforever.com:443/a?b=c.d, https://www.ru.faforever.com:443/a?b=c.d",
    )
    fun `urls of a regional request are regional`(url: String, expected: String) {
        assertThat(service.localize(url, "user.ru.faforever.com"), equalTo(expected))
        assertThat(service.localize(url, "USER.ru.faforever.com:443"), equalTo(expected))
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "wss://ws.ru.faforever.com",
            "https://ru.faforever.com/tos",
            "https://notfaforever.com",
            "wss://ws.faforever.xyz",
            "https://ws.faforever.com.example.org",
            "https://example.org/ws.faforever.com",
            "ws://localhost:8003",
        ],
    )
    fun `other urls of a regional request stay`(url: String) {
        assertThat(service.localize(url, "user.ru.faforever.com"), equalTo(url))
    }

    @ParameterizedTest
    @ValueSource(
        strings = ["user.faforever.com", "user.xx.faforever.com", "user.ru.example.org", "ru.faforever.com", "localhost:8080", ""],
    )
    fun `urls of other requests stay`(host: String) {
        assertThat(service.localize("wss://ws.faforever.com", host), equalTo("wss://ws.faforever.com"))
    }

    @Test
    fun `pages take the region from the request being served`() {
        val url = "https://user.faforever.com/altcha/challenge"
        assertThat(service.localizeForPage(url), equalTo(url))

        val request = mock(VaadinRequest::class.java)
        `when`(request.getHeader("Host")).thenReturn("user.ru.faforever.com")
        CurrentInstance.set(VaadinRequest::class.java, request)
        try {
            assertThat(service.localizeForPage(url), equalTo("https://user.ru.faforever.com/altcha/challenge"))
        } finally {
            CurrentInstance.clearAll()
        }
    }

    @Test
    fun `urls stay without a request or without regions`() {
        assertThat(service.localize("wss://ws.faforever.com", null), equalTo("wss://ws.faforever.com"))

        `when`(fafProperties.regions()).thenReturn(Optional.empty())
        assertThat(
            service.localize("wss://ws.faforever.com", "user.ru.faforever.com"),
            equalTo("wss://ws.faforever.com"),
        )
    }
}
