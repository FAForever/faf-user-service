package com.faforever.userservice.backend.account

import com.faforever.userservice.backend.security.HmacService
import com.faforever.userservice.config.FafProperties
import com.fasterxml.jackson.annotation.JsonProperty
import jakarta.enterprise.context.ApplicationScoped
import jakarta.ws.rs.GET
import jakarta.ws.rs.PUT
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MultivaluedHashMap
import jakarta.ws.rs.core.MultivaluedMap
import org.eclipse.microprofile.rest.client.annotation.RegisterClientHeaders
import org.eclipse.microprofile.rest.client.ext.ClientHeadersFactory
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient
import java.util.UUID

data class WikiJsSearchResponse(val total: Int, val users: List<WikiJsUser>)

data class WikiJsUser(val id: UUID, val email: String)

data class WikiJsUserDetail(
    val id: UUID,
    val email: String,
    val isSystem: Boolean,
    val hasAvatar: Boolean,
    val auth: List<Provider>,
) {
    data class Provider(val strategyKey: String, val config: Config)
    data class Config(val id: String?, val email: String?)
}

data class WikiJsDeactivation(
    val name: String = "Deleted User",
    val handle: String = "",
    @get:JsonProperty("isActive") val active: Boolean = false,
    @get:JsonProperty("isVerified") val verified: Boolean = false,
    val groups: List<UUID> = emptyList(),
    val meta: Map<String, String> = emptyMap(),
    val prefs: Map<String, String> = emptyMap(),
)

data class WikiJsUpdateResponse(val ok: Boolean)

@ApplicationScoped
class WikiJsClientHeadersFactory(
    private val fafProperties: FafProperties,
    private val hmacService: HmacService,
) : ClientHeadersFactory {
    override fun update(
        incomingHeaders: MultivaluedMap<String, String>,
        clientOutgoingHeaders: MultivaluedMap<String, String>,
    ): MultivaluedMap<String, String> {
        // Local stacks can run without a wiki key. A deletion must still fail if it is missing.
        val token = fafProperties.wikijs().token().filter { it.isNotBlank() }.orElseThrow {
            IllegalStateException("WIKIJS_API_TOKEN is required for Wiki.js deactivation")
        }
        val headers = MultivaluedHashMap<String, String>()
        headers.add(HttpHeaders.AUTHORIZATION, "Bearer $token")

        fafProperties.jwt().hmac()?.let { hmacConfig ->
            headers.add("X-HMAC", hmacService.generateHmacToken(hmacConfig.message(), hmacConfig.secret()))
        }

        return headers
    }
}

@Path("/users")
@ApplicationScoped
@RegisterRestClient(configKey = "wikijs-api")
@RegisterClientHeaders(WikiJsClientHeadersFactory::class)
interface WikiJsClient {
    @GET
    fun search(@QueryParam("filter") email: String): WikiJsSearchResponse

    @GET
    @Path("/{id}")
    fun getUser(@PathParam("id") id: UUID): WikiJsUserDetail

    @PUT
    @Path("/{id}")
    fun update(@PathParam("id") id: UUID, body: WikiJsDeactivation): WikiJsUpdateResponse
}
