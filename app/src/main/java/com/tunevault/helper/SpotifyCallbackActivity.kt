package com.tunevault.helper

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.tunevault.helper.net.SpotifyAuth
import com.tunevault.helper.vault.CryptoVault

/** Returned to by Spotify PKCE authorization (deep link tunevault://spotify?code=…). */
class SpotifyCallbackActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val code = intent?.data?.getQueryParameter("code").orEmpty()
        val prefs = getSharedPreferences("spotify_pkce", MODE_PRIVATE)
        val verifier = prefs.getString("verifier", "").orEmpty()
        val clientId = prefs.getString("client_id", "").orEmpty()
        val vault = CryptoVault(this)
        val state = vault.load()
        Thread {
            val tokens = if (code.isNotBlank() && verifier.isNotBlank() && clientId.isNotBlank()) {
                runCatching { SpotifyAuth.exchangeCode(clientId, code, verifier) }.getOrNull()
            } else null
            val me = tokens?.let { runCatching { SpotifyAuth.me(it.accessToken) }.getOrNull() }
            runOnUiThread {
                if (tokens != null) {
                    state.scrobble = state.scrobble.copy(
                        spotifyClientId = clientId,
                        spotifyAccessToken = tokens.accessToken,
                        spotifyRefreshToken = tokens.refreshToken.ifBlank { state.scrobble.spotifyRefreshToken },
                        spotifyExpiresAt = tokens.expiresAt,
                        spotifyUser = me.orEmpty(),
                    )
                    vault.save(state)
                    Toast.makeText(this, "Spotify connected${me?.let { " as $it" }.orEmpty()}", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Spotify sign-in failed — check client ID and try again", Toast.LENGTH_LONG).show()
                }
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        }.start()
    }
}
