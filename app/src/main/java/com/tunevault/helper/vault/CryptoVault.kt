package com.tunevault.helper.vault

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.tunevault.helper.model.ScrobbleKeys
import com.tunevault.helper.model.Vault
import java.io.File
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted-at-rest vault: one JSON document sealed with AES-256-GCM under an
 * Android Keystore key. All access is serialized through [update] (reload →
 * mutate → save) so the worker, callbacks, and UI can never clobber each other
 * with stale snapshots. The previous good file is kept as `vault.bak.enc` and
 * restored automatically if the main file becomes unreadable; an empty vault
 * is never saved over a failed load.
 */
class CryptoVault(private val context: Context) {

    private val vaultFile: File get() = File(context.filesDir, "vault.enc")
    private val backupFile: File get() = File(context.filesDir, "vault.bak.enc")

    @Volatile
    private var loadFailed = false

    fun load(): Vault = synchronized(LOCK) { loadLocked() }

    fun save(vault: Vault) = synchronized(LOCK) { saveLocked(vault) }

    /** Transactional reload → mutate → save. Use from every writer. */
    fun update(block: (Vault) -> Unit): Vault = synchronized(LOCK) {
        val current = loadLocked()
        block(current)
        saveLocked(current)
        current
    }

    private fun loadLocked(): Vault {
        tryDecrypt(vaultFile)?.let {
            loadFailed = false
            return it
        }
        tryDecrypt(backupFile)?.let {
            loadFailed = false
            return it
        }
        if (vaultFile.exists() || backupFile.exists()) {
            if (vaultFile.exists()) {
                runCatching {
                    vaultFile.renameTo(File(context.filesDir, "vault.corrupt.${System.currentTimeMillis()}"))
                }
            }
            loadFailed = true
        }
        return Vault()
    }

    private fun saveLocked(vault: Vault) {
        if (loadFailed && vault.accounts.isEmpty() && vault.scrobble == ScrobbleKeys()) {
            // Refuse to overwrite a (possibly recoverable) vault with an empty one.
            return
        }
        val plain = vault.toJson().toString().toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val sealed = cipher.iv + cipher.doFinal(plain)
        val temp = File(context.filesDir, "vault.enc.tmp.${System.nanoTime()}")
        FileOutputStream(temp).use { out ->
            out.write(Base64.encodeToString(sealed, Base64.NO_WRAP).toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        if (vaultFile.exists()) {
            runCatching { vaultFile.copyTo(backupFile, overwrite = true) }
        }
        if (!temp.renameTo(vaultFile)) {
            vaultFile.delete()
            check(temp.renameTo(vaultFile)) { "vault rename failed" }
        }
        loadFailed = false
    }

    private fun tryDecrypt(file: File): Vault? {
        if (!file.exists()) return null
        return runCatching {
            val raw = Base64.decode(file.readText().trim(), Base64.NO_WRAP)
            val iv = raw.copyOfRange(0, IV_LEN)
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            val plain = cipher.doFinal(raw.copyOfRange(IV_LEN, raw.size))
            Vault.fromJson(String(plain, Charsets.UTF_8))
        }.getOrNull()
    }

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    companion object {
        private const val ALIAS = "tunevault_master_v1"
        private const val TRANSFORM = "AES/GCM/NoPadding"
        private const val IV_LEN = 12
        private val LOCK = Any()
    }
}
