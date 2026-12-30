package com.faforever.userservice.backend.url

import com.faforever.userservice.config.FafProperties
import io.quarkus.test.InjectMock
import io.quarkus.test.junit.QuarkusTest
import jakarta.inject.Inject
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.`when`
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.net.URI

@QuarkusTest
class FafUrlsTest {

    @InjectMock
    private lateinit var requestDomain: RequestDomain

    @Inject
    private lateinit var fafUrls: FafUrls

    @BeforeEach
    fun setUp() {
        `when`(requestDomain.name).thenReturn("ru.faforever.com")
    }

    @Test
    fun `activation links keep their token and local overrides`() {
        val path = "/register/activate?token=abc"
        assertThat(fafUrls.userServiceUrl("https://user.faforever.com"), equalTo("https://user.ru.faforever.com"))
        assertThat(
            fafUrls.userServiceUrl("https://user.faforever.com/ucp/linking/confirm?token=abc"),
            equalTo("https://user.ru.faforever.com/ucp/linking/confirm?token=abc"),
        )
        assertThat(
            fafUrls.userServiceUrl("https://user.faforever.com$path"),
            equalTo("https://user.ru.faforever.com/register/activate?token=abc"),
        )
        assertThat(
            fafUrls.userServiceUrl("http://localhost:8080$path"),
            equalTo("http://localhost:8080/register/activate?token=abc"),
        )
    }

    @Test
    fun `urls are on the domain of the request`() {
        assertThat(fafUrls.lobbyAccessUri(), equalTo(URI.create("wss://ws.ru.faforever.com")))
        assertThat(fafUrls.replayAccessUri(), equalTo(URI.create("wss://replay-ws.ru.faforever.com")))
        assertThat(fafUrls.chatAccessUri(), equalTo(URI.create("wss://chat.ru.faforever.com")))
        assertThat(fafUrls.accountLinkUrl(), equalTo("https://www.ru.faforever.com/account/link"))
        assertThat(fafUrls.termsOfServiceUrl(), equalTo("https://ru.faforever.com/tos"))
        assertThat(fafUrls.privacyStatementUrl(), equalTo("https://ru.faforever.com/privacy"))
        assertThat(fafUrls.rulesUrl(), equalTo("https://ru.faforever.com/rules"))
        assertThat(fafUrls.websiteUrl(), equalTo("https://www.ru.faforever.com"))
        assertThat(fafUrls.contentUrl("/a.jpg"), equalTo("https://content.ru.faforever.com/a.jpg"))
    }

    @Test
    fun `an address outside of the domain stays as it is`() {
        assertThat(fafUrls.selfUrl(), equalTo("http://localhost:8080"))
    }

    @Test
    fun `the own address is on the domain of the request`() {
        val properties = mock<FafProperties> {
            on { selfUrl() } doReturn "https://user.faforever.com"
            on { domain() } doReturn "faforever.com"
        }

        assertThat(FafUrls(properties, requestDomain).selfUrl(), equalTo("https://user.ru.faforever.com"))
    }
}
