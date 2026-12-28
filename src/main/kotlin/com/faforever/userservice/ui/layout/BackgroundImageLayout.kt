package com.faforever.userservice.ui.layout

import com.faforever.userservice.backend.url.FafUrls
import com.faforever.userservice.config.FafProperties
import com.faforever.userservice.ui.component.FafLogo
import com.vaadin.flow.component.Unit
import com.vaadin.flow.component.html.Anchor
import com.vaadin.flow.component.html.Div
import com.vaadin.flow.component.html.H1
import com.vaadin.flow.component.html.Header
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.router.ParentLayout
import com.vaadin.flow.router.RouterLayout
import com.vaadin.flow.server.auth.AnonymousAllowed
import jakarta.enterprise.context.Dependent

@AnonymousAllowed
@Dependent
class BackgroundImageLayout(backgroundHeader: BackgroundHeader, fafUrls: FafUrls) : CompactVerticalLayout(), RouterLayout {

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
            .map { it.ifBlank { null } }
            .map { it?.uppercase() }
            .map { "[$it] FAForever" }
            .orElse("FAForever")

        leftHeader.add(H1(environment))

        add(leftHeader)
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
