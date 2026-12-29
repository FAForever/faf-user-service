package com.faforever.userservice.ui.component

import com.faforever.userservice.backend.ucp.UcpGogLinkService
import com.vaadin.flow.component.Component
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.button.ButtonVariant
import com.vaadin.flow.component.html.Div
import com.vaadin.flow.component.html.Paragraph
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.icon.VaadinIcon
import com.vaadin.flow.component.notification.Notification
import com.vaadin.flow.component.notification.NotificationVariant
import com.vaadin.flow.component.orderedlayout.FlexComponent
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.component.textfield.TextField

/**
 * Asks for the GOG username and tells how to put [token] into that profile, which proves that it is the player's own.
 * [verify] looks at the profile. If it answers with a success [onSuccess] gets the username, else the player reads why not.
 */
class GogVerification(
    token: String,
    verify: (String) -> UcpGogLinkService.LinkResult,
    onSuccess: (String) -> Unit,
) : VerticalLayout() {

    companion object {
        private const val NOTIFICATION_DURATION_MS = 5000
    }

    init {
        val usernameField = TextField(getTranslation("ucp.accountLinking.gog.username")).apply {
            setWidthFull()
        }
        val tokenHint = Paragraph().apply {
            style.set("margin", "0")
            add(
                Span(getTranslation("ucp.accountLinking.gog.tokenLabel") + " ").apply {
                    style.set("font-weight", "bold")
                },
            )
            add(Span(token))
        }
        val verifyButton = Button(getTranslation("ucp.accountLinking.gog.verify")) {
            val gogUsername = usernameField.value.trim()
            when (verify(gogUsername)) {
                UcpGogLinkService.LinkResult.Success -> onSuccess(gogUsername)
                UcpGogLinkService.LinkResult.InvalidUsername -> showError("gogInvalidUsername")
                UcpGogLinkService.LinkResult.ProfileTokenNotSet -> showError("gogProfileTokenNotSet")
                UcpGogLinkService.LinkResult.NoGameOwnership -> showError("gogNoGameOwnership")
                UcpGogLinkService.LinkResult.AlreadyLinkedToOther -> showError("gogAlreadyLinkedToOther")
                UcpGogLinkService.LinkResult.Failed -> showError("gogFailed")
            }
        }
        verifyButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY)

        isPadding = false
        isSpacing = true
        style.set("overflow", "visible")
        add(usernameField, tokenHint, buildGogInstructions(), verifyButton)
    }

    private fun showError(result: String) {
        Notification.show(
            getTranslation("ucp.accountLinking.result.$result"),
            NOTIFICATION_DURATION_MS,
            Notification.Position.MIDDLE,
        ).addThemeVariants(NotificationVariant.LUMO_ERROR)
    }

    private data class InstructionSegment(val text: String, val bold: Boolean = false)

    private fun buildGogInstructions(): Component {
        var activePopup: VerticalLayout? = null

        fun openPopup(popup: VerticalLayout) {
            if (activePopup !== popup) {
                activePopup?.isVisible = false
            }
            activePopup = popup
        }

        val line1 = buildInstructionLine(
            listOf(
                InstructionSegment(getTranslation("ucp.accountLinking.gog.instructions.line1.number") + " ", true),
                InstructionSegment(getTranslation("ucp.accountLinking.gog.instructions.line1.text") + " "),
                InstructionSegment(getTranslation("ucp.accountLinking.gog.instructions.line1.highlight"), true),
            ),
            getTranslation("ucp.accountLinking.gog.instructions.help.public.title"),
            getTranslation("ucp.accountLinking.gog.instructions.help.public.text"),
            getTranslation("ucp.accountLinking.gog.instructions.help.public.aria"),
            ::openPopup,
        )
        val line2 = buildInstructionLine(
            listOf(
                InstructionSegment(getTranslation("ucp.accountLinking.gog.instructions.line2.number") + " ", true),
                InstructionSegment(getTranslation("ucp.accountLinking.gog.instructions.line2.text") + " "),
                InstructionSegment(
                    getTranslation("ucp.accountLinking.gog.instructions.line2.highlight") + " ",
                    true,
                ),
                InstructionSegment(getTranslation("ucp.accountLinking.gog.instructions.line2.suffix")),
            ),
            getTranslation("ucp.accountLinking.gog.instructions.help.aboutYou.title"),
            getTranslation("ucp.accountLinking.gog.instructions.help.aboutYou.text"),
            getTranslation("ucp.accountLinking.gog.instructions.help.aboutYou.aria"),
            ::openPopup,
        )
        val line3 = buildInstructionText(
            listOf(
                InstructionSegment(getTranslation("ucp.accountLinking.gog.instructions.line3.number") + " ", true),
                InstructionSegment(getTranslation("ucp.accountLinking.gog.instructions.line3.text") + " "),
                InstructionSegment(getTranslation("ucp.accountLinking.gog.verify"), true),
            ),
        )
        val line4 = buildInstructionText(
            listOf(
                InstructionSegment(getTranslation("ucp.accountLinking.gog.instructions.line4.number") + " ", true),
                InstructionSegment(getTranslation("ucp.accountLinking.gog.instructions.line4.text")),
            ),
        )
        return VerticalLayout(line1, line2, line3, line4).apply {
            isPadding = false
            isSpacing = true
            setWidthFull()
            style.set("overflow", "visible")
        }
    }

    private fun buildInstructionText(segments: List<InstructionSegment>): Component {
        return Paragraph().apply {
            style.set("margin", "0")
            style.set("white-space", "pre-wrap")
            segments.forEach { segment ->
                add(
                    Span(segment.text).apply {
                        if (segment.bold) {
                            style.set("font-weight", "bold")
                        }
                        style.set("display", "inline")
                    },
                )
            }
        }
    }

    private fun buildInstructionLine(
        segments: List<InstructionSegment>,
        tooltipTitle: String,
        tooltipText: String,
        helpButtonAriaLabel: String,
        onOpenPopup: (VerticalLayout) -> Unit,
    ): Component {
        val popup = buildInstructionPopup(tooltipTitle, tooltipText)
        val helpButton = Button(VaadinIcon.QUESTION_CIRCLE_O.create()) {
            val show = !popup.isVisible
            if (show) {
                onOpenPopup(popup)
            }
            popup.isVisible = show
        }.apply {
            element.setAttribute("aria-label", helpButtonAriaLabel)
            style.set("min-width", "2rem")
            style.set("height", "2rem")
            style.set("width", "2rem")
            style.set("border-radius", "50%")
            style.set("padding", "0")
            style.set("line-height", "1")
            style.set("font-size", "1rem")
            style.set("box-sizing", "border-box")
        }
        val popupWrapper = Div(helpButton, popup).apply {
            style.set("position", "relative")
            style.set("display", "inline-flex")
            style.set("align-items", "flex-start")
        }
        val instructionText = buildInstructionText(segments)
        instructionText.style.set("min-width", "0")
        return HorizontalLayout(instructionText, popupWrapper).apply {
            isPadding = false
            isSpacing = true
            defaultVerticalComponentAlignment = FlexComponent.Alignment.CENTER
            setWidthFull()
            expand(instructionText)
            style.set("overflow", "visible")
        }
    }

    private fun buildInstructionPopup(title: String, text: String): VerticalLayout {
        return VerticalLayout().apply {
            isPadding = true
            isSpacing = false
            style.set("border", "1px solid var(--lumo-contrast-20pct)")
            style.set("border-radius", "var(--lumo-border-radius-s)")
            style.set("background-color", "var(--lumo-base-color)")
            style.set("box-shadow", "var(--lumo-box-shadow-s)")
            style.set("width", "18rem")
            style.set("max-width", "calc(100vw - 2rem)")
            style.set("box-sizing", "border-box")
            style.set("font-size", "var(--lumo-font-size-s)")
            style.set("margin-top", "0")
            // Below the button and to its left: a dialog cuts off what is right of it
            style.set("right", "0")
            style.set("top", "calc(100% + 0.5rem)")
            style.set("position", "absolute")
            style.set("z-index", "10")
            isVisible = false
            add(
                Span(title).apply {
                    style.set("font-weight", "600")
                    style.set("font-size", "var(--lumo-font-size-s)")
                },
            )
            add(
                Paragraph(text).apply {
                    style.set("margin", "0")
                    style.set("font-size", "var(--lumo-font-size-s)")
                    style.set("white-space", "pre-line")
                },
            )
        }
    }
}
