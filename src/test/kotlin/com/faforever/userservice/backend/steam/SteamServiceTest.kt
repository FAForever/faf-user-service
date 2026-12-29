package com.faforever.userservice.backend.steam

import com.faforever.userservice.config.FafProperties
import com.sun.net.httpserver.HttpServer
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.empty
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.net.InetSocketAddress
import java.net.URLDecoder

class SteamServiceTest {
    companion object {
        private const val STEAM_ID = "76561197960287930"
        private const val RETURN_TO = "https://user.faforever.com/recover-account/set-password?token=STEAM"
        private const val SIGNATURE = "W0u+5sDa/hTq4Mb8xkZ0vNwYf1s="
    }

    private val askedForSignatures = mutableListOf<String>()

    // As Steam: it confirms what it has signed, whoever asks and whichever site it was for
    private val steam = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/openid/login") { exchange ->
            val query = exchange.requestURI.rawQuery.split("&").associate { it.substringBefore("=") to it.substringAfter("=") }
            val signature = URLDecoder.decode(query.getValue("openid.sig"), Charsets.UTF_8)
            askedForSignatures += signature
            val answer = "ns:http://specs.openid.net/auth/2.0\nis_valid:${signature == SIGNATURE}\n".toByteArray()
            exchange.sendResponseHeaders(200, answer.size.toLong())
            exchange.responseBody.use { it.write(answer) }
        }
    }

    private lateinit var steamService: SteamService

    @BeforeEach
    fun setUp() {
        steam.start()
        val steamProperties = mock<FafProperties.Steam> {
            on { loginUrlFormat() } doReturn "http://127.0.0.1:${steam.address.port}/openid/login"
        }
        val properties = mock<FafProperties> { on { steam() } doReturn steamProperties }
        steamService = SteamService(properties, mock(), mock())
    }

    @AfterEach
    fun tearDown() = steam.stop(0)

    private fun answer(vararg changes: Pair<String, String>) = mapOf(
        "token" to "STEAM",
        "openid.ns" to "http://specs.openid.net/auth/2.0",
        "openid.mode" to "id_res",
        "openid.op_endpoint" to "https://steamcommunity.com/openid/login",
        "openid.claimed_id" to "https://steamcommunity.com/openid/id/$STEAM_ID",
        "openid.identity" to "https://steamcommunity.com/openid/id/$STEAM_ID",
        "openid.return_to" to RETURN_TO,
        "openid.response_nonce" to "2026-12-29T17:00:00Zabc",
        "openid.assoc_handle" to "1234567890",
        "openid.signed" to "signed,op_endpoint,claimed_id,identity,return_to,response_nonce,assoc_handle",
        "openid.sig" to SIGNATURE,
    ).plus(changes).mapValues { listOf(it.value) }

    @Test
    fun answerForUs() {
        val result = steamService.parseSteamIdFromRequestParameters(answer(), RETURN_TO)

        assertThat(result, equalTo(SteamService.ParsingResult.ExtractedId(STEAM_ID)))
    }

    @Test
    fun answerWithWrongSignature() {
        val result = steamService.parseSteamIdFromRequestParameters(answer("openid.sig" to "wrong"), RETURN_TO)

        assertThat(result, equalTo(SteamService.ParsingResult.InvalidRedirect))
    }

    @Test
    fun answerForAnotherSite() {
        val result = steamService.parseSteamIdFromRequestParameters(
            answer("openid.return_to" to "https://another-site.example/steam"),
            RETURN_TO,
        )

        assertThat(result, equalTo(SteamService.ParsingResult.InvalidRedirect))
        assertThat(askedForSignatures, empty())
    }

    @Test
    fun answerThatDoesNotSignItsAddress() {
        val result = steamService.parseSteamIdFromRequestParameters(
            answer("openid.signed" to "signed,op_endpoint,claimed_id,identity,response_nonce,assoc_handle"),
            RETURN_TO,
        )

        assertThat(result, equalTo(SteamService.ParsingResult.InvalidRedirect))
    }

    @Test
    fun answerWithTwoAddresses() {
        val both = answer() + ("openid.return_to" to listOf(RETURN_TO, "https://another-site.example/steam"))

        val result = steamService.parseSteamIdFromRequestParameters(both, RETURN_TO)

        assertThat(result, equalTo(SteamService.ParsingResult.InvalidRedirect))
    }
}
