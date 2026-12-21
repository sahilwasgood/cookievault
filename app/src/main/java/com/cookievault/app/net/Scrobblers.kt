package com.cookievault.app.net

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * Last.fm + ListenBrainz, following the flows Prism/Metrolist use:
 * Last.fm desktop token exchange (browser authorizes, deep-link returns a
 * token, `auth.getSession` trades it for the long-lived session key `sk`),
 * ListenBrainz paste-and-validate. All requests are signed exactly as
 * last.fm requires: api_sig = md5(sorted "namevalue" pairs + secret).
 */
object Scrobblers {

    private fun md5(text: String): String =
        MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun sign(params: Map<String, String>, secret: String): String {
        val base = params.entries.filter { it.key != "format" && it.key != "callback" }
            .sortedBy { it.key }
            .joinToString("") { "${it.key}${it.value}" }
        return md5(base + secret)
    }

    private fun get(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 15_000
            setRequestProperty("User-Agent", "Cookie Vault/0.1")
        }
        return conn.inputStream.bufferedReader().use { it.readText() }
    }

    private fun xmlTag(xml: String, tag: String): String? =
        Regex("<$tag>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL).find(xml)?.groupValues?.get(1)?.trim()

    // ---- Last.fm ----

    fun lastFmAuthUrl(apiKey: String): String =
        "https://www.last.fm/api/auth/?api_key=$apiKey&cb=cookievault://lastfm"

    data class LastFmSession(val username: String, val sessionKey: String)

    fun lastFmExchange(apiKey: String, secret: String, token: String): LastFmSession? {
        val params = mapOf("method" to "auth.getSession", "api_key" to apiKey, "token" to token)
        val sig = sign(params, secret)
        val xml = get(
            "https://ws.audioscrobbler.com/2.0/?method=auth.getSession&api_key=${URLEncoder.encode(apiKey, "UTF-8")}" +
                "&token=${URLEncoder.encode(token, "UTF-8")}&api_sig=$sig",
        )
        val key = xmlTag(xml, "key") ?: return null
        val name = xmlTag(xml, "name") ?: return null
        return LastFmSession(username = name, sessionKey = key)
    }

    fun lastFmValidate(apiKey: String, secret: String, sessionKey: String): String? {
        val params = mapOf("method" to "user.getInfo", "api_key" to apiKey, "sk" to sessionKey)
        val sig = sign(params, secret)
        val xml = runCatching {
            get("https://ws.audioscrobbler.com/2.0/?method=user.getInfo&api_key=${URLEncoder.encode(apiKey, "UTF-8")}&sk=${URLEncoder.encode(sessionKey, "UTF-8")}&api_sig=$sig")
        }.getOrNull() ?: return null
        return xmlTag(xml, "name")
    }

    // ---- ListenBrainz ----

    data class LbResult(val valid: Boolean, val username: String = "")

    fun listenBrainzValidate(token: String): LbResult {
        val conn = (URL("https://listenbrainz.org/1/validate-token").openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 15_000
            setRequestProperty("Authorization", "Token $token")
        }
        return try {
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val valid = Regex(""""valid":\s*(true|false)""").find(text)?.groupValues?.get(1) == "true"
            val user = Regex(""""user_name":\s*"([^"]*)"""").find(text)?.groupValues?.get(1).orEmpty()
            LbResult(valid, user)
        } catch (e: Exception) {
            LbResult(false)
        }
    }
}
