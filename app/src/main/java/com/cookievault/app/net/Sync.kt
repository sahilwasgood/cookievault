package com.cookievault.app.net

import android.util.Base64
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.UserInfo
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PipedInputStream
import java.io.PipedOutputStream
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

data class SyncOffer(val url: String?, val lan: String?, val key: String) {
    fun toQrText(): String = JSONObject().apply {
        put("v", 1)
        if (url != null) put("url", url)
        if (lan != null) put("lan", lan)
        put("key", key)
    }.toString()

    companion object {
        fun fromQrText(text: String): SyncOffer? = runCatching {
            val o = JSONObject(text.trim())
            val url = o.optString("url").ifBlank { null }
            val lan = o.optString("lan").ifBlank { null }
            val key = o.optString("key")
            if (key.isBlank() || (url == null && lan == null)) null else SyncOffer(url, lan, key)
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

/**
 * Free reverse tunnel via localhost.run (`nokey@localhost.run`, no sign-up): the
 * public https://…lhr.life URL is printed to the SSH session's stderr.
 */
class TunnelClient(private val localPort: Int) {
    private var session: Session? = null
    private var channel: ChannelExec? = null

    /** Blocks until the public URL arrives or [timeoutMs] elapses; null on failure. */
    fun start(timeoutMs: Long = 35_000): String? {
        val startedAt = System.currentTimeMillis()
        val jsch = JSch()
        // localhost.run's "nokey" user accepts any throwaway keypair (no sign-up).
        runCatching {
            val kp = com.jcraft.jsch.KeyPair.genKeyPair(jsch, com.jcraft.jsch.KeyPair.RSA, 2048)
            val priv = java.io.ByteArrayOutputStream()
            kp.writePrivateKey(priv)
            jsch.addIdentity("tunnel", priv.toByteArray())
            kp.dispose()
        }
        val s = jsch.getSession("nokey", "localhost.run", 22)
        s.setConfig("StrictHostKeyChecking", "no")
        s.setConfig("PreferredAuthentications", "publickey,none,password")
        s.timeout = 15_000
        s.setUserInfo(object : UserInfo {
            override fun getPassword(): String = "nokey"
            override fun getPassphrase(): String = ""
            override fun promptYesNo(message: String): Boolean = true
            override fun promptPassword(message: String): Boolean = true
            override fun promptPassphrase(message: String): Boolean = true
            override fun showMessage(message: String) {}
        })
        s.connect(15_000)
        session = s
        s.setPortForwardingR(80, "127.0.0.1", localPort)
        val errPipe = PipedInputStream()
        val errTap = PipedOutputStream(errPipe)
        val ch = s.openChannel("exec") as ChannelExec
        ch.setCommand("sleep 3600")
        ch.setErrStream(errTap)
        ch.setOutputStream(errTap)
        ch.connect(10_000)
        channel = ch
        val urlPattern = Regex("""https://[a-z0-9][a-z0-9.-]*\.lhr\.life""")
        val reader = BufferedReader(InputStreamReader(errPipe, Charsets.UTF_8))
        while (System.currentTimeMillis() - startedAt < timeoutMs) {
            val line = reader.readLine() ?: break
            urlPattern.find(line)?.let { return it.value }
        }
        return null
    }

    fun stop() {
        runCatching { channel?.disconnect() }
        runCatching { session?.disconnect() }
        channel = null
        session = null
    }
}
