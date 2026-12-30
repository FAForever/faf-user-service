package com.faforever.userservice.backend.url

import com.faforever.userservice.config.FafProperties
import io.vertx.core.http.HttpServerRequest
import jakarta.enterprise.context.RequestScoped

/**
 * The domain the current request came in on: `ru.faforever.com` for `user.ru.faforever.com` if `ru` is a configured
 * region, otherwise the main domain.
 */
@RequestScoped
class RequestDomain(fafProperties: FafProperties, request: HttpServerRequest) {

    // A gateway can serve several hostnames. Keep the host check even when
    // FAF-Region is present, and support direct requests without that header.
    private val regionHeader = request.getHeader("FAF-Region")

    val name: String = request.authority()?.host().orEmpty().lowercase().let { host ->
        fafProperties.regions().orElse(emptyList())
            .filter { regionHeader == null || it == regionHeader }
            .map { region -> "$region.${fafProperties.domain()}" }
            .firstOrNull { regionalDomain -> host.endsWith(".$regionalDomain") }
            ?: fafProperties.domain()
    }
}
