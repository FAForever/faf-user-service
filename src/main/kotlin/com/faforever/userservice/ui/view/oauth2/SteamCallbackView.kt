package com.faforever.userservice.ui.view.oauth2

import com.faforever.userservice.backend.account.SteamSignInService
import com.faforever.userservice.backend.hydra.NoChallengeException
import com.vaadin.flow.component.html.Div
import com.vaadin.flow.router.BeforeEnterEvent
import com.vaadin.flow.router.BeforeEnterObserver
import com.vaadin.flow.router.Route

/** Where Steam sends the player. It only passes on what Steam says: see [SteamSignInService]. */
@Route(SteamSignInService.CALLBACK_PATH)
class SteamCallbackView(private val steamSignInService: SteamSignInService) : Div(), BeforeEnterObserver {

    override fun beforeEnter(event: BeforeEnterEvent) {
        val target = steamSignInService.continueAfterSteam(event.location.queryParameters.parameters)
            ?: throw NoChallengeException()
        // A redirect in the browser, so that the session cookie is sent
        event.ui.page.setLocation(target)
    }
}
