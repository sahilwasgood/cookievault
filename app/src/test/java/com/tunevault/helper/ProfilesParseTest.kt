package com.tunevault.helper

import com.tunevault.helper.net.AccountValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfilesParseTest {

    private val fixture = """
        {"actions":[{"getMultiPageMenuAction":{"menu":{"multiPageMenuRenderer":{"sections":[
          {"accountSectionListRenderer":{
            "header":{"googleAccountHeaderRenderer":{"email":{"runs":[{"text":"ada@gmail.com"}]}}},
            "contents":[{"accountItemSectionRenderer":{"contents":[
              {"accountItem":{
                "accountName":{"runs":[{"text":"Ada Lovelace"}]},
                "channelHandle":{"runs":[{"text":"@ada"}]},
                "isSelected":true,
                "serviceEndpoint":{"selectActiveIdentityEndpoint":{"supportedTokens":[
                  {"datasyncIdToken":{"datasyncIdToken":"DS-PERSONAL"}}]}}
              }},
              {"accountItem":{
                "accountName":{"runs":[{"text":"Ada Corp"}]},
                "channelHandle":{"runs":[{"text":"@adacorp"}]},
                "isSelected":false,
                "serviceEndpoint":{"selectActiveIdentityEndpoint":{"supportedTokens":[
                  {"pageIdToken":{"pageId":"PAGE-42"}},
                  {"datasyncIdToken":{"datasyncIdToken":"DS-BRAND"}}
                ]}}
              }}
            ]}}
          ]}}
        ]}}}}]}
    """.trimIndent()

    @Test
    fun parsesPersonalAndBrandProfiles() {
        val result = AccountValidator.parseProfiles(fixture)
        assertEquals("ada@gmail.com", result.email)
        assertEquals(2, result.profiles.size)
        val personal = result.profiles[0]
        assertEquals("Ada Lovelace", personal.name)
        assertEquals("DS-PERSONAL", personal.dataSyncId)
        assertTrue(personal.isSelected)
        assertEquals(false, personal.isBrand)
        val brand = result.profiles[1]
        assertEquals("@adacorp", brand.handle)
        assertEquals("PAGE-42", brand.pageId)
        assertTrue(brand.isBrand)
        assertEquals("DS-BRAND", brand.dataSyncId)
        assertEquals("PAGE-42", brand.id)
    }

    @Test
    fun emptyResponseYieldsNoProfiles() {
        val result = AccountValidator.parseProfiles("""{"actions":[]}""")
        assertTrue(result.profiles.isEmpty())
        assertEquals("", result.email)
    }
}
