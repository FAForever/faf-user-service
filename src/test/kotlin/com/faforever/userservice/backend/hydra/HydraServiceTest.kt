package com.faforever.userservice.backend.hydra

import com.faforever.userservice.backend.account.LoginResult
import com.faforever.userservice.backend.account.LoginService
import com.faforever.userservice.backend.domain.IpAddress
import com.faforever.userservice.backend.domain.UserRepository
import com.faforever.userservice.backend.security.OAuthScope
import io.quarkus.test.InjectMock
import io.quarkus.test.junit.QuarkusTest
import jakarta.inject.Inject
import org.eclipse.microprofile.rest.client.inject.RestClient
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.instanceOf
import org.hamcrest.Matchers.`is`
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import sh.ory.hydra.model.AcceptOAuth2DeviceAuthorizationRequest
import sh.ory.hydra.model.OAuth2Client
import sh.ory.hydra.model.OAuth2LoginRequest
import sh.ory.hydra.model.OAuth2RedirectTo
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpResponse.BodyHandler
import java.time.OffsetDateTime

@QuarkusTest
class HydraServiceTest {
    companion object {
        val ipAddress = IpAddress("127.0.0.1")
        val loginRequest = OAuth2LoginRequest("", OAuth2Client(), "", false, "1")
        val lobbyLoginRequest =
            OAuth2LoginRequest("", OAuth2Client(), "", false, "1", null, null, listOf(OAuthScope.LOBBY))
        val implicitLobbyLoginRequest =
            OAuth2LoginRequest("", OAuth2Client(scope = OAuthScope.LOBBY), "", false, "1")
        val noLobbyLoginRequest =
            OAuth2LoginRequest("", OAuth2Client(scope = OAuthScope.LOBBY), "", false, "1", null, null, listOf("test"))
    }

    @Inject
    private lateinit var hydraService: HydraService

    @InjectMock
    private lateinit var httpClient: HttpClient

    @InjectMock
    @RestClient
    private lateinit var hydraClient: HydraClient

    @InjectMock
    private lateinit var loginService: LoginService

    @InjectMock
    private lateinit var userRepository: UserRepository

    @Test
    fun testLoginThrottling() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(loginRequest)
        whenever(loginService.login(any(), any(), IpAddress(anyString()), any())).thenReturn(
            LoginResult.ThrottlingActive,
        )

        val response = hydraService.login("test", "", "", ipAddress)

        assertThat(response, instanceOf(LoginResponse.FailedLogin::class.java))
        assertThat(
            (response as LoginResponse.FailedLogin).recoverableLoginFailure,
            instanceOf(LoginResult.ThrottlingActive::class.java),
        )
    }

    @Test
    fun testCredentialsMismatch() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(loginRequest)
        whenever(loginService.login(any(), any(), IpAddress(anyString()), any())).thenReturn(
            LoginResult.RecoverableLoginOrCredentialsMismatch,
        )

        val response = hydraService.login("test", "", "", ipAddress)

        assertThat(response, instanceOf(LoginResponse.FailedLogin::class.java))
        assertThat(
            (response as LoginResponse.FailedLogin).recoverableLoginFailure,
            instanceOf(LoginResult.RecoverableLoginOrCredentialsMismatch::class.java),
        )
    }

    @Test
    fun testNoOwnership() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(lobbyLoginRequest)
        whenever(loginService.login(any(), any(), IpAddress(anyString()), any())).thenReturn(
            LoginResult.UserNoGameOwnership,
        )
        whenever(hydraClient.rejectLoginRequest(anyString(), any())).thenReturn(OAuth2RedirectTo("http://localhost"))

        val response = hydraService.login("test", "", "", ipAddress)

        assertThat(response, instanceOf(LoginResponse.RejectedLogin::class.java))
        assertThat(
            (response as LoginResponse.RejectedLogin).unrecoverableLoginFailure,
            instanceOf(LoginResult.UserNoGameOwnership::class.java),
        )
        verify(hydraClient).rejectLoginRequest(anyString(), any())
        verify(httpClient).sendAsync(any(), any<BodyHandler<Void>>())
    }

    @Test
    fun testUserBanned() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(loginRequest)
        whenever(loginService.login(any(), any(), IpAddress(anyString()), any())).thenReturn(
            LoginResult.UserBanned("", OffsetDateTime.MAX),
        )
        whenever(hydraClient.rejectLoginRequest(anyString(), any())).thenReturn(OAuth2RedirectTo("http://localhost"))

        val response = hydraService.login("test", "", "", ipAddress)

        assertThat(response, instanceOf(LoginResponse.RejectedLogin::class.java))
        assertThat(
            (response as LoginResponse.RejectedLogin).unrecoverableLoginFailure,
            instanceOf(LoginResult.UserBanned::class.java),
        )
        verify(hydraClient).rejectLoginRequest(anyString(), any())
        verify(httpClient).sendAsync(any(), any<BodyHandler<Void>>())
    }

    @Test
    fun testTechnicalError() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(loginRequest)
        whenever(loginService.login(any(), any(), IpAddress(anyString()), any())).thenReturn(LoginResult.TechnicalError)
        whenever(hydraClient.rejectLoginRequest(anyString(), any())).thenReturn(OAuth2RedirectTo("http://localhost"))

        val response = hydraService.login("test", "", "", ipAddress)

        assertThat(response, instanceOf(LoginResponse.RejectedLogin::class.java))
        assertThat(
            (response as LoginResponse.RejectedLogin).unrecoverableLoginFailure,
            instanceOf(LoginResult.TechnicalError::class.java),
        )
        verify(hydraClient).rejectLoginRequest(anyString(), any())
        verify(httpClient).sendAsync(any(), any<BodyHandler<Void>>())
    }

    @Test
    fun testSuccess() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(loginRequest)
        whenever(loginService.login(any(), any(), IpAddress(anyString()), any())).thenReturn(
            LoginResult.SuccessfulLogin(1, "test"),
        )
        whenever(hydraClient.acceptLoginRequest(anyString(), any())).thenReturn(OAuth2RedirectTo("http://localhost"))

        val response = hydraService.login("test", "", "", ipAddress)

        assertThat(response, instanceOf(LoginResponse.SuccessfulLogin::class.java))
    }

    @Test
    fun testOwnershipRequiredExplicitRequest() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(lobbyLoginRequest)
        whenever(loginService.login(any(), any(), IpAddress(anyString()), any())).thenReturn(
            LoginResult.SuccessfulLogin(1, ""),
        )
        whenever(hydraClient.acceptLoginRequest(anyString(), any())).thenReturn(OAuth2RedirectTo("http://localhost"))

        hydraService.login("test", "", "", ipAddress)

        verify(loginService).login(any(), any(), IpAddress(anyString()), eq(true))
    }

    @Test
    fun testOwnershipRequiredImplicitRequest() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(implicitLobbyLoginRequest)
        whenever(loginService.login(any(), any(), IpAddress(anyString()), any())).thenReturn(
            LoginResult.SuccessfulLogin(1, ""),
        )
        whenever(hydraClient.acceptLoginRequest(anyString(), any())).thenReturn(OAuth2RedirectTo("http://localhost"))

        hydraService.login("test", "", "", ipAddress)

        verify(loginService).login(any(), any(), IpAddress(anyString()), eq(true))
    }

    @Test
    fun testOwnershipNotRequested() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(noLobbyLoginRequest)
        whenever(loginService.login(any(), any(), IpAddress(anyString()), any())).thenReturn(
            LoginResult.SuccessfulLogin(1, ""),
        )
        whenever(hydraClient.acceptLoginRequest(anyString(), any())).thenReturn(OAuth2RedirectTo("http://localhost"))

        hydraService.login("test", "", "", ipAddress)

        verify(loginService).login(any(), any(), IpAddress(anyString()), eq(false))
    }

    @Test
    fun testOwnershipNotApplicable() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(noLobbyLoginRequest)
        whenever(loginService.login(any(), any(), IpAddress(anyString()), any())).thenReturn(
            LoginResult.SuccessfulLogin(1, ""),
        )
        whenever(hydraClient.acceptLoginRequest(anyString(), any())).thenReturn(OAuth2RedirectTo("http://localhost"))

        hydraService.login("test", "", "", ipAddress)

        verify(loginService).login(any(), any(), IpAddress(anyString()), eq(false))
    }

    @Test
    fun testAcceptDeviceRequest() {
        whenever(hydraClient.acceptDeviceRequest(anyString(), any()))
            .thenReturn(OAuth2RedirectTo("http://localhost/oauth2/login"))

        val result = hydraService.acceptDeviceRequest("challenge", "ABCD2345")

        assertThat(result, instanceOf(DeviceAcceptResult.Accepted::class.java))
        assertThat(
            (result as DeviceAcceptResult.Accepted).redirectTo.uri,
            `is`(URI.create("http://localhost/oauth2/login")),
        )
        verify(hydraClient).acceptDeviceRequest(
            eq("challenge"),
            eq(AcceptOAuth2DeviceAuthorizationRequest(userCode = "ABCD2345")),
        )
    }

    @Test
    fun testAcceptDeviceRequestWithMalformedUserCode() {
        whenever(hydraClient.acceptDeviceRequest(anyString(), any())).thenThrow(HydraBadRequestException("invalid"))

        val result = hydraService.acceptDeviceRequest("challenge", "ABCD2345")

        assertThat(result, `is`(DeviceAcceptResult.InvalidUserCode))
    }

    @Test
    fun testAcceptDeviceRequestWithUnknownUserCode() {
        whenever(hydraClient.acceptDeviceRequest(anyString(), any())).thenThrow(NoChallengeException())

        val result = hydraService.acceptDeviceRequest("challenge", "ABCD2345")

        assertThat(result, `is`(DeviceAcceptResult.InvalidUserCode))
    }

    @Test
    fun testAcceptDeviceRequestOnHandledChallenge() {
        whenever(hydraClient.acceptDeviceRequest(anyString(), any())).thenThrow(GoneException("gone"))

        val result = hydraService.acceptDeviceRequest("challenge", "ABCD2345")

        assertThat(result, `is`(DeviceAcceptResult.FlowFailed))
    }

    @Test
    fun testLoginViaSteam() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(lobbyLoginRequest)
        whenever(loginService.loginViaSteam(eq("76561197960287930"), IpAddress(anyString()), eq(true))).thenReturn(
            LoginResult.SuccessfulLogin(1, "test"),
        )
        whenever(hydraClient.acceptLoginRequest(anyString(), any())).thenReturn(OAuth2RedirectTo("http://localhost"))

        val response = hydraService.loginViaSteam("test", "76561197960287930", ipAddress)

        assertThat(response, instanceOf(LoginResponse.SuccessfulLogin::class.java))
        verify(hydraClient).acceptLoginRequest(anyString(), any())
    }

    @Test
    fun testLoginViaSteamWithoutLinkedUser() {
        whenever(hydraClient.getLoginRequest(any())).thenReturn(loginRequest)
        whenever(loginService.loginViaSteam(any(), IpAddress(anyString()), any())).thenReturn(
            LoginResult.SteamAccountNotLinked,
        )

        val response = hydraService.loginViaSteam("test", "76561197960287930", ipAddress)

        assertThat(response, instanceOf(LoginResponse.FailedLogin::class.java))
    }
}
