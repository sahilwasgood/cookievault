package com.tunevault.helper.vault

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.tunevault.helper.model.Vault
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted-at-rest vault: a single JSON document sealed with AES-256-GCM
 * under an Android Keystore key that never leaves the device. Replaces the
 * deprecated Jetpack Security EncryptedSharedPreferences (final release
 * 1.1.0, 2025) — same protection, no dead dependency. The vault file is
 * excluded from backups (allowBackup=false) because a restored copy cannot
 * be unwrapped by a different device's Keystore anyway.
 */
class CryptoVault(private val context: Context) {

    private val vaultFile: File get() = File(context.filesDir, "vault.enc")

    fun load(): Vault {
        val file = vaultFile
        if (!file.exists()) return Vault()
        return runCatching {
            val raw = Base64.decode(file.readText().trim(), Base64.NO_WRAP)
            val iv = raw.copyOfRange(0, IV_LEN)
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            val plain = cipher.doFinal(raw.copyOfRange(IV_LEN, raw.size))
            Vault.fromJson(String(plain, Charsets.UTF_8))
        }.getOrElse {
            // Unreadable (key rotated / file restored from another device):
            // keep the corrupt file for forensics, start empty rather than crash.
            runCatching { file.renameTo(File(context.filesDir, "vault.corrupt.${System.currentTimeMillis()}")) }
            Vault()
        }
    }

    fun save(vault: Vault) {
        val plain = vault.toJson().toString().toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val sealed = cipher.iv + cipher.doFinal(plain)
        val temp = File(context.filesDir, "vault.enc.tmp")
        temp.writeText(Base64.encodeToString(sealed, Base64.NO_WRAP))
        if (!temp.renameTo(vaultFile)) {
            vaultFile.delete()
            temp.renameTo(vaultFile)
        }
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
    }
}
