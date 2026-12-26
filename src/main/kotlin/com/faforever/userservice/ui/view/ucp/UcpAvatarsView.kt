package com.faforever.userservice.ui.view.ucp

import com.faforever.userservice.backend.ucp.AvatarSelectionResult
import com.faforever.userservice.backend.ucp.UcpAccountDataService
import com.faforever.userservice.backend.ucp.UcpSessionService
import com.faforever.userservice.ui.component.AvatarDisplay
import com.faforever.userservice.ui.layout.UcpLayout
import com.vaadin.flow.component.Component
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.html.Div
import com.vaadin.flow.component.html.H2
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.notification.Notification
import com.vaadin.flow.component.notification.NotificationVariant
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.router.BeforeEnterEvent
import com.vaadin.flow.router.BeforeEnterObserver
import com.vaadin.flow.router.Route
import jakarta.annotation.security.PermitAll

@Route(value = "/ucp/avatars", layout = UcpLayout::class)
@PermitAll
class UcpAvatarsView(
    private val ucpSessionService: UcpSessionService,
    private val ucpAccountDataService: UcpAccountDataService,
) : VerticalLayout(),
    BeforeEnterObserver {

    private var content: Component? = null
    private val choices = mutableMapOf<Int?, Button>()

    init {
        addClassName("ucp-page")
        add(H2(getTranslation("ucp.nav.avatars")))
    }

    override fun beforeEnter(event: BeforeEnterEvent) {
        val user = ucpSessionService.getCurrentUser()
        buildContent(user.userId)
    }

    private fun showSelection(selectedId: Int?) {
        choices.forEach { (id, button) ->
            button.element.setAttribute("aria-pressed", (id == selectedId).toString())
        }
    }

    private fun choice(id: Int?, content: Component, onClick: () -> Unit): Button =
        Button(content) { onClick() }.apply {
            addClassName("avatar-choice")
            choices[id] = this
        }

    private fun buildContent(userId: Int) {
        choices.clear()
        content?.let { remove(it) }
        val avatars = ucpAccountDataService.getAvailableAvatars(userId)

        val newContent = if (avatars.isEmpty()) {
            Span(getTranslation("ucp.accountData.noAvatarsAvailable"))
        } else {
            Div().apply {
                addClassName("avatar-choices")
                add(
                    choice(null, Span(getTranslation("ucp.accountData.noAvatarButtonLabel"))) {
                        ucpAccountDataService.deselectAvatar(userId)
                        showSelection(null)
                    },
                )
                avatars.forEach { avatar ->
                    val name = avatar.tooltip ?: getTranslation("ucp.avatars.unnamed", avatar.id)
                    add(choice(avatar.id, Div(AvatarDisplay(avatar.url, name), Span(name))) { select(userId, avatar.id) })
                }
            }
        }
        showSelection(avatars.firstOrNull { it.isSelected }?.id)
        content = newContent
        add(newContent)
    }

    private fun select(userId: Int, avatarId: Int) {
        when (ucpAccountDataService.selectAvatar(userId, avatarId)) {
            AvatarSelectionResult.Success -> showSelection(avatarId)
            AvatarSelectionResult.AvatarExpired -> {
                Notification.show(
                    getTranslation("ucp.avatars.avatarExpired"),
                    5000,
                    Notification.Position.MIDDLE,
                ).addThemeVariants(NotificationVariant.LUMO_ERROR)
                buildContent(userId)
            }
        }
    }
}
