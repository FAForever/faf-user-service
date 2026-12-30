package com.faforever.userservice.ui.view.registration

import com.faforever.userservice.backend.account.EmailStatusResponse
import com.faforever.userservice.backend.account.RegistrationService
import com.faforever.userservice.backend.account.SteamSignInService
import com.faforever.userservice.backend.account.UsernameStatus
import com.faforever.userservice.backend.account.UsernameValidator
import com.faforever.userservice.backend.altcha.AltchaService
import com.faforever.userservice.backend.ucp.UcpGogLinkService
import com.faforever.userservice.backend.url.FafUrls
import com.faforever.userservice.config.FafProperties
import com.faforever.userservice.ui.component.Altcha
import com.faforever.userservice.ui.component.FafLogo
import com.faforever.userservice.ui.component.FontAwesomeIcon
import com.faforever.userservice.ui.component.GogVerification
import com.faforever.userservice.ui.component.SocialIcons
import com.faforever.userservice.ui.layout.CardLayout
import com.faforever.userservice.ui.layout.CompactHorizontalLayout
import com.faforever.userservice.ui.layout.CompactVerticalLayout
import com.vaadin.flow.component.Text
import com.vaadin.flow.component.UI
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.button.ButtonVariant
import com.vaadin.flow.component.checkbox.Checkbox
import com.vaadin.flow.component.dialog.Dialog
import com.vaadin.flow.component.html.Anchor
import com.vaadin.flow.component.html.Div
import com.vaadin.flow.component.html.H2
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.orderedlayout.FlexComponent
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.component.textfield.TextField
import com.vaadin.flow.data.binder.Binder
import com.vaadin.flow.data.validator.EmailValidator
import com.vaadin.flow.data.value.ValueChangeMode
import com.vaadin.flow.router.BeforeEnterEvent
import com.vaadin.flow.router.BeforeEnterObserver
import com.vaadin.flow.router.Route
import com.vaadin.flow.server.VaadinSession
import java.util.UUID

@Route("/register", layout = CardLayout::class)
class RegisterView(
    private val registrationService: RegistrationService,
    private val altchaService: AltchaService,
    private val steamSignInService: SteamSignInService,
    private val ucpGogLinkService: UcpGogLinkService,
    fafProperties: FafProperties,
    fafUrls: FafUrls,
) :
    CompactVerticalLayout(), BeforeEnterObserver {
    companion object {
        private const val STEAM_STATE_SESSION_ATTR = "register.steamState"
        private const val GOG_TOKEN_SESSION_ATTR = "register.gogToken"
    }

    class RegistrationInfo {
        var username: String = ""
        var email: String = ""
        var termsOfService: Boolean = false
        var privacyPolicy: Boolean = false
        var rules: Boolean = false
        var altchaToken: String? = null
    }

    private val username =
        TextField(null, getTranslation("register.username")).apply {
            setWidthFull()
            valueChangeMode = ValueChangeMode.LAZY
        }
    private val email =
        TextField(null, getTranslation("register.email")).apply {
            setWidthFull()
            valueChangeMode = ValueChangeMode.LAZY
        }

    private var steamId: String? = null
    private var gogUsername: String? = null
    private val ownershipInfo = Div(getTranslation("register.ownership.info")).apply {
        setWidthFull()
        addClassName("device-info")
    }
    private val steamButton =
        Button(getTranslation("register.steam.action")) { goToSteam() }.apply {
            setWidthFull()
            // Not Steam's own picture: it would tell Steam about everybody who opens this page
            icon = FontAwesomeIcon().apply { addClassNames("fab", "fa-steam") }
        }
    private val gogButton =
        Button(getTranslation("register.gog.action")) { openGogDialog() }.apply { setWidthFull() }

    private val submit =
        Button(getTranslation("register.action")) { register() }.apply {
            isEnabled = false
            addThemeVariants(ButtonVariant.LUMO_PRIMARY)
            setWidthFull()
        }

    private val binder = Binder(RegistrationInfo::class.java)
    private val altcha = Altcha("/altcha/challenge")

    init {

        val termsOfService = Checkbox(false).apply {
            addClassName("policy-checkbox")
        }
        val privacyPolicy = Checkbox(false).apply {
            addClassName("policy-checkbox")
        }
        val rules = Checkbox(false).apply {
            addClassName("policy-checkbox")
        }

        val formHeaderLeft = FafLogo()
        val formHeaderRight = H2(getTranslation("register.title"))
        val formHeader =
            HorizontalLayout(formHeaderLeft, formHeaderRight).apply {
                justifyContentMode = FlexComponent.JustifyContentMode.CENTER
                alignItems = FlexComponent.Alignment.CENTER
                setId("form-header")
                setWidthFull()
            }

        add(formHeader)

        val readAndAgree = getTranslation("register.readAndAgree") + " "
        val termsOfServiceLayout =
            CompactHorizontalLayout(
                termsOfService,
                Div(
                    Text(readAndAgree),
                    Anchor(
                        fafUrls.termsOfServiceUrl(),
                        getTranslation("register.termsOfService"),
                    ).apply { addClassName("policy-link") },
                ),
            )
        val privacyPolicyLayout =
            CompactHorizontalLayout(
                privacyPolicy,
                Div(
                    Text(
                        readAndAgree,
                    ),
                    Anchor(
                        fafUrls.privacyStatementUrl(),
                        getTranslation("register.privacy"),
                    ).apply { addClassName("policy-link") },
                ),
            )
        val rulesLayout =
            CompactHorizontalLayout(
                rules,
                Div(
                    Text(readAndAgree),
                    Anchor(
                        fafUrls.rulesUrl(),
                        getTranslation("register.rules"),
                    ).apply { addClassName("policy-link") },
                ),
            )

        add(ownershipInfo, steamButton, gogButton)
        add(username, email, termsOfServiceLayout, privacyPolicyLayout, rulesLayout)

        if (fafProperties.altcha().enabled()) {
            add(altcha)
        }

        add(submit)

        val footer =
            VerticalLayout(SocialIcons()).apply {
                alignItems = FlexComponent.Alignment.CENTER
            }

        add(footer)

        binder.forField(username).asRequired(getTranslation("register.username.required"))
            .withValidator(UsernameValidator::startsWithLetter, getTranslation("register.username.startsWithLetter"))
            .withValidator(UsernameValidator::hasValidLength, getTranslation("register.username.size"))
            .withValidator(
                UsernameValidator::containsOnlyAllowedCharacters,
                getTranslation("register.username.alphanumeric"),
            ).withValidator(
                { username -> registrationService.usernameAvailable(username) == UsernameStatus.USERNAME_AVAILABLE },
                getTranslation("register.username.taken"),
            ).bind("username")

        binder.forField(email).withValidator(EmailValidator(getTranslation("register.email.invalid"))).withValidator(
            { email -> registrationService.emailAvailable(email) !is EmailStatusResponse.EmailBlackListed },
            getTranslation("register.email.blacklisted"),
        ).bind("email")

        binder.forField(termsOfService).asRequired(getTranslation("register.acknowledge.terms")).bind("termsOfService")

        binder.forField(privacyPolicy).asRequired(getTranslation("register.acknowledge.privacy")).bind("privacyPolicy")

        binder.forField(rules).asRequired(getTranslation("register.acknowledge.rules")).bind("rules")

        if (fafProperties.altcha().enabled()) {
            binder.forField(altcha).withValidator(
                { token -> altchaService.isPayloadSignatureValid(token) },
                getTranslation("register.altcha.invalid"),
            ).bind("altchaToken")
        }

        binder.addStatusChangeListener { submit.isEnabled = it.binder.isValid }
    }

    private fun goToSteam() {
        val state = UUID.randomUUID().toString()
        VaadinSession.getCurrent().setAttribute(STEAM_STATE_SESSION_ATTR, state)
        UI.getCurrent().page.setLocation(steamSignInService.buildSteamUrl(null, state))
    }

    private fun openGogDialog() {
        // Kept for the session, so that it is still the one in the profile when the page is loaded again
        val session = VaadinSession.getCurrent()
        val token = session.getAttribute(GOG_TOKEN_SESSION_ATTR) as? String
            ?: ucpGogLinkService.buildRegistrationToken().also { session.setAttribute(GOG_TOKEN_SESSION_ATTR, it) }

        Dialog().apply {
            headerTitle = getTranslation("register.gog.action")
            width = "36rem"
            add(
                GogVerification(token, { ucpGogLinkService.check(it, token) }) {
                    gogUsername = it
                    ownershipInfo.text = getTranslation("register.gog.confirmed")
                    hideOwnershipButtons()
                    close()
                },
            )
            open()
        }
    }

    private fun hideOwnershipButtons() {
        steamButton.isVisible = false
        gogButton.isVisible = false
    }

    override fun beforeEnter(event: BeforeEnterEvent) {
        val token = event.location.queryParameters.parameters[SteamSignInService.TOKEN_PARAM]?.firstOrNull() ?: return
        val session = VaadinSession.getCurrent()
        val confirmedId = steamSignInService.readSteamId(
            token,
            session.getAttribute(STEAM_STATE_SESSION_ATTR) as? String,
        )
        session.setAttribute(STEAM_STATE_SESSION_ATTR, null)

        ownershipInfo.text = getTranslation(
            when (confirmedId?.let { registrationService.steamStatus(it) }) {
                null -> "login.steam.failed"
                RegistrationService.SteamStatus.ALREADY_LINKED -> "register.steam.alreadyLinked"
                RegistrationService.SteamStatus.NO_GAME_OWNERSHIP -> "ucp.accountLinking.result.noGameOwnership"
                RegistrationService.SteamStatus.AVAILABLE -> {
                    steamId = confirmedId
                    hideOwnershipButtons()
                    "register.steam.confirmed"
                }
            },
        )
    }

    private fun register() {
        val validationStatus = binder.validate()
        if (validationStatus.hasErrors()) {
            return
        }

        if (!altchaService.verifyPayload(altcha.value)) {
            return
        }

        registrationService.register(username.value, email.value, steamId, gogUsername)

        Dialog().apply {
            add(H2(getTranslation("register.success")))
            add(Span(getTranslation("register.success.details", email.value)))
            isCloseOnOutsideClick = false
            open()
        }

        binder.readBean(null)
    }
}
