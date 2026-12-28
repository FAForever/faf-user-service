package com.faforever.userservice.ui.component

import com.vaadin.flow.component.html.Div
import com.vaadin.flow.component.html.Image
import com.vaadin.flow.component.html.Span

class AvatarDisplay(url: String?, tooltip: String?) : Div() {
    init {
        addClassName("avatar-image")
        if (url != null) {
            add(Image(url, tooltip ?: ""))
        } else {
            add(Span(getTranslation("ucp.accountData.noAvatar")))
        }
    }
}
