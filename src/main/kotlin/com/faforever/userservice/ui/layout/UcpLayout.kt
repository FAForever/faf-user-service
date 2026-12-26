package com.faforever.userservice.ui.layout

import com.faforever.userservice.backend.ucp.UcpSessionService
import com.faforever.userservice.ui.component.SiteHeader
import com.faforever.userservice.ui.view.ucp.UcpAccountDataView
import com.faforever.userservice.ui.view.ucp.UcpAccountLinkingView
import com.faforever.userservice.ui.view.ucp.UcpAvatarsView
import com.faforever.userservice.ui.view.ucp.UcpBanHistoryView
import com.faforever.userservice.ui.view.ucp.UcpChangeEmailView
import com.faforever.userservice.ui.view.ucp.UcpChangePasswordView
import com.faforever.userservice.ui.view.ucp.UcpChangeUsernameView
import com.faforever.userservice.ui.view.ucp.UcpDeleteAccountView
import com.faforever.userservice.ui.view.ucp.UcpFriendsFoesView
import com.faforever.userservice.ui.view.ucp.UcpGroupsView
import com.faforever.userservice.ui.view.ucp.UcpPermissionsView
import com.vaadin.flow.component.Component
import com.vaadin.flow.component.UI
import com.vaadin.flow.component.applayout.AppLayout
import com.vaadin.flow.component.applayout.DrawerToggle
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.sidenav.SideNav
import com.vaadin.flow.component.sidenav.SideNavItem
import com.vaadin.flow.router.RouterLayout
import jakarta.annotation.security.PermitAll
import jakarta.enterprise.context.Dependent

@Dependent
@PermitAll
class UcpLayout(
    private val ucpSessionService: UcpSessionService,
) : AppLayout(),
    RouterLayout {

    init {
        addToNavbar(SiteHeader(getTranslation("ucp.title"), DrawerToggle()))

        addToDrawer(
            navGroup(
                "ucp.nav.group.account",
                "ucp.nav.accountData" to UcpAccountDataView::class.java,
                "ucp.nav.changeUsername" to UcpChangeUsernameView::class.java,
                "ucp.nav.changeEmail" to UcpChangeEmailView::class.java,
                "ucp.nav.changePassword" to UcpChangePasswordView::class.java,
                "ucp.nav.accountLinking" to UcpAccountLinkingView::class.java,
                "ucp.nav.deleteAccount" to UcpDeleteAccountView::class.java,
            ),
            navGroup(
                "ucp.nav.group.community",
                "ucp.nav.avatars" to UcpAvatarsView::class.java,
                "ucp.nav.friendsFoes" to UcpFriendsFoesView::class.java,
            ),
            navGroup(
                "ucp.nav.group.status",
                "ucp.nav.banHistory" to UcpBanHistoryView::class.java,
                "ucp.nav.groups" to UcpGroupsView::class.java,
                "ucp.nav.permissions" to UcpPermissionsView::class.java,
            ),
            Button(getTranslation("ucp.logout")) {
                UI.getCurrent().page.setLocation("/ucp/login")
                ucpSessionService.logout()
            }.apply { addClassName("ucp-logout") },
        )
    }

    private fun navGroup(labelKey: String, vararg items: Pair<String, Class<out Component>>): SideNav =
        SideNav(getTranslation(labelKey)).apply {
            items.forEach { (key, view) -> addItem(SideNavItem(getTranslation(key), view)) }
        }
}
