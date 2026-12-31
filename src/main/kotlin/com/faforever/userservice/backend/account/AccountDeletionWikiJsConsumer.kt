package com.faforever.userservice.backend.account

import com.faforever.userservice.config.FafProperties
import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.reactive.messaging.Incoming
import org.eclipse.microprofile.rest.client.inject.RestClient
import org.slf4j.LoggerFactory

@ApplicationScoped
class AccountDeletionWikiJsConsumer(
    private val fafProperties: FafProperties,
    @RestClient private val wikiJsClient: WikiJsClient,
) {
    companion object {
        private val LOG = LoggerFactory.getLogger(AccountDeletionWikiJsConsumer::class.java)
    }

    @Incoming("account-deletion-wikijs")
    fun handle(event: AccountDeletedEvent) {
        if (!fafProperties.account().accountDeletion().externalConsumersEnabled()) {
            LOG.info("Skipping WikiJS account deletion because external account deletion consumers are disabled.")
            return
        }

        require(event.userId > 0) { "Invalid FAF id for Wiki.js deactivation" }

        // The FAF OIDC adapter reserves this alias for the player's immutable Hydra subject.
        // Leave it in place so retries and later sign-ins still resolve to the disabled account.
        val email = "faf-${event.userId}@users.faforever.invalid"
        val result = wikiJsClient.search(email)

        // Wiki.js filters both names and emails by substring. An incomplete result is ambiguous.
        check(result.total == result.users.size) { "Incomplete Wiki.js user search for FAF id ${event.userId}" }
        val matches = result.users.filter { it.email == email }
        if (matches.isEmpty()) {
            LOG.info("No Wiki.js account for FAF id {}", event.userId)
            return
        }

        val id = matches.single().id
        val user = wikiJsClient.getUser(id)
        val link = user.auth.singleOrNull { it.strategyKey == "faf-hydra" }?.config
        check(
            user.id == id && !user.isSystem && user.email == email &&
                link?.id == event.userId.toString() && link.email == email,
        ) { "Wiki.js identity mismatch for FAF id ${event.userId}" }

        // Deactivation also ends existing sessions. Keep the UUID and all authored content.
        check(wikiJsClient.update(id, WikiJsDeactivation()).ok) {
            "Wiki.js did not confirm deactivation for FAF id ${event.userId}"
        }
        // Wiki.js 3.14 only exposes avatar removal to the account owner. Flag for manual cleanup.
        check(!user.hasAvatar) { "Wiki.js avatar requires manual removal for FAF id ${event.userId}" }
        LOG.info("Deactivated Wiki.js account for FAF id {}", event.userId)
    }
}
