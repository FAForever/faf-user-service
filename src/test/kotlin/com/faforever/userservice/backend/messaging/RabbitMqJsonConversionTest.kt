package com.faforever.userservice.backend.messaging

import com.faforever.userservice.backend.account.AccountDeletedEvent
import com.rabbitmq.client.AMQP
import com.rabbitmq.client.Envelope
import io.quarkus.test.junit.QuarkusTest
import io.smallrye.reactive.messaging.rabbitmq.IncomingRabbitMQMessage
import io.smallrye.reactive.messaging.rabbitmq.converter.TypeMessageConverter
import io.vertx.core.json.JsonObject
import jakarta.inject.Inject
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime

@QuarkusTest
class RabbitMqJsonConversionTest {
    @Inject
    private lateinit var converter: TypeMessageConverter

    @Test
    fun convertsPublishedAccountDeletedEvent() {
        val event = AccountDeletedEvent(
            1,
            "testUser",
            "test@example.com",
            OffsetDateTime.parse("2026-09-03T12:00:00.123456+08:00"),
        )
        // Same serialization as in the outgoing RabbitMQ connector
        val body = JsonObject.mapFrom(event).encode().toByteArray()
        val message = IncomingRabbitMQMessage.create(
            Envelope(1, false, "faf-user-service", "request.user.delete"),
            AMQP.BasicProperties.Builder().contentType("application/json").build(),
            body,
            IncomingRabbitMQMessage.BYTE_ARRAY_CONVERTER,
        )

        assertThat(converter.canConvert(message, AccountDeletedEvent::class.java), equalTo(true))

        val converted = converter.convert(message, AccountDeletedEvent::class.java).payload as AccountDeletedEvent

        assertThat(converted.copy(occurredAt = event.occurredAt), equalTo(event))
        assertThat(converted.occurredAt.toInstant(), equalTo(event.occurredAt.toInstant()))
    }
}
