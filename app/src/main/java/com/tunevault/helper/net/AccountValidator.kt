package com.tunevault.helper.net

import com.tunevault.helper.auth.CookieParser
import com.tunevault.helper.auth.Sapisid
import com.tunevault.helper.model.GoogleAccount
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AccountValidator {

    data class Result(
        val valid: Boolean,
        val httpCode: Int,
        val name: String = "",
        val email: String = "",
        val handle: String = "",
    )

    private const val API_KEY = "AIzaSyC9XL3ZjWddXya6X74dJo9nhu3VRthS8w8" // WEB_REMIX public client key (ytmusicapi)
    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

    /**
     * Signed accountMenu call: 200 means the cookie still signs requests.
     * Name/email/handle are best-effort extractions from the menu JSON.
     */
    fun validate(account: GoogleAccount): Result {
        val sapisid = CookieParser.sapisid(account.cookie) ?: return Result(false, 0)
        val conn = (URL("https://music.youtube.com/youtubei/v1/account/accountMenu?key=$API_KEY")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Origin", Sapisid.ORIGIN)
            setRequestProperty("Referer", "https://music.youtube.com/")
            setRequestProperty("Authorization", Sapisid.authorizationHeader(sapisid))
            setRequestProperty("Cookie", account.cookie)
            setRequestProperty("X-Goog-AuthUser", account.authUser.ifBlank { "0" })
            if (account.visitorData.isNotBlank()) {
                setRequestProperty("X-Goog-Visitor-Id", account.visitorData)
            }
            doOutput = true
        }
        val body = buildString {
            append("""{"context":{"client":{"clientName":"WEB_REMIX","clientVersion":"1.20260101.01.00","""")
            if (account.visitorData.isNotBlank()) append(""""visitorData":"${account.visitorData}",""")
            append(""""platform":"DESKTOP","hl":"en","gl":"US"}},""")
            append(""""request":{"returnLogEntry":true}}}""")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        if (code != 200) return Result(false, code)
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        val (name, email, handle) = parseAccountInfo(text)
        return Result(true, code, name, email, handle)
    }

    /** Fetches fresh visitorData from the service-worker data endpoint. */
    fun fetchFreshVisitorData(): String? = runCatching {
        val conn = (URL("https://www.youtube.com/sw.js_data").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 10_000
            setRequestProperty("User-Agent", UA)
        }
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        Regex(""""visitorData":"([^"]+)"""").find(text)?.groupValues?.get(1)
    }.getOrNull()

    private fun parseAccountInfo(json: String): Triple<String, String, String> {
        var name = ""; var email = ""; var handle = ""
        runCatching {
            val root = JSONObject(json)
            fun walk(node: Any?) {
                when (node) {
                    is JSONObject -> {
                        node.keys().forEach { key ->
                            val v = node.opt(key)
                            if (v is String) {
                                when {
                                    email.isEmpty() && v.contains("@") && v.contains('.') &&
                                        !v.contains(' ') -> email = v
                                    handle.isEmpty() && v.startsWith("@") -> handle = v
                                }
                            }
                            walk(v)
                        }
                    }
                    is org.json.JSONArray -> for (i in 0 until node.length()) walk(node.opt(i))
                }
            }
            walk(root)
            // Menu title: first "title" simpleText under the account section is unreliable;
            // prefer an explicit account-name-ish run text if present.
            name = Regex(""""accountName":"([^"]+)"""").find(json)?.groupValues?.get(1)
                ?: Regex(""""email":"([^"]+)"""").find(json)?.groupValues?.get(1)?.substringBefore('@') ?: ""
        }
        return Triple(name, email, handle)
    }
}
