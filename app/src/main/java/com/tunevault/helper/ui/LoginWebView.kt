package com.tunevault.helper.ui

import android.annotation.SuppressLint
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.tunevault.helper.auth.CookieParser
import kotlinx.coroutines.delay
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

private fun isMusicOrigin(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase() ?: return false
    val host = uri.host?.lowercase() ?: return false
    val port = if (uri.port > 0) uri.port else 443
    return scheme == "https" && host == "music.youtube.com" && port == 443
}

/**
 * Full-screen Google sign-in, Mochy-style: no app bar, no chrome — just the
 * WebView, a floating close pill, and auto-detection the moment the session
 * lands on music.youtube.com (plus polling, because page-finished alone is
 * unreliable). Manual "Complete sign-in" remains as the fallback.
 */
@SuppressLint("SetJavaScriptEnabled")
@androidx.compose.runtime.Composable
fun LoginWebViewScreen(
    addingAccount: Boolean,
    onCaptured: (CapturedSession) -> Unit,
    onPasteInstead: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var hint by remember { mutableStateOf("Signing in with Google…") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var currentUrl by remember { mutableStateOf<String?>(null) }

    fun attemptExtract(view: WebView?, manual: Boolean) {
        if (finished || saving) return
        val cookies = CookieManager.getInstance().getCookie("https://music.youtube.com")
            ?: CookieManager.getInstance().getCookie("https://www.youtube.com")
        if (cookies == null || !CookieParser.hasAuthCookie(cookies)) {
            if (manual) hint = "Not signed in yet — finish the Google sign-in in the page."
            return
        }
        val target = view ?: return
        CookieManager.getInstance().flush()
        saving = true
        target.evaluateJavascript(YTCFG_PROBE) { raw ->
            val config = runCatching {
                if (raw == null || raw == "null") null else JSONObject(raw.trim('"').replace("\\\"", "\""))
            }.getOrNull()
            val loggedIn = config?.optString("loggedIn") == "true"
            if (config == null || !loggedIn) {
                if (manual) {
                    // Cookies exist before ytcfg flips LOGGED_IN on some accounts:
                    // accept them; the signed validator is the real gate.
                    finished = true
                    saving = false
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
                } else {
                    saving = false
                }
                return@evaluateJavascript
            }
            fun g(key: String) = config.optString(key, "").takeIf { it != "null" } ?: ""
            finished = true
            saving = false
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

    // Poll like LastWave: page-finished callbacks alone miss SPA navigations.
    LaunchedEffect(currentUrl) {
        while (!finished) {
            if (isMusicOrigin(currentUrl)) attemptExtract(webView, manual = false)
            delay(1200)
        }
    }

    BackHandler {
        val view = webView
        if (view != null && view.canGoBack() && !saving) view.goBack() else onBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.apply {
                stopLoading()
                destroy()
            }
            webView = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    @Suppress("DEPRECATION")
                    settings.allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    settings.allowUniversalAccessFromFileURLs = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.setSupportZoom(true)
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    // Google refuses embedded-WebView UAs; strip the markers.
                    settings.userAgentString = settings.userAgentString
                        .replace("; wv", "")
                        .replace(Regex("Version/\\S+ "), "")
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView, newProgress: Int) {
                            progress = newProgress
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                            currentUrl = url
                            if (isMusicOrigin(url)) hint = "Detected YouTube Music — finishing sign-in…"
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            currentUrl = url
                            progress = 100
                            if (isMusicOrigin(url)) attemptExtract(view, manual = false)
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

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
            )
        }

        // Floating close pill — the only chrome on the sign-in screen.
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 6.dp,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp).size(44.dp)
                .clip(CircleShape)
                .clickable { onBack() },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Close, contentDescription = "Close sign-in")
            }
        }

        // Floating action pill pinned above the system navigation bar.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .navigationBarsPadding().imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 10.dp,
                tonalElevation = 4.dp,
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 2,
                    )
                    Button(
                        onClick = { attemptExtract(webView, manual = true) },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.height(48.dp),
                    ) { Text("Complete sign-in", maxLines = 1) }
                    TextButton(onClick = onPasteInstead) { Text("Paste", maxLines = 1) }
                }
            }
        }

        if (saving) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
    }
}
