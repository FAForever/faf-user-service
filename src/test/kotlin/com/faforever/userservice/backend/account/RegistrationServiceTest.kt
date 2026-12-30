package com.faforever.userservice.backend.account

import com.faforever.userservice.backend.domain.AccountLink
import com.faforever.userservice.backend.domain.AccountLinkRepository
import com.faforever.userservice.backend.domain.DomainBlacklistRepository
import com.faforever.userservice.backend.domain.IpAddress
import com.faforever.userservice.backend.domain.LinkedServiceType
import com.faforever.userservice.backend.domain.NameRecordRepository
import com.faforever.userservice.backend.domain.User
import com.faforever.userservice.backend.domain.UserRepository
import com.faforever.userservice.backend.email.EmailService
import com.faforever.userservice.backend.steam.SteamService
import com.faforever.userservice.backend.tos.TosService
import com.faforever.userservice.backend.url.RequestDomain
import com.faforever.userservice.config.FafProperties
import io.quarkus.mailer.MockMailbox
import io.quarkus.test.InjectMock
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.mockito.InjectSpy
import jakarta.inject.Inject
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.`is`
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentMatchers.anyString
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@QuarkusTest
class RegistrationServiceTest {

    companion object {
        private const val USERNAME = "someUsername"
        private const val EMAIL = "some@email.com"
        private const val PASSWORD = "somePassword"
        private const val STEAM_ID = "76561197960287930"
        private const val GOG_USERNAME = "gogUser"
        private val ipAddress = IpAddress("127.0.0.1")

        private val user = User(1, USERNAME, PASSWORD, EMAIL, null, null)
    }

    @InjectMock
    private lateinit var requestDomain: RequestDomain

    @InjectSpy
    private lateinit var emailService: EmailService

    @Inject
    private lateinit var registrationService: RegistrationService

    @Inject
    private lateinit var mailbox: MockMailbox

    @Inject
    private lateinit var fafProperties: FafProperties

    @InjectMock
    private lateinit var userRepository: UserRepository

    @InjectMock
    private lateinit var nameRecordRepository: NameRecordRepository

    @InjectMock
    private lateinit var domainBlacklistRepository: DomainBlacklistRepository

    @InjectMock
    private lateinit var tosService: TosService

    @InjectMock
    private lateinit var accountLinkRepository: AccountLinkRepository

    @InjectSpy
    private lateinit var steamService: SteamService

    @BeforeEach
    fun setup() {
        mailbox.clear()
        whenever(requestDomain.name).thenReturn("ru.faforever.com")
    }

    @Test
    fun registerSuccess() {
        registrationService.register(USERNAME, EMAIL)

        val sent = mailbox.getMailsSentTo(EMAIL)
        assertThat(sent, hasSize(1))
        val actual = sent[0]
        assertThat(actual.subject, `is`(fafProperties.account().registration().subject()))
    }

    @Test
    fun registerUsernameTaken() {
        whenever(userRepository.existsByUsername(anyString())).thenReturn(true)

        assertThrows<IllegalArgumentException> { registrationService.register(USERNAME, EMAIL) }
    }

    @Test
    fun registerUsernameReserved() {
        whenever(nameRecordRepository.existsByPreviousNameAndChangeTimeAfter(anyString(), any())).thenReturn(true)

        assertThrows<IllegalArgumentException> { registrationService.register(USERNAME, EMAIL) }
    }

    @Test
    fun registerEmailTaken() {
        whenever(userRepository.findByEmail(anyString())).thenReturn(user)
        val newTestUsername = "newUsername"

        registrationService.register(newTestUsername, EMAIL)

        val expectedLink = fafProperties.account().passwordReset().passwordResetInitiateEmailUrlFormat().format(EMAIL)
        verify(emailService, times(1)).sendEmailAlreadyTakenMail(newTestUsername, USERNAME, EMAIL, expectedLink)
    }

    @Test
    fun registerEmailBlacklisted() {
        whenever(domainBlacklistRepository.existsByDomain(anyString())).thenReturn(true)

        assertThrows<IllegalStateException> { registrationService.register(USERNAME, EMAIL) }
    }

    @Test
    fun activateSuccess() {
        registrationService.activate(RegisteredUser(USERNAME, EMAIL), ipAddress, PASSWORD)

        verify(userRepository).persist(any<User>())
        verify(tosService).findLatestTos()

        val sent = mailbox.getMailsSentTo(EMAIL)
        assertThat(sent, hasSize(1))
        val actual = sent[0]
        assertEquals(fafProperties.account().registration().welcomeSubject(), actual.subject)
        assertThat(actual.html, containsString("https://www.ru.faforever.com/account/link"))
    }

    @Test
    fun activateUsernameTaken() {
        whenever(userRepository.existsByUsername(anyString())).thenReturn(true)

        assertThrows<IllegalArgumentException> {
            registrationService.activate(RegisteredUser(USERNAME, EMAIL), ipAddress, PASSWORD)
        }
    }

    @Test
    fun activateUsernameReserved() {
        whenever(nameRecordRepository.existsByPreviousNameAndChangeTimeAfter(anyString(), any())).thenReturn(true)

        assertThrows<IllegalArgumentException> {
            registrationService.activate(RegisteredUser(USERNAME, EMAIL), ipAddress, PASSWORD)
        }
    }

    @Test
    fun activateEmailTaken() {
        whenever(userRepository.findByEmail(anyString())).thenReturn(user)

        assertThrows<IllegalArgumentException> {
            registrationService.activate(RegisteredUser(USERNAME, EMAIL), ipAddress, PASSWORD)
        }
    }

    @Test
    fun activateEmailBlacklisted() {
        whenever(domainBlacklistRepository.existsByDomain(anyString())).thenReturn(true)

        assertThrows<IllegalArgumentException> {
            registrationService.activate(RegisteredUser(USERNAME, EMAIL), ipAddress, PASSWORD)
        }
    }

    private fun registerAndReadToken(steamId: String? = null, gogUsername: String? = null): RegisteredUser {
        val activationUrl = argumentCaptor<String>()
        registrationService.register(USERNAME, EMAIL, steamId, gogUsername)
        verify(emailService).sendActivationMail(eq(USERNAME), eq(EMAIL), activationUrl.capture())
        return registrationService.validateRegistrationToken(activationUrl.firstValue.substringAfter("token="))
    }

    @Test
    fun registerKeepsTheSteamAccountUntilActivation() {
        assertEquals(RegisteredUser(USERNAME, EMAIL, STEAM_ID), registerAndReadToken(STEAM_ID))
    }

    @Test
    fun registerKeepsTheGogAccountUntilActivation() {
        assertEquals(
            RegisteredUser(USERNAME, EMAIL, gogUsername = GOG_USERNAME),
            registerAndReadToken(gogUsername = GOG_USERNAME),
        )
    }

    @Test
    fun registerWithoutAnotherAccount() {
        assertEquals(RegisteredUser(USERNAME, EMAIL, null, null), registerAndReadToken())
    }

    private fun activateAndReadLink(registeredUser: RegisteredUser): AccountLink {
        whenever(userRepository.persist(any<User>())).thenAnswer {
            User::class.java.getDeclaredField("id").apply { isAccessible = true }.set(it.getArgument(0), 7)
        }

        registrationService.activate(registeredUser, ipAddress, PASSWORD)

        val link = argumentCaptor<AccountLink>()
        verify(accountLinkRepository).persist(link.capture())
        assertEquals(7, link.firstValue.userId)
        assertEquals(true, link.firstValue.ownership)
        return link.firstValue
    }

    @Test
    fun activateLinksTheSteamAccount() {
        val link = activateAndReadLink(RegisteredUser(USERNAME, EMAIL, steamId = STEAM_ID))

        assertEquals(LinkedServiceType.STEAM, link.type)
        assertEquals(STEAM_ID, link.serviceId)
    }

    @Test
    fun activateLinksTheGogAccount() {
        val link = activateAndReadLink(RegisteredUser(USERNAME, EMAIL, gogUsername = GOG_USERNAME))

        assertEquals(LinkedServiceType.GOG, link.type)
        assertEquals(GOG_USERNAME, link.serviceId)
    }

    @Test
    fun activateWithoutAnotherAccountLinksNothing() {
        registrationService.activate(RegisteredUser(USERNAME, EMAIL), ipAddress, PASSWORD)

        verify(accountLinkRepository, never()).persist(any<AccountLink>())
    }

    @Test
    fun steamStatus() {
        doReturn(false).whenever(steamService).ownsForgedAlliance(STEAM_ID)
        assertEquals(RegistrationService.SteamStatus.NO_GAME_OWNERSHIP, registrationService.steamStatus(STEAM_ID))

        doReturn(true).whenever(steamService).ownsForgedAlliance(STEAM_ID)
        assertEquals(RegistrationService.SteamStatus.AVAILABLE, registrationService.steamStatus(STEAM_ID))

        // the link of a deleted account has no user any more
        whenever(accountLinkRepository.findByServiceIdAndType(STEAM_ID, LinkedServiceType.STEAM))
            .thenReturn(AccountLink(id = "old", userId = null, type = LinkedServiceType.STEAM, serviceId = STEAM_ID))
        assertEquals(RegistrationService.SteamStatus.ALREADY_LINKED, registrationService.steamStatus(STEAM_ID))
    }
}
