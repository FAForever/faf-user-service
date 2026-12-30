package com.faforever.userservice.backend.messaging

import io.smallrye.reactive.messaging.json.JsonMapping
import jakarta.enterprise.context.ApplicationScoped
import tools.jackson.databind.json.JsonMapper
import java.lang.reflect.Type

/**
 * Enables the built-in JSON conversion of the SmallRye connectors for incoming messages.
 *
 * Can be replaced by the smallrye-reactive-messaging-jackson module once that supports Jackson 3.
 */
@ApplicationScoped
class Jackson3JsonMapping(
    private val jsonMapper: JsonMapper,
) : JsonMapping {
    override fun toJson(value: Any?): String = jsonMapper.writeValueAsString(value)

    override fun <T : Any?> fromJson(str: String, type: Class<T>): T = jsonMapper.readValue(str, type)

    override fun <T : Any?> fromJson(str: String, type: Type): T =
        jsonMapper.readValue(str, jsonMapper.constructType(type))
}
