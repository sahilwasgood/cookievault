package com.tunevault.helper.net

import com.tunevault.helper.auth.CookieParser
import com.tunevault.helper.auth.Sapisid
import com.tunevault.helper.model.GoogleAccount
import com.tunevault.helper.model.YtProfile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

/**
 * Signed accountMenu call, mirroring Metrolist's innertubex `accountMenu()`:
 * POST https://music.youtube.com/youtubei/v1/account/account_menu with the
 * WEB_REMIX client headers, SAPISIDHASH authorization, and a context body
 * carrying visitorData + onBehalfOfUser(dataSyncId).
 *
 * Result is tri-state: only an explicit 401 means the session is dead.
 * Network problems and unexpected codes stay UNKNOWN so a flaky connection
 * never falsely brands a fresh login "Expired".
 */
object AccountValidator {

    enum class State { VALID, EXPIRED, UNKNOWN }

    data class Result(
        val state: State,
        val httpCode: Int,
        val name: String = "",
        val email: String = "",
        val handle: String = "",
        val thumbnailUrl: String = "",
    )

    private const val API_KEY = "AIzaSyC9XL3ZjWddXya6X74dJo9nhu3VRthS8w8" // WEB_REMIX public client key
    private const val CLIENT_VERSION = "1.20260707.12.00"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
    const val ACCOUNT_MENU_PATH = "account/account_menu"

    fun buildAccountMenuBody(account: GoogleAccount): String {
        val sb = StringBuilder()
        sb.append("{\"context\":{\"client\":{")
        sb.append("\"clientName\":\"WEB_REMIX\",\"clientVersion\":\"").append(CLIENT_VERSION).append("\",")
        sb.append("\"hl\":\"en\",\"gl\":\"US\"")
        if (account.visitorData.isNotBlank()) {
            sb.append(",\"visitorData\":\"").append(jsonEscape(account.visitorData)).append("\"")
        }
        sb.append("}")
        if (account.effectiveDataSyncId.isNotBlank()) {
            sb.append(",\"user\":{\"onBehalfOfUser\":\"").append(jsonEscape(account.effectiveDataSyncId)).append("\"}")
        }
        sb.append("},\"request\":{\"returnLogEntry\":true}}")
        return sb.toString()
    }

    private fun jsonEscape(value: String): String = buildString {
        for (c in value) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c.code < 0x20) append(String.format("\\u%04x", c.code)) else append(c)
            }
        }
    }

    private fun accountMenuCall(account: GoogleAccount): Pair<Int, String?> {
        val sapisid = CookieParser.sapisid(account.cookie) ?: return 0 to null
        val conn = try {
            (URL("https://music.youtube.com/youtubei/v1/$ACCOUNT_MENU_PATH?key=$API_KEY&prettyPrint=false")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("X-Goog-Api-Format-Version", "1")
                setRequestProperty("X-YouTube-Client-Name", "67")
                setRequestProperty("X-YouTube-Client-Version", CLIENT_VERSION)
                setRequestProperty("Origin", Sapisid.ORIGIN)
                setRequestProperty("X-Origin", Sapisid.ORIGIN)
                setRequestProperty("Referer", "https://music.youtube.com/")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
                if (account.visitorData.isNotBlank()) {
                    setRequestProperty("X-Goog-Visitor-Id", account.visitorData)
                }
                if (account.effectivePageId.isNotBlank()) {
                    setRequestProperty("X-Goog-PageId", account.effectivePageId)
                }
                setRequestProperty("X-Goog-AuthUser", account.authUser.ifBlank { "0" })
                setRequestProperty("Cookie", account.cookie)
                setRequestProperty("Authorization", Sapisid.authorizationHeader(sapisid))
                doOutput = true
            }
        } catch (e: Exception) {
            return 0 to null
        }
        return try {
            conn.outputStream.use { it.write(buildAccountMenuBody(account).toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val body = if (code == 200) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
            code to body
        } catch (e: Exception) {
            0 to null
        } finally {
            conn.disconnect()
        }
    }

    fun validate(account: GoogleAccount): Result {
        var (code, body) = accountMenuCall(account)
        // A 403 often means stale visitorData rather than a dead session:
        // retry once with a freshly fetched visitor id before concluding.
        if (code == 403 && account.visitorData.isNotBlank()) {
            val fresh = fetchFreshVisitorData()
            if (!fresh.isNullOrBlank() && fresh != account.visitorData) {
                val (retryCode, retryBody) = accountMenuCall(account.copy(visitorData = fresh))
                code = retryCode
                body = retryBody
            }
        }
        return when (code) {
            200 -> {
                val info = body?.let(::parseAccountInfo) ?: Quad("", "", "", "")
                Result(State.VALID, code, info.first, info.second, info.third, info.fourth)
            }
            401 -> Result(State.EXPIRED, code)
            // 403 and everything else (5xx, network, timeout) are inconclusive:
            // never demote a signed-in account on ambiguous evidence.
            else -> Result(State.UNKNOWN, code)
        }
    }

    data class ProfilesResult(val profiles: List<YtProfile>, val email: String = "")

    /**
     * Enumerates the account's channels via innertubex's accountsList call:
     * POST account/accounts_list with the channel-switcher circumstance.
     * Returns null on any transport/HTTP failure (caller keeps old profiles).
     */
    fun fetchProfiles(account: GoogleAccount): ProfilesResult? {
        val sapisid = CookieParser.sapisid(account.cookie) ?: return null
        val body = buildString {
            append("{\"context\":{\"client\":{\"clientName\":\"WEB_REMIX\",\"clientVersion\":\"")
            append(CLIENT_VERSION)
            append("\",\"hl\":\"en\",\"gl\":\"US\"")
            if (account.visitorData.isNotBlank()) append(",\"visitorData\":\"").append(account.visitorData).append("\"")
            append("}},")
            append("\"requestType\":\"ACCOUNTS_LIST_REQUEST_TYPE_CHANNEL_SWITCHER\",")
            append("\"callCircumstance\":\"SWITCHING_USERS_FULL\"}")
        }
        val conn = try {
            (URL("https://music.youtube.com/youtubei/v1/account/accounts_list?key=$API_KEY&prettyPrint=false")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("X-Goog-Api-Format-Version", "1")
                setRequestProperty("X-YouTube-Client-Name", "67")
                setRequestProperty("X-YouTube-Client-Version", CLIENT_VERSION)
                setRequestProperty("Origin", Sapisid.ORIGIN)
                setRequestProperty("X-Origin", Sapisid.ORIGIN)
                setRequestProperty("Referer", "https://music.youtube.com/")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
                if (account.visitorData.isNotBlank()) setRequestProperty("X-Goog-Visitor-Id", account.visitorData)
                setRequestProperty("X-Goog-AuthUser", account.authUser.ifBlank { "0" })
                setRequestProperty("Cookie", account.cookie)
                setRequestProperty("Authorization", Sapisid.authorizationHeader(sapisid))
                doOutput = true
            }
        } catch (e: Exception) {
            return null
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode != 200) return null
            parseProfiles(conn.inputStream.bufferedReader().use { it.readText() })
        } catch (e: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Parses an accounts_list response. Walks every nested object looking for
     * accountItem/accountItemRenderer nodes (both popup and channel-switcher
     * shapes exist in the wild), mirroring innertubex's AccountsListResponse.
     */
    fun parseProfiles(json: String): ProfilesResult {
        val root = Json.parseToJsonElement(json).jsonObject
        val profiles = mutableListOf<YtProfile>()
        var email = ""

        fun runsText(obj: JsonObject, key: String): String {
            val runs = obj[key]?.jsonObject?.get("runs")?.jsonArray ?: return ""
            return runs.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content.orEmpty()
        }

        fun profileFrom(item: JsonObject) {
            val endpoint = item["serviceEndpoint"]?.jsonObject
                ?.get("selectActiveIdentityEndpoint")?.jsonObject
            val tokens = endpoint?.get("supportedTokens")?.jsonArray.orEmpty()
            var pageId = ""
            var dataSyncId = ""
            for (token in tokens) {
                val t = token.jsonObject
                pageId = pageId.ifBlank { t["pageIdToken"]?.jsonObject?.get("pageId")?.jsonPrimitive?.content.orEmpty() }
                dataSyncId = dataSyncId.ifBlank {
                    t["datasyncIdToken"]?.jsonObject?.get("datasyncIdToken")?.jsonPrimitive?.content.orEmpty()
                }
            }
            val name = runsText(item, "accountName")
            val handle = runsText(item, "channelHandle")
            val byline = runsText(item, "accountByline")
            val thumbs = item["accountPhoto"]?.jsonObject?.get("thumbnails")?.jsonArray.orEmpty()
            val thumb = thumbs.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content.orEmpty()
            val id = pageId.ifBlank { dataSyncId }.ifBlank { handle }.ifBlank { name }
            if (id.isBlank() && name.isBlank()) return
            profiles.add(
                YtProfile(
                    id = id,
                    name = name.ifBlank { byline }.ifBlank { "Account" },
                    handle = handle,
                    pageId = pageId,
                    dataSyncId = dataSyncId,
                    isBrand = pageId.isNotBlank(),
                    isSelected = item["isSelected"]?.jsonPrimitive?.booleanOrNull == true,
                    thumbnailUrl = thumb,
                ),
            )
        }

        fun walk(node: JsonElement) {
            when (node) {
                is JsonObject -> {
                    node["googleAccountHeaderRenderer"]?.jsonObject?.let { header ->
                        if (email.isBlank()) email = runsText(header, "email")
                    }
                    node["accountItem"]?.jsonObject?.let(::profileFrom)
                    node["accountItemRenderer"]?.jsonObject?.let(::profileFrom)
                    node.values.forEach(::walk)
                }
                is JsonArray -> node.forEach(::walk)
                else -> Unit
            }
        }
        walk(root)
        return ProfilesResult(profiles.distinctBy { it.id }, email)
    }

    /** Fetches fresh visitorData from the service-worker data endpoint. */
    fun fetchFreshVisitorData(): String? = runCatching {
        val conn = (URL("https://www.youtube.com/sw.js_data").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 10_000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        Regex(""""visitorData":"([^"]+)"""").find(text)?.groupValues?.get(1)
    }.getOrNull()

    private fun runsText(json: String, field: String): String =
        Regex(""""$field":\{"runs":\[\{"text":"([^"]+)"""").find(json)?.groupValues?.get(1).orEmpty()

    private fun parseAccountInfo(json: String): Quad {
        val name = runsText(json, "accountName")
        val email = runsText(json, "email")
        val handle = runsText(json, "channelHandle")
        val thumb = Regex(""""thumbnails":\[\{"url":"([^"]+)"""").findAll(json)
            .map { it.groupValues[1] }.lastOrNull().orEmpty()
        return Quad(name, email, handle, thumb)
    }

    private data class Quad(val first: String, val second: String, val third: String, val fourth: String)
}
