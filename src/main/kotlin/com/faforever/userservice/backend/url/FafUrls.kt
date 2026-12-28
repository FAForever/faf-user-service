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

    fun accountLinkUrl(): String = format(fafProperties.account().accountLinkUrl())

    fun termsOfServiceUrl(): String = format(fafProperties.account().registration().termsOfServiceUrl())

    fun privacyStatementUrl(): String = format(fafProperties.account().registration().privacyStatementUrl())

    fun rulesUrl(): String = format(fafProperties.account().registration().rulesUrl())

    fun websiteUrl(): String = format(fafProperties.websiteUrl())

    fun contentUrl(path: String): String = format(fafProperties.contentUrl()) + path

    private fun format(url: String): String = url.replace("{domain}", requestDomain.name)
}
