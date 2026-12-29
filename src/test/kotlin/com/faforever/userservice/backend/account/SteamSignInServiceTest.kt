package com.faforever.userservice.backend.account

import com.faforever.userservice.backend.steam.SteamService
import com.faforever.userservice.backend.url.RequestDomain
import io.quarkus.test.InjectMock
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.mockito.InjectSpy
import jakarta.inject.Inject
import jakarta.ws.rs.core.UriBuilder
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.nullValue
import org.hamcrest.Matchers.startsWith
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.net.URI
import java.net.URLDecoder

@QuarkusTest
class SteamSignInServiceTest {
    companion object {
        private const val STEAM_ID = "76561197960287930"
    }

    @Inject
    private lateinit var steamSignInService: SteamSignInService

    @InjectSpy
    private lateinit var steamService: SteamService

    @InjectMock
    private lateinit var requestDomain: RequestDomain

    @BeforeEach
    fun setUp() {
        whenever(requestDomain.name).thenReturn("faforever.com")
    }

    private fun parametersOf(url: String) = URI.create(url).rawQuery.split("&").associate {
        it.substringBefore("=") to URLDecoder.decode(it.substringAfter("="), Charsets.UTF_8)
    }

    /** The address that Steam sends the player to, with the answer of Steam standing in for [result]. */
    private fun backFromSteam(
        challenge: String?,
        state: String,
        result: SteamService.ParsingResult,
    ): Map<String, List<String>> {
        val returnTo = parametersOf(steamSignInService.buildSteamUrl(challenge, state)).getValue("openid.return_to")
        assertThat(returnTo, startsWith("http://localhost:8080/oauth2/login/steam?token="))
        val parameters = mapOf("token" to listOf(returnTo.substringAfter("token=")))
        doReturn(result).whenever(steamService).parseSteamIdFromRequestParameters(parameters, returnTo)
        return parameters
    }

    @Test
    fun `the player comes back to the login that they started`() {
        val parameters = backFromSteam("a challenge+/=&x", "state", SteamService.ParsingResult.ExtractedId(STEAM_ID))

        val target = steamSignInService.continueAfterSteam(parameters)!!

        assertThat(target, startsWith("/oauth2/login?"))
        assertThat(parametersOf(target)["login_challenge"], equalTo("a challenge+/=&x"))
        val token = parametersOf(target).getValue(SteamSignInService.TOKEN_PARAM)
        assertThat(steamSignInService.readSteamId(token, "state"), equalTo(STEAM_ID))
    }

    @Test
    fun `without a login the player comes back to the registration`() {
        val parameters = backFromSteam(null, "state", SteamService.ParsingResult.ExtractedId(STEAM_ID))

        val target = steamSignInService.continueAfterSteam(parameters)!!

        assertThat(target, startsWith("/register?"))
        val token = parametersOf(target).getValue(SteamSignInService.TOKEN_PARAM)
        assertThat(steamSignInService.readSteamId(token, "state"), equalTo(STEAM_ID))
    }

    @Test
    fun `the sign-in is of no use in another browser`() {
        val parameters = backFromSteam("challenge", "state", SteamService.ParsingResult.ExtractedId(STEAM_ID))
        val target = steamSignInService.continueAfterSteam(parameters)!!
        val token = parametersOf(target).getValue(SteamSignInService.TOKEN_PARAM)

        assertThat(steamSignInService.readSteamId(token, "another state"), nullValue())
        assertThat(steamSignInService.readSteamId(token, null), nullValue())
    }

    @Test
    fun `without a confirmation the player is back at the login and not signed in`() {
        val parameters = backFromSteam("challenge", "state", SteamService.ParsingResult.InvalidRedirect)

        val target = steamSignInService.continueAfterSteam(parameters)!!

        assertThat(parametersOf(target)["login_challenge"], equalTo("challenge"))
        val token = parametersOf(target).getValue(SteamSignInService.TOKEN_PARAM)
        assertThat(steamSignInService.readSteamId(token, "state"), nullValue())
    }

    @Test
    fun `a request that did not start here goes nowhere`() {
        assertThat(steamSignInService.continueAfterSteam(emptyMap()), nullValue())
        assertThat(steamSignInService.continueAfterSteam(mapOf("token" to listOf("made up"))), nullValue())
        verify(steamService, never()).parseSteamIdFromRequestParameters(any(), any())
    }

    @Test
    fun `the token of the way to Steam is no sign-in`() {
        val returnTo = parametersOf(steamSignInService.buildSteamUrl("challenge", "state")).getValue("openid.return_to")

        assertThat(steamSignInService.readSteamId(returnTo.substringAfter("token="), "state"), nullValue())
    }

    @Test
    fun `realm and return address belong together`() {
        val parameters = parametersOf(steamSignInService.buildSteamUrl("challenge", "state"))

        val returnTo = UriBuilder.fromUri(parameters.getValue("openid.return_to")).replaceQuery(null).build()
        val callback = URI.create(parameters.getValue("openid.realm") + SteamSignInService.CALLBACK_PATH)
        assertThat(returnTo, equalTo(callback))
    }
}
