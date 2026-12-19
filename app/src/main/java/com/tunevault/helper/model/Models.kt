package com.tunevault.helper.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AccountStatus { UNKNOWN, VALID, EXPIRED }

data class GoogleAccount(
    val id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var email: String = "",
    var handle: String = "",
    var cookie: String = "",
    var visitorData: String = "",
    var dataSyncId: String = "",
    var authUser: String = "0",
    var pageId: String = "",
    var status: AccountStatus = AccountStatus.UNKNOWN,
    var lastValidatedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val displayName: String get() = name.ifBlank { email }.ifBlank { handle }.ifBlank { "Google account" }
    val initials: String
        get() = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            .take(2).joinToString("") { it.first().uppercase() }.ifBlank { "G" }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("email", email); put("handle", handle)
        put("cookie", cookie); put("visitorData", visitorData); put("dataSyncId", dataSyncId)
        put("authUser", authUser); put("pageId", pageId); put("status", status.name)
        put("lastValidatedAt", lastValidatedAt); put("createdAt", createdAt)
    }

    companion object {
        fun fromJson(o: JSONObject): GoogleAccount = GoogleAccount(
            id = o.optString("id", UUID.randomUUID().toString()),
            name = o.optString("name"), email = o.optString("email"), handle = o.optString("handle"),
            cookie = o.optString("cookie"), visitorData = o.optString("visitorData"),
            dataSyncId = o.optString("dataSyncId"),
            authUser = o.optString("authUser", "0").ifBlank { "0" },
            pageId = o.optString("pageId"),
            status = runCatching { AccountStatus.valueOf(o.optString("status", "UNKNOWN")) }
                .getOrDefault(AccountStatus.UNKNOWN),
            lastValidatedAt = o.optLong("lastValidatedAt", 0L),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        )
    }
}

data class ScrobbleKeys(
    var lastFmUsername: String = "",
    var lastFmApiKey: String = "",
    var lastFmSecret: String = "",
    var lastFmSession: String = "",
    var listenBrainzToken: String = "",
    var listenBrainzUsername: String = "",
    var spotifyClientId: String = "",
    var spotifyAccessToken: String = "",
    var spotifyRefreshToken: String = "",
    var spotifyUser: String = "",
    var spotifyExpiresAt: Long = 0L,
    var discordToken: String = "",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("lastFmUsername", lastFmUsername); put("lastFmApiKey", lastFmApiKey)
        put("lastFmSecret", lastFmSecret); put("lastFmSession", lastFmSession)
        put("listenBrainzToken", listenBrainzToken)
        put("listenBrainzUsername", listenBrainzUsername)
        put("spotifyClientId", spotifyClientId); put("spotifyAccessToken", spotifyAccessToken)
        put("spotifyRefreshToken", spotifyRefreshToken); put("spotifyUser", spotifyUser)
        put("spotifyExpiresAt", spotifyExpiresAt); put("discordToken", discordToken)
    }

    companion object {
        fun fromJson(o: JSONObject?): ScrobbleKeys {
            if (o == null) return ScrobbleKeys()
            return ScrobbleKeys(
                lastFmUsername = o.optString("lastFmUsername"),
                lastFmApiKey = o.optString("lastFmApiKey"),
                lastFmSecret = o.optString("lastFmSecret"),
                lastFmSession = o.optString("lastFmSession"),
                listenBrainzToken = o.optString("listenBrainzToken"),
                listenBrainzUsername = o.optString("listenBrainzUsername"),
                spotifyClientId = o.optString("spotifyClientId"),
                spotifyAccessToken = o.optString("spotifyAccessToken"),
                spotifyRefreshToken = o.optString("spotifyRefreshToken"),
                spotifyUser = o.optString("spotifyUser"),
                spotifyExpiresAt = o.optLong("spotifyExpiresAt", 0L),
                discordToken = o.optString("discordToken"),
            )
        }
    }
}

data class Vault(
    val accounts: MutableList<GoogleAccount> = mutableListOf(),
    var activeAccountId: String? = null,
    var scrobble: ScrobbleKeys = ScrobbleKeys(),
) {
    val active: GoogleAccount? get() = accounts.firstOrNull { it.id == activeAccountId } ?: accounts.firstOrNull()

    fun toJson(): JSONObject = JSONObject().apply {
        put("accounts", JSONArray().also { arr -> accounts.forEach { arr.put(it.toJson()) } })
        put("activeAccountId", activeAccountId ?: "")
        put("scrobble", scrobble.toJson())
    }

    companion object {
        fun fromJson(json: String): Vault {
            val root = JSONObject(json)
            val list = mutableListOf<GoogleAccount>()
            val arr = root.optJSONArray("accounts") ?: JSONArray()
            for (i in 0 until arr.length()) list.add(GoogleAccount.fromJson(arr.getJSONObject(i)))
            return Vault(
                accounts = list,
                activeAccountId = root.optString("activeAccountId").ifBlank { null },
                scrobble = ScrobbleKeys.fromJson(root.optJSONObject("scrobble")),
            )
        }
    }
}
