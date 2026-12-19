package com.tunevault.helper

import com.tunevault.helper.model.GoogleAccount
import com.tunevault.helper.net.AccountValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountValidatorTest {

    @Test
    fun accountMenuEndpointMatchesInnertube() {
        // innertubex posts to account/account_menu; the camelCase variant 404s
        // and falsely marks fresh logins as expired.
        assertEquals("account/account_menu", AccountValidator.ACCOUNT_MENU_PATH)
    }

    @Test
    fun bodyCarriesVisitorDataAndDelegation() {
        val account = GoogleAccount(
            cookie = "SAPISID=x",
            visitorData = "VIS123",
            dataSyncId = "DS||USER",
        )
        val body = AccountValidator.buildAccountMenuBody(account)
        assertTrue(body.contains("\"clientName\":\"WEB_REMIX\""))
        assertTrue(body.contains("\"visitorData\":\"VIS123\""))
        assertTrue(body.contains("\"onBehalfOfUser\":\"DS||USER\""))
        assertFalse(body.contains("onBehalfOfUser") && account.dataSyncId.isBlank())
    }

    @Test
    fun bodyWithoutDelegationOmitsUser() {
        val body = AccountValidator.buildAccountMenuBody(GoogleAccount(cookie = "SAPISID=x"))
        assertFalse(body.contains("onBehalfOfUser"))
        assertFalse(body.contains("visitorData"))
        assertTrue(body.contains("WEB_REMIX"))
    }
}
