package com.faforever.userservice.ui.layout

import com.faforever.userservice.config.FafProperties
import com.faforever.userservice.ui.component.SiteHeader
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.router.ParentLayout
import com.vaadin.flow.router.RouterLayout
import com.vaadin.flow.server.auth.AnonymousAllowed
import jakarta.enterprise.context.Dependent

@AnonymousAllowed
@Dependent
class BackgroundImageLayout(fafProperties: FafProperties) : CompactVerticalLayout(), RouterLayout {

    companion object {
        val BACKGROUND_IMAGES = arrayOf(
            "https://content.faforever.com/images/background/background-aeon-uef.jpg",
            "https://content.faforever.com/images/background/background-aeon.jpg",
            "https://content.faforever.com/images/background/background-cybran.jpg",
            "https://content.faforever.com/images/background/background-seraphim.jpg",
            "https://content.faforever.com/images/background/background-uef.jpg",
        )
    }

    init {
        addClassName("background")
        style.set("background-image", "url(${BACKGROUND_IMAGES.random()})")

        val environment = fafProperties.environment()
            .filter { it.isNotBlank() }
            .map { "[${it.uppercase()}]" }
            .orElse(null)
        add(SiteHeader(environment))
    }
}

@AnonymousAllowed
@ParentLayout(BackgroundImageLayout::class)
class CardLayout : VerticalLayout(), RouterLayout {

    init {
        addClassName("main-card")
        width = null
    }
}
