package com.tunevault.helper.net

import com.tunevault.helper.auth.CookieParser
import com.tunevault.helper.auth.Sapisid
import com.tunevault.helper.model.GoogleAccount
import java.net.HttpURLConnection
import java.net.URL

/**
 * Signed accountMenu call, mirroring Metrolist's innertubex `accountMenu()`:
 * POST https://music.youtube.com/youtubei/v1/account/account_menu with the
 * WEB_REMIX client headers, SAPISIDHASH authorization, and a context body
 * carrying visitorData + onBehalfOfUser(dataSyncId).
 *
 * Result is tri-state: only an explicit 401/403 means the session is dead.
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
            sb.append(",\"visitorData\":\"").append(account.visitorData).append("\"")
        }
        sb.append("}")
        if (account.dataSyncId.isNotBlank()) {
            sb.append(",\"user\":{\"onBehalfOfUser\":\"").append(account.dataSyncId).append("\"}")
        }
        sb.append("},\"request\":{\"returnLogEntry\":true}}")
        return sb.toString()
    }

    fun validate(account: GoogleAccount): Result {
        val sapisid = CookieParser.sapisid(account.cookie) ?: return Result(State.UNKNOWN, 0)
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
                setRequestProperty("X-Goog-AuthUser", account.authUser.ifBlank { "0" })
                setRequestProperty("Cookie", account.cookie)
                setRequestProperty("Authorization", Sapisid.authorizationHeader(sapisid))
                doOutput = true
            }
        } catch (e: Exception) {
            return Result(State.UNKNOWN, 0)
        }
        return try {
            conn.outputStream.use { it.write(buildAccountMenuBody(account).toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            when (code) {
                200 -> {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    val info = parseAccountInfo(text)
                    Result(State.VALID, code, info.first, info.second, info.third, info.fourth)
                }
                401, 403 -> Result(State.EXPIRED, code)
                else -> Result(State.UNKNOWN, code)
            }
        } catch (e: Exception) {
            Result(State.UNKNOWN, 0)
        } finally {
            conn.disconnect()
        }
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
