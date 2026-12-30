package com.faforever.userservice.web

import com.faforever.userservice.backend.security.FafPermissionsAugmentor
import com.faforever.userservice.backend.security.FafRole
import com.faforever.userservice.backend.security.OAuthScope
import com.faforever.userservice.config.FafProperties
import com.faforever.userservice.web.util.FafRoleTest
import com.faforever.userservice.web.util.FafScopeTest
import io.quarkus.test.common.http.TestHTTPEndpoint
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.security.TestSecurity
import io.restassured.RestAssured
import jakarta.inject.Inject
import org.hamcrest.Matchers.matchesRegex
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

@QuarkusTest
@TestHTTPEndpoint(CloudflareHmacController::class)
class CloudflareHmacControllerTest {

    @Inject
    private lateinit var fafProperties: FafProperties

    @Nested
    inner class LobbyEndpointTest {
        @Test
        @TestSecurity(authorizationEnabled = false)
        fun canRetrieveAccessUrl() {
            val lobby = fafProperties.lobby()
            RestAssured.given()
                .get("/lobby/access")
                .then()
                .statusCode(200)
                .body("accessUrl", matchesRegex("wss://ws.faforever.com\\?${lobby.accessParam()}=\\d{10}-.{43,}"))
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        @FafRoleTest([FafRole.USER])
        @FafScopeTest([OAuthScope.LOBBY])
        fun canRetrieveAccessUrlWithScopeAndRole() {
            RestAssured.given()
                .get("/lobby/access")
                .then()
                .statusCode(200)
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        @FafScopeTest([OAuthScope.LOBBY])
        fun cannotRetrieveAccessUrlWithOnlyScope() {
            RestAssured.get("/lobby/access").then().statusCode(403)
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        @FafRoleTest([FafRole.USER])
        fun cannotRetrieveAccessUrlWithOnlyRole() {
            RestAssured.get("/lobby/access").then().statusCode(403)
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        fun cannotRetrieveAccessUrlWithNoScopeAndNoRole() {
            RestAssured.get("/lobby/access").then().statusCode(403)
        }

        @Test
        fun cannotRetrieveAccessUrlUnAuthenticated() {
            RestAssured.get("/lobby/access").then().statusCode(401)
        }
    }

    @Nested
    inner class ReplayEndpointTest {
        @Test
        @TestSecurity(authorizationEnabled = false)
        fun canRetrieveAccessUrl() {
            val replay = fafProperties.replay()
            RestAssured.given()
                .get("/replay/access")
                .then()
                .statusCode(200)
                .body("accessUrl", matchesRegex("wss://replay-ws.faforever.com\\?${replay.accessParam()}=\\d{10}-.{43,}"))
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        @FafRoleTest([FafRole.USER])
        @FafScopeTest([OAuthScope.LOBBY])
        fun canRetrieveAccessUrlWithScopeAndRole() {
            RestAssured.given()
                .get("/replay/access")
                .then()
                .statusCode(200)
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        @FafScopeTest([OAuthScope.LOBBY])
        fun cannotRetrieveAccessUrlWithOnlyScope() {
            RestAssured.get("/replay/access").then().statusCode(403)
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        @FafRoleTest([FafRole.USER])
        fun cannotRetrieveAccessUrlWithOnlyRole() {
            RestAssured.get("/replay/access").then().statusCode(403)
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        fun cannotRetrieveAccessUrlWithNoScopeAndNoRole() {
            RestAssured.get("/replay/access").then().statusCode(403)
        }

        @Test
        fun cannotRetrieveAccessUrlUnAuthenticated() {
            RestAssured.get("/replay/access").then().statusCode(401)
        }
    }

    @Nested
    inner class ChatEndpointTest {
        @Test
        @TestSecurity(authorizationEnabled = false)
        fun canRetrieveAccessUrl() {
            val chat = fafProperties.chat()
            RestAssured.given()
                .get("/chat/access")
                .then()
                .statusCode(200)
                .body("accessUrl", matchesRegex("wss://chat.faforever.com\\?${chat.accessParam()}=\\d{10}-.{43,}"))
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        @FafRoleTest([FafRole.USER])
        @FafScopeTest([OAuthScope.LOBBY])
        fun canRetrieveAccessUrlWithScopeAndRole() {
            RestAssured.given()
                .get("/chat/access")
                .then()
                .statusCode(200)
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        @FafScopeTest([OAuthScope.LOBBY])
        fun cannotRetrieveAccessUrlWithOnlyScope() {
            RestAssured.get("/chat/access").then().statusCode(403)
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        @FafRoleTest([FafRole.USER])
        fun cannotRetrieveAccessUrlWithOnlyRole() {
            RestAssured.get("/chat/access").then().statusCode(403)
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        fun cannotRetrieveAccessUrlWithNoScopeAndNoRole() {
            RestAssured.get("/chat/access").then().statusCode(403)
        }

        @Test
        fun cannotRetrieveAccessUrlUnAuthenticated() {
            RestAssured.get("/chat/access").then().statusCode(401)
        }
    }

    @Nested
    inner class RegionalAccessTest {
        @ParameterizedTest
        @CsvSource(
            "ru, user.ru.faforever.com, wss://ws.ru.faforever.com",
            "eu, user.eu.faforever.com, wss://ws.eu.faforever.com",
            "ru, user.faforever.com, wss://ws.faforever.com",
            "global, user.ru.faforever.com, wss://ws.faforever.com",
            "unknown, user.unknown.faforever.com, wss://ws.faforever.com",
        )
        @TestSecurity(authorizationEnabled = false)
        fun regionalGatewayMustMatchHost(region: String, host: String, expectedUrl: String) {
            RestAssured.given()
                .header("Host", host)
                .header("FAF-Region", region)
                .get("/lobby/access")
                .then()
                .statusCode(200)
                .body("accessUrl", matchesRegex("$expectedUrl\\?verify=\\d{10}-.{43,}"))
        }

        @ParameterizedTest
        @CsvSource(
            "lobby, user.ru.faforever.com, wss://ws.ru.faforever.com",
            "replay, user.ru.faforever.com, wss://replay-ws.ru.faforever.com",
            "chat, user.ru.faforever.com, wss://chat.ru.faforever.com",
            "lobby, user.faforever.com, wss://ws.faforever.com",
            "lobby, user.ru.example.org, wss://ws.faforever.com",
        )
        @TestSecurity(authorizationEnabled = false)
        fun accessUrlIsInTheRegionOfTheRequest(service: String, host: String, expectedUrl: String) {
            RestAssured.given()
                .header("Host", host)
                .get("/$service/access")
                .then()
                .statusCode(200)
                .body("accessUrl", matchesRegex("$expectedUrl\\?verify=\\d{10}-.{43,}"))
        }
    }

    @Nested
    inner class ChallengeEndpointTest {
        @Test
        @TestSecurity(authorizationEnabled = false)
        fun canRetrieveToken() {
            RestAssured.given()
                .get("/challenge/token")
                .then()
                .statusCode(200)
                .body("token", matchesRegex("\\d{10}-.{43,}"))
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        @FafRoleTest([FafRole.USER])
        fun canRetrieveTokenWithRole() {
            RestAssured.given()
                .get("/challenge/token")
                .then()
                .statusCode(200)
        }

        @Test
        @TestSecurity(user = "test", augmentors = [FafPermissionsAugmentor::class])
        fun cannotRetrieveTokenWithNoRole() {
            RestAssured.get("/challenge/token").then().statusCode(403)
        }

        @Test
        fun cannotRetrieveATokenUnAuthenticated() {
            RestAssured.get("/challenge/token").then().statusCode(401)
        }
    }
}
