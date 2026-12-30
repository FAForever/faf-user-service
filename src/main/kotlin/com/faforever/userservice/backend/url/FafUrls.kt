package com.faforever.userservice.backend.url

import com.faforever.userservice.config.FafProperties
import jakarta.enterprise.context.ApplicationScoped
import java.net.URI

/**
 * The URLs we hand out to players. Players who use a regional host name get URLs of their region, callers don't have to
 * care about that.
 */
@ApplicationScoped
class FafUrls(private val fafProperties: FafProperties, private val requestDomain: RequestDomain) {

    fun lobbyAccessUri(): URI = URI.create(format(fafProperties.lobby().accessUri()))

    fun replayAccessUri(): URI = URI.create(format(fafProperties.replay().accessUri()))

    fun chatAccessUri(): URI = URI.create(format(fafProperties.chat().accessUri()))

    // Change only the configured FAF origin. Keep local URLs and explicit overrides intact.
    fun userServiceUrl(url: String): String {
        val main = "https://user.${fafProperties.domain()}"
        if (url != main && !url.startsWith("$main/")) return url
        return "https://user.${requestDomain.name}" + url.removePrefix(main)
    }

    fun activationUrl(token: String) =
        userServiceUrl(fafProperties.account().registration().activationUrlFormat()).format(token)

    fun resetInitiationUrl(email: String) =
        userServiceUrl(fafProperties.account().passwordReset().passwordResetInitiateEmailUrlFormat()).format(email)

    fun steamLinkUrl(token: String) =
        userServiceUrl(fafProperties.steam().linkToSteamRedirectUrlFormat()).format(token)

    fun steamRealm() = userServiceUrl(fafProperties.steam().realm())

    fun accountLinkUrl(): String = format(fafProperties.account().accountLinkUrl())

    fun termsOfServiceUrl(): String = format(fafProperties.account().registration().termsOfServiceUrl())

    fun privacyStatementUrl(): String = format(fafProperties.account().registration().privacyStatementUrl())

    fun rulesUrl(): String = format(fafProperties.account().registration().rulesUrl())

    /** This service as the player reached it, for instance `https://user.ru.faforever.com`. */
    fun selfUrl(): String {
        val mainDomain = fafProperties.domain()
        val host = URI.create(fafProperties.selfUrl()).host
        return if (host.endsWith(".$mainDomain")) {
            fafProperties.selfUrl().replace(host, host.removeSuffix(mainDomain) + requestDomain.name)
        } else {
            fafProperties.selfUrl()
        }
    }

    fun websiteUrl(): String = format(fafProperties.websiteUrl())

    fun contentUrl(path: String): String = format(fafProperties.contentUrl()) + path

    private fun format(url: String): String = url.replace("{domain}", requestDomain.name)
}
