package com.faforever.userservice.backend.region

import com.faforever.userservice.config.FafProperties
import com.vaadin.flow.server.VaadinRequest
import jakarta.enterprise.context.ApplicationScoped

/**
 * Some players reach FAF under regional host names, such as `user.ru.faforever.com` for `user.faforever.com`. This
 * service gives them the regional form of the URLs we hand out. A URL is only changed if it is on the same domain as
 * the request, so a made-up host name has no effect.
 */
@ApplicationScoped
class RegionService(private val fafProperties: FafProperties) {

    /**
     * @param url the URL on the main domain
     * @param requestHost the host name the player used for the current request
     * @return the URL in the region of [requestHost], or the unchanged [url] if there is none
     */
    fun localize(url: String, requestHost: String?): String {
        val labels = requestHost.orEmpty().substringBefore(':').lowercase().split('.', limit = 3)
        if (labels.size < 3) return url

        val (_, region, mainDomain) = labels
        if (region !in fafProperties.regions().orElse(emptyList())) return url

        // Matches the domain itself (https://faforever.com/tos) and one service on it (https://www.faforever.com)
        val onMainDomain = Regex("^([a-z]+://(?!$region\\.)(?:[^./:?#]+\\.)?)${Regex.escape(mainDomain)}(?=[/:?#]|$)")
        return onMainDomain.replace(url) { "${it.groupValues[1]}$region.$mainDomain" }
    }

    /**
     * [localize] for the page that is being served
     */
    fun localizeForPage(url: String): String = localize(url, VaadinRequest.getCurrent()?.getHeader("Host"))
}
