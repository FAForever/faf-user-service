package com.faforever.userservice.ui.view.oauth2

import com.faforever.userservice.backend.account.LoginResult
import com.faforever.userservice.backend.account.SteamSignInService
import com.faforever.userservice.backend.hydra.HydraService
import com.faforever.userservice.backend.hydra.LoginResponse
import com.faforever.userservice.backend.hydra.NoChallengeException
import com.faforever.userservice.backend.security.VaadinIpService
import com.faforever.userservice.backend.tos.TosService
import com.faforever.userservice.backend.url.FafUrls
import com.faforever.userservice.config.FafProperties
import com.faforever.userservice.ui.component.FontAwesomeIcon
import com.faforever.userservice.ui.component.LogoHeader
import com.faforever.userservice.ui.component.SocialIcons
import com.faforever.userservice.ui.layout.CardLayout
import com.faforever.userservice.ui.layout.CompactVerticalLayout
import com.vaadin.flow.component.Key
import com.vaadin.flow.component.UI
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.button.ButtonVariant
import com.vaadin.flow.component.dialog.Dialog
import com.vaadin.flow.component.html.Anchor
import com.vaadin.flow.component.html.Div
import com.vaadin.flow.component.html.IFrame
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.orderedlayout.FlexComponent
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.component.textfield.PasswordField
import com.vaadin.flow.component.textfield.TextField
import com.vaadin.flow.router.BeforeEnterEvent
import com.vaadin.flow.router.BeforeEnterObserver
import com.vaadin.flow.router.Location
import com.vaadin.flow.router.QueryParameters
import com.vaadin.flow.router.Route
import com.vaadin.flow.server.VaadinSession
import java.net.URI
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.UUID

@Route("/oauth2/login", layout = CardLayout::class)
class LoginView(
    private val hydraService: HydraService,
    private val vaadinIpService: VaadinIpService,
    private val fafProperties: FafProperties,
    private val fafUrls: FafUrls,
    private val tosService: TosService,
    private val steamSignInService: SteamSignInService,
) : CompactVerticalLayout(), BeforeEnterObserver {
    companion object {
        private const val STEAM_STATE_SESSION_ATTR = "oauth2.steamState"
    }

    private val footer = VerticalLayout().apply {
        val passwordReset = Anchor(fafProperties.account().passwordResetUrl(), getTranslation("login.forgotPassword"))
        val registerAccount =
            Anchor(fafProperties.account().registerAccountUrl(), getTranslation("login.registerAccount"))

        val links = HorizontalLayout(passwordReset, registerAccount).apply {
            addClassNames("pipe-separated")
        }

        add(links)
        add(SocialIcons())
        alignItems = FlexComponent.Alignment.CENTER
    }
    private val header = LogoHeader().apply {
        setTitle(getTranslation("login.welcomeBack"))
    }

    private val deviceInfo = Div().apply {
        isVisible = false
        setWidthFull()
        addClassName("device-info")
    }

    private val errorMessage = Span()
    private val errorLayout = HorizontalLayout().apply {
        isVisible = false
        alignItems = FlexComponent.Alignment.CENTER
        setVerticalComponentAlignment(FlexComponent.Alignment.CENTER)
        setWidthFull()
        addClassName("error")
        add(FontAwesomeIcon().apply { addClassNames("fas fa-exclamation-triangle") })
        errorMessage.style.set("white-space", "pre-line")
        add(errorMessage)
    }

    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatterBuilder().append(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
            .append(DateTimeFormatter.ofPattern(" HH:mm")).appendLiteral(" (UTC)").toFormatter(UI.getCurrent().locale)

    private val usernameOrEmail = TextField(null, getTranslation("login.usernameOrEmail")).apply {
        setWidthFull()
    }
    private val password = PasswordField(null, getTranslation("login.password")).apply {
        setWidthFull()
        addKeyUpListener {
            if (it.key.equals(Key.ENTER)) {
                login()
            }
        }
    }

    private val submit = Button(getTranslation("login.loginAction")) { login() }.apply {
        setWidthFull()
        addThemeVariants(ButtonVariant.LUMO_PRIMARY)
    }
    private val submitViaSteam = Button(getTranslation("login.steam.action")) { goToSteam() }.apply {
        setWidthFull()
        // Not Steam's own picture: it would tell Steam about everybody who opens this page
        icon = FontAwesomeIcon().apply { addClassNames("fab", "fa-steam") }
    }
    private val loginLayout = CompactVerticalLayout(usernameOrEmail, password, submit, submitViaSteam).apply {
        width = "100%"
    }

    private lateinit var challenge: String

    init {
        add(header)
        add(deviceInfo)
        add(errorLayout)
        add(loginLayout)
        add(footer)
    }

    fun login() {
        val ipAddress = vaadinIpService.getRealIp()
        showResponse(hydraService.login(challenge, usernameOrEmail.value, password.value, ipAddress))
    }

    private fun goToSteam() {
        val state = UUID.randomUUID().toString()
        VaadinSession.getCurrent().setAttribute(STEAM_STATE_SESSION_ATTR, state)
        UI.getCurrent().page.setLocation(steamSignInService.buildSteamUrl(challenge, state))
    }

    private fun loginViaSteam(token: String) {
        val session = VaadinSession.getCurrent()
        val state = session.getAttribute(STEAM_STATE_SESSION_ATTR) as? String
        session.setAttribute(STEAM_STATE_SESSION_ATTR, null)

        val steamId = steamSignInService.readSteamId(token, state)
        if (steamId == null) {
            showError(getTranslation("login.steam.failed"))
        } else {
            showResponse(hydraService.loginViaSteam(challenge, steamId, vaadinIpService.getRealIp()))
        }
    }

    private fun showResponse(loginResponse: LoginResponse) {
        when (loginResponse) {
            is LoginResponse.FailedLogin -> displayErrorMessage(loginResponse.recoverableLoginFailure)
            is LoginResponse.RejectedLogin -> displayRejectedMessage(loginResponse.unrecoverableLoginFailure)
            is LoginResponse.SuccessfulLogin -> onSuccessfulLogin(loginResponse)
        }
    }

    private fun onSuccessfulLogin(loginResponse: LoginResponse.SuccessfulLogin) {
        val userId = loginResponse.userId.toInt()
        val hasUserAcceptedLatestTos = tosService.hasUserAcceptedLatestTos(userId)
        val redirectUri = loginResponse.redirectTo.uri

        if (!hasUserAcceptedLatestTos) {
            showTosConsentModal(redirectUri, userId)
        } else {
            redirectToUrl(redirectUri)
        }
    }

    private fun showTosConsentModal(redirectUri: URI, userId: Int) {
        val modalDialog = Dialog().apply {
            headerTitle = getTranslation("login.tos.dialogTitle")
            width = "70%"
            height = "90%"
            isCloseOnEsc = false
            isCloseOnOutsideClick = false
        }

        val iframe = IFrame(fafUrls.termsOfServiceUrl()).apply {
            width = "100%"
            height = "90%"
        }

        val acceptButton = Button(getTranslation("login.tos.dialogAcceptBtn")) {
            modalDialog.close()
            onTosAccept(userId, redirectUri)
        }.apply { addThemeVariants(ButtonVariant.LUMO_PRIMARY) }

        val declineButton = Button(getTranslation("login.tos.dialogDeclineBtn")) { onTosDecline() }
        val buttonLayout = HorizontalLayout(acceptButton, declineButton).apply {
            justifyContentMode = FlexComponent.JustifyContentMode.END
        }

        modalDialog.add(iframe, buttonLayout)
        modalDialog.open()
    }

    private fun onTosAccept(userId: Int, redirectUri: URI) {
        tosService.acceptLatestTos(userId)
        redirectToUrl(redirectUri)
    }

    private fun onTosDecline() {
        Dialog().apply {
            add(Span(getTranslation("login.tos.notAcceptedMsg")))
            open()
        }
    }

    private fun redirectToUrl(redirectUri: URI) {
        UI.getCurrent().page.setLocation(redirectUri)
    }

    private fun displayErrorMessage(loginError: LoginResult.RecoverableLoginFailure) {
        val message = when (loginError) {
            is LoginResult.RecoverableLoginOrCredentialsMismatch -> getTranslation("login.badCredentials")
            is LoginResult.SteamAccountNotLinked ->
                getTranslation("login.steam.notLinked") + " " + fafUrls.accountLinkUrl()
            is LoginResult.ThrottlingActive -> getTranslation("login.throttled")
            is LoginResult.MissedBan -> {
                val startTime = loginError.startTime.atZoneSameInstant(ZoneOffset.UTC).format(dateTimeFormatter)
                val endTime = loginError.endTime.atZoneSameInstant(ZoneOffset.UTC).format(dateTimeFormatter)
                val intro = getTranslation("ban.missed.intro", startTime, endTime)
                val reason = "${getTranslation("ban.reason")} ${loginError.reason}"
                val explanation = getTranslation("ban.missed")
                "$intro\n$reason\n$explanation"
            }
        }
        showError(message)
    }

    private fun showError(message: String) {
        errorMessage.text = message
        errorLayout.isVisible = true
    }

    private fun displayRejectedMessage(loginError: LoginResult.UnrecoverableLoginFailure) {
        loginLayout.isVisible = false
        footer.isVisible = false
        errorLayout.isVisible = true

        when (loginError) {
            is LoginResult.UserNoGameOwnership -> {
                header.setTitle(getTranslation("verification.title"))
                errorMessage.text =
                    getTranslation("verification.reason") + " " + fafUrls.accountLinkUrl()
            }

            is LoginResult.TechnicalError -> {
                header.setTitle(getTranslation("title.technicalError"))
                errorMessage.text = getTranslation("login.technicalError")
            }

            is LoginResult.UserBanned -> {
                header.setTitle(getTranslation("ban.title"))
                val expiration = loginError.expiresAt?.atZoneSameInstant(ZoneOffset.UTC)?.format(dateTimeFormatter)
                    ?: getTranslation("ban.permanent")
                val expirationText = "${getTranslation("ban.expiration")} $expiration."
                val reason = "${getTranslation("ban.reason")} ${loginError.reason}"
                errorMessage.text = "$expirationText $reason"
            }
        }
    }

    override fun beforeEnter(event: BeforeEnterEvent) {
        val params = event.location.queryParameters.parameters
        val possibleChallenge = params["login_challenge"]?.firstOrNull()
            ?: throw NoChallengeException()

        challenge = possibleChallenge
        hydraService.getLoginRequest(challenge)

        // Device flow: the user code is either already in the URL (e.g. on a page refresh) or was
        // carried across the Hydra round-trip in the session on the first entry.
        val userCode = params["user_code"]?.firstOrNull()?.takeUnless { it.isBlank() }
            ?: consumeDeviceUserCodeFromSession()?.also { code ->
                // Reflect the code in the URL so it survives a page refresh, updating the browser
                // location in place rather than triggering another navigation round-trip.
                event.ui.page.history.replaceState(
                    null,
                    Location(
                        "oauth2/login",
                        QueryParameters.simple(mapOf("login_challenge" to challenge, "user_code" to code)),
                    ),
                )
            }

        if (userCode != null) {
            showDeviceInfo(userCode)
        }

        params[SteamSignInService.TOKEN_PARAM]?.firstOrNull()?.let { loginViaSteam(it) }
    }

    private fun consumeDeviceUserCodeFromSession(): String? {
        val session = VaadinSession.getCurrent() ?: return null
        val userCode = session.getAttribute(DeviceLoginView.DEVICE_USER_CODE_SESSION_ATTR) as? String
        session.setAttribute(DeviceLoginView.DEVICE_USER_CODE_SESSION_ATTR, null)
        return userCode?.takeUnless { it.isBlank() }
    }

    private fun showDeviceInfo(userCode: String) {
        val label = Span(getTranslation("device-login.confirm") + " ")
        val code = Span(userCode).apply { style.set("font-weight", "bold") }
        deviceInfo.removeAll()
        deviceInfo.add(label, code)
        deviceInfo.isVisible = true
    }
}
