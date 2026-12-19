package com.tunevault.helper.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.tunevault.helper.auth.CookieParser
import org.json.JSONObject

data class CapturedSession(
    val cookie: String,
    val visitorData: String,
    val dataSyncId: String,
    val authUser: String,
    val pageId: String,
    val loggedIn: Boolean,
)

/**
 * Clears Google/YouTube cookies so a newly added account cannot bleed into
 * the previous one (BitChord clears by name; we clear by expiring domains).
 */
fun clearGoogleCookies() {
    val manager = CookieManager.getInstance()
    for (domain in listOf(
        "https://music.youtube.com", "https://www.youtube.com",
        "https://accounts.google.com", "https://www.google.com",
    )) {
        // Expire every cookie for the origin by setting epoch dates.
        val raw = manager.getCookie(domain) ?: continue
        for (part in raw.split(';')) {
            val name = part.substringBefore('=').trim()
            if (name.isNotEmpty()) {
                manager.setCookie(domain, "$name=; Max-Age=0; Path=/; Domain=${domain.removePrefix("https://")}")
            }
        }
    }
    manager.flush()
}

private const val YTCFG_PROBE = """
(function () {
  try {
    if (!window.ytcfg || !window.ytcfg.get) return null;
    var get = function (key) {
      var value = window.ytcfg.get(key);
      return (value === undefined || value === null || value === '') ? null : String(value);
    };
    return {
      loggedIn: String(!!window.ytcfg.get('LOGGED_IN')),
      pageId: get('DELEGATED_SESSION_ID'),
      dataSyncId: get('DATASYNC_ID'),
      authUser: get('SESSION_INDEX'),
      visitorData: get('VISITOR_DATA'),
      clientVersion: get('INNERTUBE_CLIENT_VERSION')
    };
  } catch (e) { return null; }
})()
"""

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginWebViewScreen(
    addingAccount: Boolean,
    onCaptured: (CapturedSession) -> Unit,
    onPasteInstead: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var hint by remember { mutableStateOf("Sign in with Google, then tap Complete sign-in.") }
    var webView by remember { mutableStateOf<WebView?>(null) }

    fun attemptExtract(view: WebView?) {
        val cookies = CookieManager.getInstance().getCookie("https://music.youtube.com")
            ?: CookieManager.getInstance().getCookie("https://www.youtube.com")
        if (cookies == null || !CookieParser.hasAuthCookie(cookies)) {
            hint = "Not signed in yet — finish the Google sign-in in the page above."
            return
        }
        CookieManager.getInstance().flush()
        val target = view ?: run {
            hint = "Page is still loading — try again in a second."
            return
        }
        target.evaluateJavascript(YTCFG_PROBE) { raw ->
            val config = runCatching {
                if (raw == null || raw == "null") null else JSONObject(raw.trim('"').replace("\\\"", "\""))
            }.getOrNull()
            val loggedIn = config?.optString("loggedIn") == "true"
            if (config == null || !loggedIn) {
                // Some accounts expose cookies before ytcfg flips LOGGED_IN;
                // accept a SAPISID-bearing cookie with visitor data missing —
                // the validator in the next step is the real gate.
                onCaptured(
                    CapturedSession(
                        cookie = cookies,
                        visitorData = config?.optString("visitorData").orEmpty(),
                        dataSyncId = config?.optString("dataSyncId").orEmpty(),
                        authUser = config?.optString("authUser").orEmpty().ifBlank { "0" },
                        pageId = config?.optString("pageId").orEmpty(),
                        loggedIn = false,
                    ),
                )
                return@evaluateJavascript
            }
            fun g(key: String) = config.optString(key, "").takeIf { it != "null" } ?: ""
            onCaptured(
                CapturedSession(
                    cookie = cookies,
                    visitorData = g("visitorData"),
                    dataSyncId = g("dataSyncId"),
                    authUser = g("authUser").ifBlank { "0" },
                    pageId = g("pageId"),
                    loggedIn = true,
                ),
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { webView?.destroy() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (addingAccount) "Add account" else "Sign in to YouTube Music") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(hint, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { attemptExtract(webView) },
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) { Text("Complete sign-in") }
                    Spacer(Modifier.width(4.dp))
                    TextButton(onClick = onPasteInstead) { Text("Paste instead") }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.userAgentString = settings.userAgentString
                            .replace("; wv", "")
                            .replace(Regex("Version/\\S+ "), "")
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView, url: String) {
                                super.onPageFinished(view, url)
                                if (url.startsWith("https://music.youtube.com")) {
                                    hint = "Looks signed in. Tap Complete sign-in to save this account."
                                }
                            }
                        }
                        val startUrl = if (addingAccount) {
                            "https://accounts.google.com/AddSession?continue=https%3A%2F%2Fmusic.youtube.com%2F&service=youtube"
                        } else {
                            "https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmusic.youtube.com%2F&service=youtube&passive=true"
                        }
                        loadUrl(startUrl)
                        webView = this
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
