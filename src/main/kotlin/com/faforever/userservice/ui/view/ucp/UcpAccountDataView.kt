package com.faforever.userservice.ui.view.ucp

import com.faforever.userservice.backend.ucp.AccountData
import com.faforever.userservice.backend.ucp.UcpAccountDataService
import com.faforever.userservice.backend.ucp.UcpSessionService
import com.faforever.userservice.ui.component.AvatarDisplay
import com.faforever.userservice.ui.layout.UcpLayout
import com.vaadin.flow.component.html.DescriptionList
import com.vaadin.flow.component.html.H2
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.router.BeforeEnterEvent
import com.vaadin.flow.router.BeforeEnterObserver
import com.vaadin.flow.router.Route
import jakarta.annotation.security.PermitAll

@Route(value = "/ucp", layout = UcpLayout::class)
@PermitAll
class UcpAccountDataView(
    private val ucpSessionService: UcpSessionService,
    private val ucpAccountDataService: UcpAccountDataService,
) : VerticalLayout(),
    BeforeEnterObserver {

    private var accountList: DescriptionList? = null

    init {
        addClassName("ucp-page")
        add(H2(getTranslation("ucp.nav.accountData")))
    }

    override fun beforeEnter(event: BeforeEnterEvent) {
        val user = ucpSessionService.getCurrentUser()
        val accountData = ucpAccountDataService.getAccountData(user.userId)
        addAccountInfo(accountData)
    }

    private fun addAccountInfo(accountData: AccountData) {
        accountList?.let { remove(it) }
        accountList = DescriptionList().apply {
            addClassName("account-data")
            add(DescriptionList.Term(getTranslation("ucp.accountData.username")))
            add(DescriptionList.Description(accountData.username))
            add(DescriptionList.Term(getTranslation("ucp.accountData.email")))
            add(DescriptionList.Description(accountData.email))
            add(DescriptionList.Term(getTranslation("ucp.accountData.avatar")))
            add(DescriptionList.Description(AvatarDisplay(accountData.avatarUrl, accountData.avatarTooltip)))
        }
        add(accountList)
    }
}
