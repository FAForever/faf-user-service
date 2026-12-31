package com.faforever.userservice.config

import io.smallrye.config.ConfigMapping
import io.smallrye.config.WithDefault
import io.smallrye.config.WithName
import jakarta.validation.constraints.NotBlank
import java.util.Optional

@ConfigMapping(prefix = "faf")
interface FafProperties {
    @NotBlank
    fun selfUrl(): String

    fun environment(): Optional<String>

    /**
     * The main domain, for instance `faforever.com`. It replaces `{domain}` in the URLs that
     * [com.faforever.userservice.backend.url.FafUrls] hands out, unless the request came in on a regional domain.
     */
    @NotBlank
    fun domain(): String

    /**
     * The regions FAF is reachable in besides its main domain. For instance `ru` for `user.ru.faforever.com`.
     */
    fun regions(): Optional<List<String>>

    @NotBlank
    fun websiteUrl(): String

    @NotBlank
    fun contentUrl(): String

    /**
     * Define the header, where to pick the real ip address from. For regular reverse proxies such as nginx or Traefik,
     * this is X-Real-Ip. However, in certain scenarios such as Cloudflare proxy different headers might be required.
     */
    @NotBlank
    fun realIpHeader(): String

    @NotBlank
    fun hydraBaseUrl(): String

    fun account(): Account

    fun jwt(): Jwt

    fun altcha(): Altcha

    fun lobby(): CloudflareHmacConfig

    fun replay(): CloudflareHmacConfig

    fun chat(): CloudflareHmacConfig

    fun irc(): Irc

    fun steam(): Steam

    fun nodebb(): Nodebb

    fun wikijs(): WikiJs

    interface Nodebb {
        @NotBlank
        fun adminToken(): String
    }

    interface WikiJs {
        @NotBlank
        fun token(): String

        @WithDefault("false")
        fun useV3(): Boolean

        @WithDefault("42")
        fun replaceUserId(): Int
    }

    fun gog(): Gog

    interface CloudflareHmacConfig {
        @NotBlank
        fun secret(): String

        @NotBlank
        fun accessParam(): String

        @NotBlank
        fun accessUri(): String
    }

    interface Irc {
        @WithName("fixed.users")
        fun fixedUsers(): Map<String, String>

        fun secret(): String

        fun tokenTtl(): Long
    }

    interface Jwt {
        fun secret(): String

        fun hmac(): Hmac?
    }

    interface Hmac {
        fun message(): String

        fun secret(): String
    }

    interface Altcha {
        fun enabled(): Boolean

        fun hmacKey(): String
    }

    interface Account {
        @NotBlank
        fun passwordResetUrl(): String

        @NotBlank
        fun registerAccountUrl(): String

        @NotBlank
        fun accountLinkUrl(): String

        fun registration(): Registration

        fun passwordReset(): PasswordReset

        fun emailChange(): EmailChange

        fun accountDeletion(): AccountDeletion

        fun passwordChange(): PasswordChange

        fun username(): Username

        interface Registration {
            @WithDefault("3600")
            fun linkExpirationSeconds(): Long

            @NotBlank
            fun activationUrlFormat(): String

            @NotBlank
            fun subject(): String

            @NotBlank
            fun activationMailTemplatePath(): String

            @NotBlank
            fun welcomeSubject(): String

            @NotBlank
            fun welcomeMailTemplatePath(): String

            @NotBlank
            fun emailTakenMailTemplatePath(): String

            @NotBlank
            fun emailTakenSubject(): String

            @NotBlank
            fun termsOfServiceUrl(): String

            @NotBlank
            fun privacyStatementUrl(): String

            @NotBlank
            fun rulesUrl(): String
        }

        interface PasswordReset {
            @WithDefault("3600")
            fun linkExpirationSeconds(): Long

            @NotBlank
            fun passwordResetUrlFormat(): String

            @NotBlank
            fun passwordResetInitiateEmailUrlFormat(): String

            @NotBlank
            fun subject(): String

            @NotBlank
            fun mailTemplatePath(): String
        }

        interface EmailChange {
            @WithDefault("3600")
            fun linkExpirationSeconds(): Long

            @NotBlank
            fun confirmationUrlFormat(): String

            @NotBlank
            fun subject(): String

            @NotBlank
            fun mailTemplatePath(): String

            @NotBlank
            fun notificationSubject(): String

            @NotBlank
            fun notificationMailTemplatePath(): String
        }

        interface PasswordChange {
            @NotBlank
            fun notificationSubject(): String

            @NotBlank
            fun notificationMailTemplatePath(): String
        }

        interface AccountDeletion {
            @WithDefault("3600")
            fun linkExpirationSeconds(): Long

            @WithDefault("true")
            fun externalConsumersEnabled(): Boolean

            @NotBlank
            fun confirmationUrlFormat(): String

            @NotBlank
            fun subject(): String

            @NotBlank
            fun mailTemplatePath(): String

            @NotBlank
            fun notificationSubject(): String

            @NotBlank
            fun notificationMailTemplatePath(): String
        }

        interface Username {
            @WithDefault("30")
            fun minimumDaysBetweenUsernameChange(): Int

            @WithDefault("6")
            fun usernameReservationTimeInMonths(): Long
        }
    }

    interface Steam {
        fun loginUrlFormat(): String = "https://steamcommunity.com/openid/login"

        @NotBlank
        fun realm(): String

        @NotBlank
        fun apiKey(): String

        @WithDefault("9420")
        fun forgedAllianceAppId(): String

        @NotBlank
        fun linkToSteamRedirectUrlFormat(): String
    }

    interface Gog {
        @NotBlank
        fun tokenFormat(): String

        @NotBlank
        fun forgedAllianceProductId(): String
    }
}
