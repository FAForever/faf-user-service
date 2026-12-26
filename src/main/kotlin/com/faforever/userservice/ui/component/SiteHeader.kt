package com.faforever.userservice.ui.component

import com.vaadin.flow.component.Component
import com.vaadin.flow.component.html.Anchor
import com.vaadin.flow.component.html.H1
import com.vaadin.flow.component.html.Header
import com.vaadin.flow.component.html.Image

/** The black bar with the FAF logo at the top of every page, as on the website. */
class SiteHeader(title: String?, vararg before: Component) : Header() {
    companion object {
        private const val WEBSITE_URL = "https://www.faforever.com"
    }

    init {
        addClassName("site-header")
        add(*before)
        add(Anchor(WEBSITE_URL, Image("/images/faf.svg", "FAForever")).apply { addClassName("brand") })
        title?.let { add(H1(it)) }
        add(Anchor(WEBSITE_URL, getTranslation("header.website")).apply { addClassName("website-link") })
    }
}
