package com.tunevault.helper

import com.tunevault.helper.auth.CookieParser
import com.tunevault.helper.auth.Sapisid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CookieParserTest {

    @Test
    fun sapisidHashKnownVector() {
        // sha1("1700000000 SIDVALUE https://music.youtube.com")
        val header = Sapisid.authorizationHeader("SIDVALUE", 1_700_000_000L)
        assertTrue(header.startsWith("SAPISIDHASH 1700000000_"))
        assertEquals("SAPISIDHASH 1700000000_" + sha1Hex("1700000000 SIDVALUE https://music.youtube.com"), header)
    }

    private fun sha1Hex(text: String): String =
        java.security.MessageDigest.getInstance("SHA-1").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    @Test
    fun detectsSapisidFamily() {
        assertTrue(CookieParser.hasAuthCookie("SAPISID=abc; SID=x"))
        assertTrue(CookieParser.hasAuthCookie("__Secure-3PAPISID=abc"))
        assertTrue(CookieParser.hasAuthCookie("__Secure-1PAPISID=abc"))
        assertFalse(CookieParser.hasAuthCookie("SID=abc; HSID=def"))
        assertFalse(CookieParser.hasAuthCookie("APISID=abc")) // BitChord rejects APISID
    }

    @Test
    fun tokenRoundTrip() {
        val built = CookieParser.buildTokenText(
            cookie = "SAPISID=sid123; SID=zzz",
            visitorData = "VIS123",
            dataSyncId = "DS||USER",
            authUser = "1",
            accountName = "Ada",
            accountEmail = "ada@example.com",
            accountChannelHandle = "@ada",
        )
        val parsed = CookieParser.parseToken(built)
        assertEquals("SAPISID=sid123; SID=zzz", parsed.cookie)
        assertEquals("VIS123", parsed.visitorData)
        assertEquals("DS", parsed.dataSyncId)
        assertEquals("1", parsed.authUser)
        assertEquals("Ada", parsed.accountName)
        assertEquals("ada@example.com", parsed.accountEmail)
        assertEquals("@ada", parsed.accountChannelHandle)
        assertTrue(parsed.isStructured)
    }

    @Test
    fun normalizesHeaderAndNetscape() {
        assertEquals("SAPISID=a; SID=b", CookieParser.sanitizeCookie("Cookie: SAPISID=a; SID=b"))
        val netscape = "#HttpOnly_.youtube.com\tTRUE\t/\tTRUE\t1893456000\tSAPISID\tns1\n.youtube.com\tTRUE\t/\tTRUE\t1893456000\tSID\tns2"
        assertEquals("SAPISID=ns1; SID=ns2", CookieParser.sanitizeCookie(netscape))
        val json = """[{"domain":".youtube.com","name":"SAPISID","value":"j1"},{"domain":".google.com","name":"SID","value":"skip"}]"""
        assertEquals("SAPISID=j1", CookieParser.sanitizeCookie(json))
    }

    @Test
    fun sanitizers() {
        assertEquals("abc", CookieParser.sanitizeVisitorData("  a b\nc "))
        assertEquals("0", CookieParser.sanitizeAuthUser("x"))
        assertEquals("7", CookieParser.sanitizeAuthUser("u7"))
        assertEquals("AAA", CookieParser.sanitizeDataSyncId("AAA||BBB"))
    }
}
