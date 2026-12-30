package com.faforever.userservice.backend.ucp

import com.faforever.userservice.backend.domain.AccountLink
import com.faforever.userservice.backend.domain.AccountLinkRepository
import com.faforever.userservice.backend.domain.LinkedServiceType
import com.faforever.userservice.backend.gog.GogService
import com.faforever.userservice.config.FafProperties
import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.util.UUID

@ApplicationScoped
class UcpGogLinkService(
    private val gogService: GogService,
    private val accountLinkRepository: AccountLinkRepository,
    private val fafProperties: FafProperties,
) {
    companion object {
        private val LOG: Logger = LoggerFactory.getLogger(UcpGogLinkService::class.java)
        private const val MIN_GOG_USERNAME_LENGTH = 1
        private const val MAX_GOG_USERNAME_LENGTH = 18
        private const val REGISTRATION_TOKEN_LENGTH = 13 // 48 random bits, short enough for one line
        private val GOG_USERNAME_PATTERN = Regex("[a-zA-Z0-9._-]+")
    }

    sealed interface LinkResult {
        data object Success : LinkResult
        data object Failed : LinkResult
        data object InvalidUsername : LinkResult
        data object ProfileTokenNotSet : LinkResult
        data object NoGameOwnership : LinkResult
        data object AlreadyLinkedToOther : LinkResult
    }

    fun getStatus(userId: Int): LinkStatus =
        LinkStatus.of(accountLinkRepository.findByUserIdAndType(userId, LinkedServiceType.GOG)?.serviceId)

    fun buildGogToken(userId: Int): String = buildGogToken(userId.toString())

    /** For a player without a FAF account, so without an id. */
    fun buildRegistrationToken(): String = buildGogToken(UUID.randomUUID().toString().take(REGISTRATION_TOKEN_LENGTH))

    private fun buildGogToken(content: String): String = fafProperties.gog().tokenFormat().format(content)

    /** @return a success if the GOG account has [token] in its profile and the game, and nobody has linked it yet */
    @Transactional
    fun check(gogUsername: String, token: String): LinkResult {
        if (gogUsername.length !in MIN_GOG_USERNAME_LENGTH..MAX_GOG_USERNAME_LENGTH ||
            !GOG_USERNAME_PATTERN.matches(gogUsername)
        ) {
            LOG.debug("Rejected GOG account due to invalid username '{}'", gogUsername)
            return LinkResult.InvalidUsername
        }

        if (isLinked(gogUsername)) {
            LOG.debug("Rejected GOG account '{}' because it is already linked to another account", gogUsername)
            return LinkResult.AlreadyLinkedToOther
        }

        if (!gogService.profileContainsToken(gogUsername, token)) {
            LOG.debug("Rejected GOG account '{}' because the profile token was not found", gogUsername)
            return LinkResult.ProfileTokenNotSet
        }

        if (!gogService.ownsForgedAlliance(gogUsername)) {
            LOG.debug("Rejected GOG account '{}' because it does not own Forged Alliance", gogUsername)
            return LinkResult.NoGameOwnership
        }

        return LinkResult.Success
    }

    @Transactional
    fun linkToGog(userId: Int, gogUsername: String): LinkResult {
        val trimmedUsername = gogUsername.trim()
        LOG.info("Linking GOG account '{}' to FAF userId={}", trimmedUsername, userId)

        if (accountLinkRepository.findByUserIdAndType(userId, LinkedServiceType.GOG) != null) {
            LOG.debug("Rejected GOG link for userId={} because the FAF account is already linked", userId)
            return LinkResult.Failed
        }

        val result = check(trimmedUsername, buildGogToken(userId))
        return if (result == LinkResult.Success) finalizeLink(userId, trimmedUsername) else result
    }

    /** Links a GOG account that has passed [check]. */
    @Transactional
    fun finalizeLink(userId: Int, gogUsername: String): LinkResult {
        if (isLinked(gogUsername)) {
            return LinkResult.AlreadyLinkedToOther
        }

        accountLinkRepository.persist(
            AccountLink(
                id = UUID.randomUUID().toString(),
                userId = userId,
                type = LinkedServiceType.GOG,
                serviceId = gogUsername,
                isPublic = false,
                ownership = true,
            ),
        )

        LOG.info("Linked user {} to GOG", userId)
        return LinkResult.Success
    }

    private fun isLinked(gogUsername: String): Boolean =
        accountLinkRepository.findByServiceIdAndType(gogUsername, LinkedServiceType.GOG) != null
}
