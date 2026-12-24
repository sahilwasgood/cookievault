package com.cookievault.app.net

import android.util.Base64
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject
import fi.iki.elonen.NanoHTTPD

/**
 * Phone-to-phone sync: the sender serves an AES-GCM-encrypted vault export from a
 * tiny local HTTP server, optionally exposed through a free SSH reverse tunnel
 * (localhost.run), and shows a QR holding {url, lan, key}. The receiver scans the
 * QR (or pastes its text), fetches the ciphertext and decrypts it with the QR key —
 * the tunnel/LAN only ever sees ciphertext.
 */
object SyncCrypto {
    private val random = SecureRandom()

    fun newKey(): ByteArray = ByteArray(16).also { random.nextBytes(it) }

    fun encodeKey(key: ByteArray): String =
        Base64.encodeToString(key, Base64.URL_SAFE or Base64.NO_WRAP)

    fun decodeKey(text: String): ByteArray =
        Base64.decode(text.trim(), Base64.URL_SAFE or Base64.NO_WRAP)

    fun encrypt(plain: String, key: ByteArray): String {
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        val out = iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    fun decrypt(encoded: String, key: ByteArray): String {
        val all = Base64.decode(encoded.trim(), Base64.NO_WRAP)
        val iv = all.copyOfRange(0, 12)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(all.copyOfRange(12, all.size)), Charsets.UTF_8)
    }
}

data class SyncOffer(val url: String?, val lan: String?, val key: String, val mode: String = "wifi", val relay: String? = null) {
    fun toQrText(): String = JSONObject().apply {
        put("v", 1)
        if (url != null) put("url", url)
        if (relay != null) put("relay", relay)
        if (relay != null) put("relay", relay)
        if (lan != null) put("lan", lan)
        put("key", key)
        put("mode", mode)
    }.toString()

    companion object {
        fun fromQrText(text: String): SyncOffer? = runCatching {
            val o = JSONObject(text.trim())
            val url = o.optString("url").ifBlank { null }
            val lan = o.optString("lan").ifBlank { null }
            val key = o.optString("key")
            val relay = o.optString("relay").ifBlank { null }
            if (key.isBlank() || (url == null && lan == null && relay == null)) null else SyncOffer(url, lan, key, o.optString("mode", "wifi"), relay)
        }.getOrNull()
    }
}

class SyncServer(private val pathId: String, private val payload: String) : NanoHTTPD(0) {
    override fun serve(session: IHTTPSession): Response =
        if (session.uri == "/s/$pathId" && session.method == Method.GET) {
            newFixedLengthResponse(Response.Status.OK, "text/plain", payload)
        } else {
            newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "not found")
        }

    fun lanAddress(): String? {
        val ifaces = runCatching { NetworkInterface.getNetworkInterfaces().toList() }.getOrDefault(emptyList())
        for (iface in ifaces) {
            if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
            for (addr in iface.inetAddresses) {
                if (addr is Inet4Address && !addr.isLoopbackAddress) return addr.hostAddress
            }
        }
        return null
    }
}

const val RELAY_BASE = "https://cookievault-relay.pubgnewstatevpn99.workers.dev"

/** Publishes/fetches the encrypted payload through the free Cloudflare relay (KV, 1h TTL). */
object RelayClient {
    private fun http(method: String, url: String, body: String? = null): String? = runCatching {
        val conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 15_000
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
        }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        stream?.bufferedReader()?.use { it.readText() }?.takeIf { conn.responseCode in 200..299 }
    }.getOrNull()

    fun publish(roomId: String, encrypted: String): Boolean {
        val compressed = java.util.Base64.getEncoder().encodeToString(
            java.io.ByteArrayOutputStream().also { out ->
                java.util.zip.GZIPOutputStream(out).use { it.write(encrypted.toByteArray(Charsets.UTF_8)) }
            }.toByteArray(),
        )
        val body = org.json.JSONObject().apply {
            put("id", roomId)
            put("payload", compressed)
        }.toString()
        return http("POST", "$RELAY_BASE/publish", body) != null
    }

    fun fetch(roomId: String): String? {
        val text = http("GET", "$RELAY_BASE/fetch?id=$roomId") ?: return null
        val compressed = runCatching { org.json.JSONObject(text).optString("payload") }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val raw = java.util.Base64.getDecoder().decode(compressed)
            java.util.zip.GZIPInputStream(java.io.ByteArrayInputStream(raw)).use { it.readBytes() }
                .toString(Charsets.UTF_8)
        }.getOrNull()
    }
}
