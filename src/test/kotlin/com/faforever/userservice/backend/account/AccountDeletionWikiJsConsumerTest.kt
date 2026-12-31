package com.faforever.userservice.backend.account

import com.faforever.userservice.config.FafProperties
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import tools.jackson.databind.json.JsonMapper
import java.util.UUID

class AccountDeletionWikiJsConsumerTest {
    private val properties = mock<FafProperties>()
    private val deletion = mock<FafProperties.Account.AccountDeletion>()
    private val client = mock<WikiJsClient>()
    private val consumer = AccountDeletionWikiJsConsumer(properties, client)
    private val event = AccountDeletedEvent(123, "someName", "original@example.com")
    private val email = "faf-123@users.faforever.invalid"
    private val id = UUID.randomUUID()
    private val match = WikiJsUser(id, email)
    private val link = WikiJsUserDetail.Provider("faf-hydra", WikiJsUserDetail.Config("123", email))
    private val detail = WikiJsUserDetail(id, email, isSystem = false, hasAvatar = false, auth = listOf(link))

    init {
        val account = mock<FafProperties.Account>()
        whenever(properties.account()).thenReturn(account)
        whenever(account.accountDeletion()).thenReturn(deletion)
        whenever(deletion.externalConsumersEnabled()).thenReturn(true)
    }

    @Test
    fun deactivatesOnlyTheLinkedAccountEvenAfterRenameAndRedelivery() {
        val other = WikiJsUser(UUID.randomUUID(), "x$email")
        whenever(client.search(email)).thenReturn(WikiJsSearchResponse(2, listOf(other, match)))
        whenever(client.getUser(id)).thenReturn(detail)
        whenever(client.update(id, WikiJsDeactivation())).thenReturn(WikiJsUpdateResponse(true))

        consumer.handle(event)
        consumer.handle(event.copy(username = "newName", email = "changed@example.net"))

        verify(client, times(2)).update(id, WikiJsDeactivation())
        verify(client, never()).getUser(other.id)
    }

    @Test
    fun sendsExplicitFalseAndEmptyFieldsButPreservesEmailAndProviderLink() {
        val mapper = JsonMapper.builder().build()
        assertEquals(
            mapper.readTree(
                """{
                    "name":"Deleted User", "handle":"", "isActive":false, "isVerified":false,
                    "groups":[], "meta":{}, "prefs":{}
                }""",
            ),
            mapper.readTree(mapper.writeValueAsString(WikiJsDeactivation())),
        )
    }

    @Test
    fun skipsDisabledConsumerAndRejectsInvalidIds() {
        assertThrows<IllegalArgumentException> { consumer.handle(event.copy(userId = 0)) }
        whenever(deletion.externalConsumersEnabled()).thenReturn(false)
        consumer.handle(event)
        verifyNoInteractions(client)
    }

    @Test
    fun ignoresMissingAccountsAndSubstringMatches() {
        whenever(client.search(email)).thenReturn(
            WikiJsSearchResponse(0, emptyList()),
            WikiJsSearchResponse(1, listOf(match.copy(email = "x$email"))),
        )
        repeat(2) { consumer.handle(event) }
        verify(client, never()).getUser(any())
        verify(client, never()).update(any(), any())
    }

    @Test
    fun rejectsIncompleteAndAmbiguousSearches() {
        whenever(client.search(email)).thenReturn(
            WikiJsSearchResponse(2, listOf(match)),
            WikiJsSearchResponse(2, listOf(match, match.copy(id = UUID.randomUUID()))),
        )
        assertThrows<IllegalStateException> { consumer.handle(event) }
        assertThrows<IllegalArgumentException> { consumer.handle(event) }
        verify(client, never()).update(any(), any())
    }

    @Test
    fun rejectsMismatchedAccountsBeforeUpdating() {
        whenever(client.search(email)).thenReturn(WikiJsSearchResponse(1, listOf(match)))
        val invalid = listOf(
            detail.copy(id = UUID.randomUUID()),
            detail.copy(email = "different@example.org"),
            detail.copy(isSystem = true),
            detail.copy(auth = emptyList()),
            detail.copy(auth = listOf(link, link)),
            detail.copy(auth = listOf(link.copy(strategyKey = "other"))),
            detail.copy(auth = listOf(link.copy(config = link.config.copy(id = "456")))),
            detail.copy(auth = listOf(link.copy(config = link.config.copy(email = "old@example.org")))),
        )
        invalid.forEach {
            whenever(client.getUser(id)).thenReturn(it)
            assertThrows<IllegalStateException> { consumer.handle(event) }
        }
        verify(client, never()).update(any(), any())
    }

    @Test
    fun propagatesFailedUpdatesAndFlagsRemainingAvatarsAfterDisablingLogin() {
        whenever(client.search(email)).thenReturn(WikiJsSearchResponse(1, listOf(match)))
        whenever(client.getUser(id)).thenReturn(detail, detail.copy(hasAvatar = true), detail)
        whenever(client.update(id, WikiJsDeactivation()))
            .thenReturn(WikiJsUpdateResponse(false), WikiJsUpdateResponse(true))
            .thenThrow(IllegalStateException("offline"))

        repeat(3) { assertThrows<IllegalStateException> { consumer.handle(event) } }
        verify(client, times(3)).update(id, WikiJsDeactivation())
    }
}
