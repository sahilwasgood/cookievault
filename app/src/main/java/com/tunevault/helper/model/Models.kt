package com.tunevault.helper.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AccountStatus { UNKNOWN, VALID, EXPIRED }

/** One Personal or Brand channel identity under a Google login (BitChord model). */
data class YtProfile(
    val id: String,
    val name: String = "",
    val handle: String = "",
    val pageId: String = "",
    val dataSyncId: String = "",
    val isBrand: Boolean = false,
    val isSelected: Boolean = false,
    val thumbnailUrl: String = "",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("handle", handle)
        put("pageId", pageId); put("dataSyncId", dataSyncId)
        put("isBrand", isBrand); put("isSelected", isSelected); put("thumbnailUrl", thumbnailUrl)
    }

    companion object {
        fun fromJson(o: JSONObject): YtProfile = YtProfile(
            id = o.optString("id"),
            name = o.optString("name"),
            handle = o.optString("handle"),
            pageId = o.optString("pageId"),
            dataSyncId = o.optString("dataSyncId"),
            isBrand = o.optBoolean("isBrand", false),
            isSelected = o.optBoolean("isSelected", false),
            thumbnailUrl = o.optString("thumbnailUrl"),
        )
    }
}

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
    var profiles: List<YtProfile> = emptyList(),
    var activeProfileId: String? = null,
    var lastValidatedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val displayName: String get() = name.ifBlank { email }.ifBlank { handle }.ifBlank { "Google account" }

    val activeProfile: YtProfile?
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()

    /** dataSyncId to copy for the active channel (brand pages differ from personal). */
    val effectiveDataSyncId: String
        get() = activeProfile?.dataSyncId?.ifBlank { null } ?: dataSyncId

    val effectivePageId: String
        get() = activeProfile?.pageId?.ifBlank { null } ?: pageId
    val initials: String
        get() = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            .take(2).joinToString("") { it.first().uppercase() }.ifBlank { "G" }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("email", email); put("handle", handle)
        put("cookie", cookie); put("visitorData", visitorData); put("dataSyncId", dataSyncId)
        put("authUser", authUser); put("pageId", pageId); put("status", status.name)
        put("profiles", JSONArray().also { arr -> profiles.forEach { arr.put(it.toJson()) } })
        put("activeProfileId", activeProfileId ?: "")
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
            profiles = buildList {
                val arr = o.optJSONArray("profiles") ?: JSONArray()
                for (i in 0 until arr.length()) add(YtProfile.fromJson(arr.getJSONObject(i)))
            },
            activeProfileId = o.optString("activeProfileId").ifBlank { null },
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
