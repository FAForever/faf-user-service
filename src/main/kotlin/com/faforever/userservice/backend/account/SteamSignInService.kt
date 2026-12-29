package com.faforever.userservice.backend.account

import com.faforever.userservice.backend.security.FafToken
import com.faforever.userservice.backend.security.FafTokenService
import com.faforever.userservice.backend.steam.SteamService
import com.faforever.userservice.backend.url.FafUrls
import jakarta.enterprise.context.ApplicationScoped
import jakarta.ws.rs.core.UriBuilder
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.Duration

/**
 * The way of a player from the login page to Steam and back. The browser comes back from another site, so nothing in
 * its session can be relied on at that moment: a token goes with it, and the login page compares its state with the
 * session.
 */
@ApplicationScoped
class SteamSignInService(
    private val steamService: SteamService,
    private val fafTokenService: FafTokenService,
    private val fafUrls: FafUrls,
) {
    companion object {
        private val LOG: Logger = LoggerFactory.getLogger(SteamSignInService::class.java)
        private val TIME_AT_STEAM = Duration.ofMinutes(15)
        private val TIME_TO_LOGIN_PAGE = Duration.ofMinutes(1)

        const val CALLBACK_PATH = "/oauth2/login/steam"
        const val TOKEN_PARAM = "steam_sign_in"
    }

    fun buildSteamUrl(loginChallenge: String, state: String): String {
        val token = fafTokenService.createToken(FafToken.SteamSignInRequest(loginChallenge, state), TIME_AT_STEAM)
        return steamService.buildLoginUrl(callbackUrl(token), fafUrls.selfUrl())
    }

    /**
     * Where the login goes on after Steam, or null if the request did not start on our login page.
     * Without a token for the login page Steam did not confirm the player, for instance because they have cancelled.
     */
    fun continueAfterSteam(parameters: Map<String, List<String>>): String? {
        val token = parameters["token"]?.singleOrNull() ?: return null
        val request = readToken { fafTokenService.getToken(FafToken.SteamSignInRequest::class, token) } ?: return null

        val loginPage = UriBuilder.fromPath("/oauth2/login").queryParam("login_challenge", "{challenge}")
        val result = steamService.parseSteamIdFromRequestParameters(parameters, callbackUrl(token))
        val signIn = (result as? SteamService.ParsingResult.ExtractedId)?.let {
            fafTokenService.createToken(FafToken.SteamSignIn(it.steamId, request.state), TIME_TO_LOGIN_PAGE)
        }
        return loginPage.queryParam(TOKEN_PARAM, "{signIn}").build(request.loginChallenge, signIn.orEmpty()).toString()
    }

    /** The Steam id in the token of [continueAfterSteam], or null if it is not from the browser with [state]. */
    fun readSteamId(token: String, state: String?): String? =
        readToken { fafTokenService.getToken(FafToken.SteamSignIn::class, token) }
            ?.takeIf { state != null && it.state == state }
            ?.steamId

    private fun callbackUrl(token: String) = "${fafUrls.selfUrl()}$CALLBACK_PATH?token=$token"

    private fun <T : FafToken> readToken(read: () -> T): T? =
        try {
            read()
        } catch (e: Exception) {
            LOG.debug("Invalid token for a Steam sign-in", e)
            null
        }
}
