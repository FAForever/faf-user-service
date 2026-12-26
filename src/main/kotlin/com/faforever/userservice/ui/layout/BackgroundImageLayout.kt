package com.faforever.userservice.ui.layout

import com.faforever.userservice.backend.url.FafUrls
import com.faforever.userservice.config.FafProperties
import com.faforever.userservice.ui.component.SiteHeader
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.router.ParentLayout
import com.vaadin.flow.router.RouterLayout
import com.vaadin.flow.server.auth.AnonymousAllowed
import jakarta.enterprise.context.Dependent

@AnonymousAllowed
@Dependent
class BackgroundImageLayout(fafProperties: FafProperties, fafUrls: FafUrls) : CompactVerticalLayout(), RouterLayout {

    companion object {
        val BACKGROUND_IMAGES = arrayOf(
            "/images/background/background-aeon-uef.jpg",
            "/images/background/background-aeon.jpg",
            "/images/background/background-cybran.jpg",
            "/images/background/background-seraphim.jpg",
            "/images/background/background-uef.jpg",
        )
    }

    init {
        addClassName("background")
        style.set("background-image", "url(${fafUrls.contentUrl(BACKGROUND_IMAGES.random())})")

        add(backgroundHeader)
    }
}

@Dependent
class BackgroundHeader(fafProperties: FafProperties, fafUrls: FafUrls) : Header() {
    init {
        setWidthFull()
        setHeight(50f, Unit.PIXELS)

        val leftHeader = Div()
        leftHeader.setId("leftheader")

        val imageLink = Anchor(fafUrls.websiteUrl(), FafLogo())
        leftHeader.add(imageLink)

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
