package com.cookievault.app.net

import android.util.Base64
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Spotify Authorization Code + PKCE with a user-created developer app —
 * the same bring-your-own-client-id flow Prism uses. No client secret ever
 * touches the device; the code verifier stays in private prefs until exchange.
 */
object SpotifyAuth {

    const val REDIRECT_URI = "cookievault://spotify"
    private const val SCOPES =
        "user-read-email user-read-private user-library-read playlist-read-private playlist-read-collaborative"

    fun newVerifier(): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
        val random = SecureRandom()
        return buildString(64) { repeat(64) { append(alphabet[random.nextInt(alphabet.length)]) } }
    }

    fun challenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun authorizeUrl(clientId: String, verifier: String): String {
        val params = listOf(
            "client_id" to clientId,
            "response_type" to "code",
            "redirect_uri" to REDIRECT_URI,
            "code_challenge" to challenge(verifier),
            "code_challenge_method" to "S256",
            "scope" to SCOPES,
        )
        return "https://accounts.spotify.com/authorize?" +
            params.joinToString("&") { "${it.first}=${URLEncoder.encode(it.second, "UTF-8")}" }
    }

    data class Tokens(val accessToken: String, val refreshToken: String, val expiresAt: Long)

    fun exchangeCode(clientId: String, code: String, verifier: String): Tokens? =
        tokenRequest(
            listOf(
                "grant_type" to "authorization_code",
                "code" to code,
                "redirect_uri" to REDIRECT_URI,
                "client_id" to clientId,
                "code_verifier" to verifier,
            ),
        )

    fun refresh(clientId: String, refreshToken: String): Tokens? =
        tokenRequest(
            listOf(
                "grant_type" to "refresh_token",
                "refresh_token" to refreshToken,
                "client_id" to clientId,
            ),
        )

    private fun tokenRequest(params: List<Pair<String, String>>): Tokens? {
        val body = params.joinToString("&") { "${it.first}=${URLEncoder.encode(it.second, "UTF-8")}" }
        val conn = (URL("https://accounts.spotify.com/api/token").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000; readTimeout = 15_000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            doOutput = true
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        if (conn.responseCode != 200) return null
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        fun field(name: String): String =
            Regex(""""$name":\s*"([^"]*)"""").find(text)?.groupValues?.get(1).orEmpty()
        val access = field("access_token")
        if (access.isBlank()) return null
        val expiresIn = Regex(""""expires_in":\s*(\d+)""").find(text)?.groupValues?.get(1)?.toLongOrNull() ?: 3600L
        return Tokens(access, field("refresh_token"), System.currentTimeMillis() + expiresIn * 1000)
    }

    fun me(accessToken: String): String? {
        val conn = (URL("https://api.spotify.com/v1/me").openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 15_000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        return runCatching {
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            Regex(""""display_name":\s*"([^"]*)"""").find(text)?.groupValues?.get(1)
                ?: Regex(""""id":\s*"([^"]*)"""").find(text)?.groupValues?.get(1)
        }.getOrNull()
    }
}
