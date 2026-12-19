package com.tunevault.helper.auth

import java.security.MessageDigest

/** SAPISIDHASH signing, identical to InnerTune/Metrolist/LastWave. */
object Sapisid {
    const val ORIGIN = "https://music.youtube.com"

    fun authorizationHeader(sapisid: String, timestampSeconds: Long = System.currentTimeMillis() / 1000): String {
        val payload = "$timestampSeconds $sapisid $ORIGIN"
        val digest = MessageDigest.getInstance("SHA-1").digest(payload.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${timestampSeconds}_$hex"
    }
}
