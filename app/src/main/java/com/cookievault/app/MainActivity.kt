package com.cookievault.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.KeyboardArrowRight
import com.cookievault.app.net.SyncCrypto
import com.cookievault.app.net.SyncOffer
import com.cookievault.app.net.SyncServer
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight as W800
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cookievault.app.auth.CookieParser
import com.cookievault.app.model.AccountStatus
import com.cookievault.app.model.GoogleAccount
import com.cookievault.app.model.ScrobbleKeys
import com.cookievault.app.model.Vault
import com.cookievault.app.net.AccountValidator
import com.cookievault.app.net.Scrobblers
import com.cookievault.app.net.SpotifyAuth
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.cookievault.app.ui.CapturedSession
import com.cookievault.app.ui.LoginWebViewScreen
import com.cookievault.app.ui.clearGoogleCookies
import com.cookievault.app.vault.CryptoVault
import com.cookievault.app.widget.AccountWidget
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AssistChip
import com.cookievault.app.shizuku.ShizukuHelper
import com.cookievault.app.ui.AppearanceState
import com.cookievault.app.ui.IconSwitcher
import com.cookievault.app.ui.Looks
import com.cookievault.app.ui.Glass
import com.cookievault.app.ui.GlassBlur.blurCompat
import com.cookievault.app.ui.LocalAppTokens
import com.cookievault.app.ui.AppTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

fun clipboardClearSeconds(context: Context): Int =
    context.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE).getInt("clip_clear_seconds", 60)

/** Copies and schedules a clipboard clear (tokens are credentials). */
fun copySecret(context: Context, label: String, text: String, minimize: Boolean = false) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    val clip = ClipData.newPlainText(label, text)
    if (android.os.Build.VERSION.SDK_INT >= 33) {
        clip.description.extras = android.os.PersistableBundle().apply {
            putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    clipboard.setPrimaryClip(clip)
    if (context.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE).getBoolean("island_overlay", false)) {
        com.cookievault.app.ui.IslandOverlay.show(context, label)
    }
    val clearSecs = clipboardClearSeconds(context)
    Toast.makeText(
        context,
        if (clearSecs > 0) "Copied \u2014 clears in ${clearSecs}s" else "Copied",
        Toast.LENGTH_SHORT,
    ).show()
    // Ente Auth-style: optionally drop to the home screen right after copying
    // so the user can paste straight into their player. Off unless enabled.
    if (minimize && context.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE).getBoolean("minimize_on_copy", false)) {
        val act = context as? android.app.Activity
        if (act != null) act.moveTaskToBack(true)
        else context.startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
    if (clearSecs > 0) {
        Handler(Looper.getMainLooper()).postDelayed({
            runCatching {
                val current = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                if (current == text) clipboard.clearPrimaryClip()
            }
        }, clearSecs * 1000L)
    }
}

private fun hueFor(id: String): Float = (abs(id.hashCode()) % 360).toFloat()

private val dateFmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())

fun relativeTime(ts: Long): String {
    val mins = (System.currentTimeMillis() - ts) / 60_000
    return when {
        mins < 1 -> "just now"
        mins < 60 -> "${mins}m ago"
        mins < 60 * 24 -> "${mins / 60}h ago"
        else -> "${mins / (60 * 24)}d ago"
    }
}

sealed interface Sheet {
    data object Accounts : Sheet
    data object Keys : Sheet
    data object Settings : Sheet
    data object SettingsAppearance : Sheet
    data object SettingsBehaviour : Sheet
    data object SettingsSharing : Sheet
    data object Sync : Sheet
    data class Detail(val accountId: String) : Sheet
    data object AddMethod : Sheet
    data object AddWeb : Sheet
    data object AddPaste : Sheet
    data class RefreshWeb(val accountId: String) : Sheet
}

private val ManropeFamily: FontFamily
    get() = FontFamily(
        Font(R.font.manrope_400, FontWeight.Normal),
        Font(R.font.manrope_500, FontWeight.Medium),
        Font(R.font.manrope_600, FontWeight.SemiBold),
        Font(R.font.manrope_700, FontWeight.Bold),
        Font(R.font.manrope_800, FontWeight.Black),
    )

private val OutfitFamily: FontFamily
    get() = FontFamily(
        Font(R.font.outfit_400, FontWeight.Normal),
        Font(R.font.outfit_500, FontWeight.Medium),
        Font(R.font.outfit_600, FontWeight.SemiBold),
        Font(R.font.outfit_700, FontWeight.Bold),
    )

private fun resolveFontFamily(name: String): FontFamily = when (name) {
    "System" -> FontFamily.Default
    "Outfit" -> OutfitFamily
    else -> ManropeFamily
}

private fun Typography.withManrope(f: FontFamily): Typography = Typography(
    displayLarge = displayLarge.copy(fontFamily = f),
    displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f),
    headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f),
    headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f),
    titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f),
    bodyLarge = bodyLarge.copy(fontFamily = f, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = bodyMedium.copy(fontFamily = f, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = bodySmall.copy(fontFamily = f, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = labelLarge.copy(fontFamily = f),
    labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f),
)

private fun scaledShapes(factor: Float): Shapes = Shapes(
    extraSmall = RoundedCornerShape((8 * factor).dp),
    small = RoundedCornerShape((12 * factor).dp),
    medium = RoundedCornerShape((16 * factor).dp),
    large = RoundedCornerShape((24 * factor).dp),
    extraLarge = RoundedCornerShape((32 * factor).dp),
)

private val expressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1002)
        }
        setContent {
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            var appearance by remember { mutableStateOf(AppearanceState.load(this)) }
            fun applyAppearance(new: AppearanceState) {
                val iconChanged = new.iconVariant != appearance.iconVariant
                appearance = new
                AppearanceState.save(this, new)
                if (iconChanged) IconSwitcher.apply(this, new.iconVariant)
            }
            // Day/night auto theme (Prism-style): light 07:00-19:00, dark otherwise;
            // recomputed minutely so it flips over while the app sits open.
            var minuteTick by remember { mutableStateOf(0) }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                while (true) { kotlinx.coroutines.delay(60_000); minuteTick++ }
            }
            val hourOfDay = remember(minuteTick) {
                java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            }
            val dark = if (appearance.dayNight) hourOfDay < 7 || hourOfDay >= 19
                else when (appearance.themeMode) {
                    "light" -> false
                    "dark" -> true
                    else -> systemDark
                }
            val shapes = remember(appearance.cornerFactor) { scaledShapes(appearance.cornerFactor) }
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density * appearance.densityFactor, appearance.fontScale),
                LocalAppTokens provides AppTokens(
                    cornerCard = 24f * appearance.cornerFactor,
                    cornerRow = 20f * appearance.cornerFactor,
                    cornerSheet = 28f * appearance.cornerFactor,
                ),
            ) {
                MaterialTheme(
                    colorScheme = Looks.scheme(this, appearance.look, dark, appearance.accentHex, appearance.pureBlack, appearance.dynamicColor),
                    typography = Typography().withManrope(resolveFontFamily(appearance.fontFamily)),
                    shapes = shapes,
                ) {
                    CookieVaultRoot(
                        appearance = appearance,
                        onAppearanceChange = { applyAppearance(it) },
                    )
                }
            }
        }
    }
}

/** Returned to by Last.fm browser authorization (deep link cookievault://lastfm?token=…). */
class LastFmCallbackActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val token = intent?.data?.getQueryParameter("token").orEmpty()
        val vault = CryptoVault(this)
        val state = vault.load()
        Thread {
            val session = if (token.isNotBlank() && state.scrobble.lastFmApiKey.isNotBlank()) {
                runCatching {
                    Scrobblers.lastFmExchange(state.scrobble.lastFmApiKey, state.scrobble.lastFmSecret, token)
                }.getOrNull()
            } else null
            runOnUiThread {
                if (session != null) {
                    vault.update { current ->
                    current.scrobble = current.scrobble.copy(
                        lastFmUsername = session.username,
                        lastFmSession = session.sessionKey,
                    )
                    }
                    Toast.makeText(this, "Last.fm connected as ${session.username}", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Last.fm sign-in failed — check keys and try again", Toast.LENGTH_LONG).show()
                }
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        }.start()
    }
}

/**
 * Echo Music's navigation bar: stock Material3 NavigationBar with
 * active/inactive icon tinting, optional slim (icon-only) mode, and a
 * pure-black container in dark theme. Selected indicator uses
 * secondaryContainer like Metrolist's expressive rail.
 */
@Composable
private fun EchoNavBar(
    current: Sheet,
    onSelect: (Sheet) -> Unit,
    slim: Boolean,
    pureBlack: Boolean,
) {
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val container = if (pureBlack && dark) Color.Black else MaterialTheme.colorScheme.surfaceContainer
    androidx.compose.material3.NavigationBar(containerColor = container) {
        data class Tab(val sheet: Sheet, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
        val tabs = listOf(
            Tab(Sheet.Accounts, "Accounts", Icons.Filled.AccountCircle),
            Tab(Sheet.Keys, "Keys", Icons.Filled.Lock),
            Tab(Sheet.Settings, "Settings", Icons.Filled.Settings),
        )
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = current == tab.sheet,
                onClick = { onSelect(tab.sheet) },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = if (slim) null else {
                    { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                },
                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FloatingNavBar(
    current: Sheet,
    onSelect: (Sheet) -> Unit,
    pureBlack: Boolean,
) {
    // Echo Music's default FloatingNavigationToolbar: a centered percent-50
    // pill, hairline border, only the selected tab shows its label, and the
    // indicator slides on a spring. Sits above the system navigation bar.
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val container = if (pureBlack && dark) Color.Black
        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
    Box(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Real backdrop blur makes the capsule read as glass over content (API 31+).
        Box(
            Modifier.widthIn(max = 480.dp).height(56.dp)
                .blurCompat()
                .clip(CircleShape)
                .background(container.copy(alpha = container.alpha * 0.55f)),
        )
        Surface(
            shape = CircleShape,
            color = container,
            shadowElevation = 10.dp,
            tonalElevation = 4.dp,
            border = androidx.compose.foundation.BorderStroke(
                1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
            ),
            modifier = Modifier.widthIn(max = 480.dp),
        ) {
            Row(
                Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                data class Tab(val sheet: Sheet, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
                val tabs = listOf(
                    Tab(Sheet.Accounts, "Accounts", Icons.Filled.AccountCircle),
                    Tab(Sheet.Keys, "Keys", Icons.Filled.Lock),
                    Tab(Sheet.Settings, "Settings", Icons.Filled.Settings),
                )
                tabs.forEach { tab ->
                    val selected = current == tab.sheet
                    val bg by animateColorAsState(
                        if (selected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f) else Color.Transparent,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.72f, stiffness = 320f,
                        ),
                        label = "navPill",
                    )
                    val scale by animateFloatAsState(
                        if (selected) 1.12f else 1f,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.72f, stiffness = 320f,
                        ),
                        label = "navScale",
                    )
                    val hPad by androidx.compose.animation.core.animateDpAsState(
                        if (selected) 16.dp else 12.dp,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.72f, stiffness = 320f,
                        ),
                        label = "navPad",
                    )
                    Row(
                        Modifier.clip(CircleShape).background(bg)
                            .clickable { onSelect(tab.sheet) }
                            .padding(horizontal = hPad, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
                        )
                        androidx.compose.animation.AnimatedVisibility(
                            visible = selected,
                            enter = androidx.compose.animation.expandHorizontally(
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = 0.72f, stiffness = 320f,
                                ),
                            ) + androidx.compose.animation.fadeIn(
                                animationSpec = androidx.compose.animation.core.tween(180),
                            ),
                            exit = androidx.compose.animation.shrinkHorizontally(
                                animationSpec = androidx.compose.animation.core.tween(120),
                            ) + androidx.compose.animation.fadeOut(
                                animationSpec = androidx.compose.animation.core.tween(120),
                            ),
                        ) {
                            Text(
                                tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
private fun CookieVaultRoot(
    appearance: AppearanceState,
    onAppearanceChange: (AppearanceState) -> Unit,
) {
    val context = LocalContext.current
    val crypto = remember { CryptoVault(context.applicationContext) }
    var vaultState by remember { mutableStateOf(crypto.load()) }
    var sheet by remember { mutableStateOf<Sheet>(Sheet.Accounts) }
    var pasteTargetApp by remember { mutableStateOf("Generic") }
    var islandText by remember { mutableStateOf<String?>(null) }
    fun showIsland(message: String) { islandText = message }
    androidx.compose.runtime.LaunchedEffect(islandText) {
        if (islandText != null) {
            delay(2600)
            islandText = null
        }
    }
    val scope = rememberCoroutineScope()

    fun save(vault: Vault) {
        crypto.save(vault)
        vaultState = vault
        AccountWidget.refreshAll(context.applicationContext)
    }

    fun upsert(account: GoogleAccount) {
        val next = vaultState.accounts.toMutableList()
        // Same Google login re-added (e.g. paste after WebView sign-in) must not
        // duplicate: merge into the existing entry by signing-cookie identity.
        val incomingSid = CookieParser.sapisid(account.cookie)
        val sameSid = incomingSid?.let { sid ->
            next.firstOrNull { it.id != account.id && CookieParser.sapisid(it.cookie) == sid }
        }
        val merged = if (sameSid != null) account.copy(id = sameSid.id) else account
        val idx = next.indexOfFirst { it.id == merged.id }
        if (idx >= 0) next[idx] = merged else next.add(merged)
        save(vaultState.copy(accounts = next, activeAccountId = merged.id))
    }

    fun validate(account: GoogleAccount) {
        scope.launch(Dispatchers.IO) {
            // Fetch visitorData first so the signed call carries it.
            val withVisitor = if (account.visitorData.isBlank()) {
                account.copy(visitorData = AccountValidator.fetchFreshVisitorData().orEmpty())
            } else account
            val result = AccountValidator.validate(withVisitor)
            val fetched = if (result.state == AccountValidator.State.VALID) {
                AccountValidator.fetchProfiles(withVisitor)
            } else null
            val profiles = fetched?.profiles?.takeIf { it.isNotEmpty() } ?: withVisitor.profiles
            val activeProfileId = when {
                withVisitor.activeProfileId != null && profiles.any { it.id == withVisitor.activeProfileId } ->
                    withVisitor.activeProfileId
                else -> profiles.firstOrNull { it.isSelected }?.id ?: profiles.firstOrNull()?.id
            }
            val updated = withVisitor.copy(
                status = when (result.state) {
                    AccountValidator.State.VALID -> AccountStatus.VALID
                    AccountValidator.State.EXPIRED -> AccountStatus.EXPIRED
                    AccountValidator.State.UNKNOWN -> account.status
                },
                profiles = profiles,
                activeProfileId = activeProfileId,
                lastValidatedAt = System.currentTimeMillis(),
                name = result.name.ifBlank { account.name },
                email = result.email.ifBlank { fetched?.email.orEmpty() }.ifBlank { account.email },
                handle = result.handle.ifBlank { account.handle },
            )
            withContext(Dispatchers.Main) {
                if (vaultState.accounts.any { it.id == updated.id }) upsert(updated)
                showIsland(
                    when (result.state) {
                        AccountValidator.State.VALID -> "Valid \u2014 ${updated.displayName}"
                        AccountValidator.State.EXPIRED -> "Expired \u2014 tap the card to re-sign-in"
                        AccountValidator.State.UNKNOWN -> "Couldn't verify (network) \u2014 status unchanged"
                    },
                )
            }
        }
    }

    fun onCaptured(session: CapturedSession, replaceId: String?) {
        val base = replaceId?.let { id -> vaultState.accounts.firstOrNull { it.id == id } }
        val sameUser = base != null &&
            CookieParser.sapisid(base.cookie) == CookieParser.sapisid(session.cookie)
        val account = (if (sameUser) base!! else GoogleAccount()).copy(
            cookie = session.cookie,
            visitorData = session.visitorData,
            dataSyncId = CookieParser.sanitizeDataSyncId(session.dataSyncId),
            authUser = session.authUser.ifBlank { "0" },
            pageId = session.pageId,
            status = AccountStatus.UNKNOWN,
            lastValidatedAt = 0L,
        )
        clearGoogleCookies()
        upsert(account)
        validate(account)
        showIsland("Signed in \u2014 validating\u2026")
        sheet = Sheet.Accounts
    }

    // System back walks the in-app stack instead of exiting from everywhere.
    // (The sign-in WebView registers its own BackHandler for history first.)
    androidx.activity.compose.BackHandler(
        enabled = sheet !is Sheet.Accounts && sheet !is Sheet.AddWeb && sheet !is Sheet.RefreshWeb,
    ) {
        sheet = when (sheet) {
            Sheet.AddPaste -> Sheet.AddMethod
            Sheet.SettingsAppearance, Sheet.SettingsBehaviour, Sheet.SettingsSharing, Sheet.Sync -> Sheet.Settings
            else -> Sheet.Accounts
        }
    }

    Scaffold(
        topBar = {
            if (sheet !is Sheet.AddWeb && sheet !is Sheet.RefreshWeb) {
            TopAppBar(
                title = {
                    if (sheet is Sheet.Accounts) {
                        Text("Cookie Vault", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    if (sheet is Sheet.Accounts) {
                        TextButton(onClick = { sheet = Sheet.AddMethod }) {
                            Icon(Icons.Filled.Add, contentDescription = "Add account")
                            Spacer(Modifier.width(4.dp))
                            Text("Add account", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                },
            )
            }
        },
        bottomBar = {
            if (sheet is Sheet.Accounts || sheet is Sheet.Keys || sheet is Sheet.Settings) {
                if (appearance.navStyle == "Docked") {
                    EchoNavBar(
                        current = sheet,
                        onSelect = { sheet = it },
                        slim = appearance.navSlim,
                        pureBlack = appearance.pureBlack,
                    )
                } else {
                    FloatingNavBar(
                        current = sheet,
                        onSelect = { sheet = it },
                        pureBlack = appearance.pureBlack,
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            // Liquid-glass backdrop: soft primary/tertiary glows the translucent glass cards sit on.
            Box(
                Modifier.size(420.dp).align(Alignment.TopEnd)
                    .graphicsLayer { translationX = 140.dp.toPx(); translationY = -120.dp.toPx() }
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), Color.Transparent))),
            )
            Box(
                Modifier.size(380.dp).align(Alignment.BottomStart)
                    .graphicsLayer { translationX = -120.dp.toPx(); translationY = 100.dp.toPx() }
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f), Color.Transparent))),
            )
            AnimatedContent(
                targetState = sheet,
                transitionSpec = {
                    if (appearance.reduceMotion) {
                        fadeIn(androidx.compose.animation.core.tween(120)) togetherWith
                            fadeOut(androidx.compose.animation.core.tween(120))
                    } else if (targetState is Sheet.Detail) {
                        (fadeIn(androidx.compose.animation.core.tween(220)) +
                            scaleIn(initialScale = 0.96f, animationSpec = androidx.compose.animation.core.tween(220)) +
                            slideInVertically(initialOffsetY = { it / 6 }, animationSpec = androidx.compose.animation.core.tween(220))) togetherWith
                            (fadeOut(androidx.compose.animation.core.tween(160)) + scaleOut(targetScale = 0.98f))
                    } else {
                        (fadeIn() + slideInHorizontally { it / 3 }) togetherWith
                            (fadeOut() + slideOutHorizontally { -it / 3 })
                    }
                },
                label = "sheet",
            ) { current ->
            when (val currentSheet = current) {
                Sheet.Accounts -> AccountsScreen(
                    cardStyle = appearance.cardStyle,
                    vault = vaultState,
                    onSelect = { sheet = Sheet.Detail(it) },
                    onAdd = { sheet = Sheet.AddMethod },
                    onValidate = { validate(it) },
                    onValidateAll = { vaultState.accounts.forEach { validate(it) } },
                    onQuickCopy = { acc ->
                        showIsland("Token copied")
                        copySecret(
                            context,
                            "Cookie Vault token",
                            CookieParser.buildTokenText(acc.cookie, acc.visitorData, acc.effectiveDataSyncId, acc.authUser, acc.name, acc.email, acc.handle),
                            minimize = true,
                        )
                    },
                )
                is Sheet.Detail -> AccountDetailScreen(
                    account = vaultState.accounts.firstOrNull { it.id == currentSheet.accountId },
                    onBack = { sheet = Sheet.Accounts },
                    onCopy = { label, text -> copySecret(context, label, text, minimize = true); showIsland("Copied $label") },
                    onValidate = { validate(it) },
                    onRefresh = { sheet = Sheet.RefreshWeb(it) },
                    onDelete = { acc ->
                        val next = vaultState.accounts.filter { it.id != acc.id }.toMutableList()
                        save(vaultState.copy(accounts = next, activeAccountId = next.firstOrNull()?.id))
                        sheet = Sheet.Accounts
                    },
                    onSelectProfile = { profileId ->
                        val current = vaultState.accounts.firstOrNull { it.id == currentSheet.accountId }
                        if (current != null) upsert(current.copy(activeProfileId = profileId))
                    },
                )
                Sheet.AddMethod -> AddMethodScreen(
                    selectedPlayer = pasteTargetApp,
                    onPlayerSelected = { pasteTargetApp = it },
                    onWeb = { clearGoogleCookies(); sheet = Sheet.AddWeb },
                    onPaste = { sheet = Sheet.AddPaste },
                    onBack = { sheet = Sheet.Accounts },
                )
                Sheet.AddWeb -> LoginWebViewScreen(
                    addingAccount = true,
                    onCaptured = { onCaptured(it, replaceId = null) },
                    onPasteInstead = { sheet = Sheet.AddPaste },
                    onBack = { sheet = Sheet.Accounts },
                )
                is Sheet.RefreshWeb -> LoginWebViewScreen(
                    addingAccount = false,
                    onCaptured = { onCaptured(it, replaceId = currentSheet.accountId) },
                    onPasteInstead = { sheet = Sheet.AddPaste },
                    onBack = { sheet = Sheet.Detail(currentSheet.accountId) },
                )
                Sheet.AddPaste -> PasteAccountScreen(
                    targetApp = pasteTargetApp,
                    onBack = { sheet = Sheet.AddMethod },
                    onSave = { account ->
                        upsert(account)
                        validate(account)
                        sheet = Sheet.Accounts
                    },
                )
                Sheet.Keys -> KeysScreen(
                    keys = vaultState.scrobble,
                    onSave = { keys -> save(vaultState.copy(scrobble = keys)) },
                    onCopy = { label, text -> copySecret(context, label, text, minimize = true) },
                )
                Sheet.Settings -> SettingsScreen(
                    previewAccount = vaultState.accounts.firstOrNull(),
                    keysSummary = listOf(vaultState.scrobble.listenBrainzToken, vaultState.scrobble.lastFmSession, vaultState.scrobble.spotifyAccessToken, vaultState.scrobble.discordToken).count { it.isNotBlank() }.let { "$it of 4 connected" },
                    appearance = appearance,
                    onAppearanceChange = onAppearanceChange,
                    onOpen = { sheet = it },
                )
                Sheet.SettingsAppearance -> AppearanceSettingsPage(
                    appearance = appearance,
                    onAppearanceChange = onAppearanceChange,
                    onBack = { sheet = Sheet.Settings },
                )
                Sheet.SettingsBehaviour -> BehaviourSettingsPage(
                    appearance = appearance,
                    onAppearanceChange = onAppearanceChange,
                    onBack = { sheet = Sheet.Settings },
                )
                Sheet.SettingsSharing -> SharingSettingsPage(
                    appearance = appearance,
                    onAppearanceChange = onAppearanceChange,
                    onBack = { sheet = Sheet.Settings },
                )
                Sheet.Sync -> SyncSettingsPage(
                    accountsJson = {
                        JSONArray().apply { vaultState.accounts.forEach { put(it.toJson()) } }.toString()
                    },
                    onReceived = { json ->
                        runCatching {
                            val arr = JSONArray(json)
                            var n = 0
                            for (i in 0 until arr.length()) {
                                val acc = GoogleAccount.fromJson(arr.getJSONObject(i))
                                upsert(acc)
                                validate(acc)
                                n++
                            }
                            showIsland("Synced $n account(s)")
                        }
                    },
                    onBack = { sheet = Sheet.Settings },
                )
            }
            }
            // Dynamic-island-style status pill (in-app; the over-other-apps
            // variant lives in IslandOverlay and is toggled in Settings).
            androidx.compose.animation.AnimatedVisibility(
                visible = islandText != null,
                enter = (androidx.compose.animation.scaleIn(
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = 0.62f, stiffness = 320f,
                    ),
                    initialScale = 0.6f,
                ) + androidx.compose.animation.slideInVertically(
                    initialOffsetY = { -it / 2 },
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = 0.8f, stiffness = 320f,
                    ),
                ) + androidx.compose.animation.fadeIn()),
                exit = androidx.compose.animation.scaleOut(
                    animationSpec = androidx.compose.animation.core.tween(160),
                ) + androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(160),
                ),
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            islandText.orEmpty(),
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(status: AccountStatus) {
    val (label, color) = when (status) {
        AccountStatus.VALID -> "Valid" to Color(0xFF34D399)
        AccountStatus.EXPIRED -> "Expired" to Color(0xFFF87171)
        AccountStatus.UNKNOWN -> "Not checked" to Color(0xFFFBBF24)
    }
    SuggestionChip(onClick = {}, label = { Text(label, color = color) })
}

@Composable
private fun AccountsScreen(
    vault: Vault,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    onValidate: (GoogleAccount) -> Unit,
    onValidateAll: () -> Unit = {},
    onQuickCopy: (GoogleAccount) -> Unit = {},
    cardStyle: String = "Gradient",
) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
    ) {
        if (vault.accounts.isEmpty()) {
            Spacer(Modifier.height(48.dp))
            Box(
                Modifier.size(132.dp).align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(38.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(56.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "No accounts yet",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Sign in once and Cookie Vault keeps each login ready to copy into Metrolist, Prism, BitChord or LastWave.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onAdd, modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 54.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add your first account", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            return@Column
        }

        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
        val validCount = vault.accounts.count { it.status == AccountStatus.VALID }
        Text(greeting, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${vault.accounts.size} account${if (vault.accounts.size == 1) "" else "s"} \u00b7 $validCount valid" +
                    "" +
                    " \u2014 tap a card to copy its token.",
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onValidateAll) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(4.dp)); Text("Validate all", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(16.dp))
        vault.accounts.forEach { account ->
            val hue = hueFor(account.id)
            Card(
                onClick = { onSelect(account.id) },
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (cardStyle == "Glass") {
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                ),
                border = if (cardStyle == "Glass") {
                    androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                } else null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(96.dp)

                        .then(
                            if (cardStyle == "Flat") {
                                Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                            } else {
                                val alphaScale = if (cardStyle == "Glass") 0.55f else 1f
                                Modifier.background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.hsv(hue, 0.62f, 0.52f).copy(alpha = alphaScale),
                                            Color.hsv((hue + 55f) % 360f, 0.62f, 0.52f).copy(alpha = alphaScale),
                                        ),
                                    ),
                                )
                            },
                        ),
                ) {
                    Box(
                        Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(account.initials, color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(account.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                account.email.ifBlank { account.handle }.ifBlank { "Signed in" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        StatusChip(account.status)
                    }
                    if (account.status == AccountStatus.EXPIRED) {
                        Text(
                            "Expired \u2014 tap the card, then Re-sign-in",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFF87171),
                        )
                    } else if (account.lastValidatedAt > 0) {
                        Text(
                            "Checked ${relativeTime(account.lastValidatedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onQuickCopy(account) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = CircleShape,
                        ) { Text("Copy token", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        FilledTonalButton(
                            onClick = { onValidate(account) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Validate")
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Tip: add the Cookie Vault widget and bind it to an account \u2014 one tap copies its token.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(88.dp))
    }
}

@Composable
private fun CopyTile(title: String, preview: String, flat: Boolean = false, onClick: () -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var copied by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }
    val handleClick: () -> Unit = {
        onClick()
        copied = true
        if (context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE).getBoolean("haptics", true)) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    val rowModifier = if (flat) {
        Modifier.fillMaxWidth().clickable { handleClick() }
            .padding(horizontal = 18.dp, vertical = 13.dp)
    } else {
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { handleClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    }
    Row(
        rowModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(preview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (copied) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF34D399))
            Spacer(Modifier.width(6.dp))
            Text("Copied", color = Color(0xFF34D399), fontWeight = FontWeight.SemiBold)
        } else {
            Text("Copy", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountDetailScreen(
    account: GoogleAccount?,
    onBack: () -> Unit,
    onCopy: (String, String) -> Unit,
    onValidate: (GoogleAccount) -> Unit,
    onRefresh: (String) -> Unit,
    onDelete: (GoogleAccount) -> Unit,
    onSelectProfile: (String) -> Unit = {},
) {
    if (account == null) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text("Account not found.", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back to accounts", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        return
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }
    var showClients by remember { mutableStateOf(false) }
    val hue = hueFor(account.id)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
    ) {
        TextButton(onClick = onBack) { Text("← Accounts", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Box(
            Modifier.fillMaxWidth().height(176.dp).clip(RoundedCornerShape(28.dp))

                .background(Brush.linearGradient(listOf(Color.hsv(hue, 0.62f, 0.46f), Color.hsv((hue + 70f) % 360f, 0.62f, 0.40f)))),
        ) {
            Box(
                Modifier.size(150.dp).align(Alignment.BottomEnd)
                    .graphicsLayer { translationX = 40.dp.toPx(); translationY = 50.dp.toPx() }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(22.dp)) {
                Text(account.initials, style = MaterialTheme.typography.displaySmall, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Black, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Text(account.displayName, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(account.email.ifBlank { account.handle }, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                StatusChip(account.status)
            }
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                onCopy(
                    "Cookie Vault token",
                    CookieParser.buildTokenText(
                        account.cookie, account.visitorData, account.effectiveDataSyncId, account.authUser,
                        account.name, account.email, account.handle,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = CircleShape,
        ) { Text("Copy full token", maxLines = 1) }
        if (account.profiles.size > 1) {
            Spacer(Modifier.height(18.dp))
            Text("Channels", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            account.profiles.forEach { profile ->
                CopyTile(
                    title = profile.name.ifBlank { profile.handle }.ifBlank { "Channel" } + if (profile.isBrand) " \u00b7 brand" else "",
                    preview = profile.handle.ifBlank { profile.pageId.ifBlank { "personal" } },
                ) { onSelectProfile(profile.id) }
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "Active: ${account.activeProfile?.name?.ifBlank { account.activeProfile?.handle } ?: "personal"} \u2014 copies use this channel.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("Copy, then open:", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        val ctx = LocalContext.current
        val token = CookieParser.buildTokenText(
            account.cookie, account.visitorData, account.effectiveDataSyncId, account.authUser,
            account.name, account.email, account.handle,
        )
        FilledTonalButton(
            onClick = { showClients = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = CircleShape,
        ) {
            Icon(Icons.Filled.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Copy & open in your client", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Paste-capable clients only. BitChord, Mochy and InnerTune are WebView-only by design.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        Text("Pieces", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f))
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(24.dp)),
        ) {
            Column {
                CopyTile("Cookie header", account.cookie.take(42) + if (account.cookie.length > 42) "\u2026" else "", flat = true) { onCopy("Cookie header", account.cookie) }
                GroupDivider()
                CopyTile("SAPISID", CookieParser.sapisid(account.cookie)?.take(18)?.plus("\u2026") ?: "not present", flat = true) { CookieParser.sapisid(account.cookie)?.let { onCopy("SAPISID", it) } }
                GroupDivider()
                CopyTile("visitorData", account.visitorData.take(24) + if (account.visitorData.length > 24) "\u2026" else "", flat = true) { onCopy("visitorData", account.visitorData) }
                GroupDivider()
                CopyTile("dataSyncId (active channel)", account.effectiveDataSyncId.ifBlank { "not captured" }, flat = true) { onCopy("dataSyncId", account.effectiveDataSyncId) }
                GroupDivider()
                CopyTile("authUser", account.authUser, flat = true) { onCopy("authUser", account.authUser) }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = { onValidate(account) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp)); Text("Validate now", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(onClick = { onRefresh(account.id) }, modifier = Modifier.weight(1f)) {
                Text("Re-sign-in", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(onClick = { showQr = true }, modifier = Modifier.weight(1f)) {
                Text("Show QR", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (account.lastValidatedAt > 0)
                "Last checked ${relativeTime(account.lastValidatedAt)} (${dateFmt.format(Date(account.lastValidatedAt))})."
            else "Not checked yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Google rotates cookies with no renewal API, so sessions eventually expire. Cookie Vault checks every 6 hours and tells you when to re-sign-in.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = { confirmDelete = true }) {
            Icon(Icons.Filled.Delete, contentDescription = null)
            Spacer(Modifier.width(6.dp)); Text("Remove account", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(24.dp))
    }
    if (showClients) {
        val ctx = LocalContext.current
        val sheetToken = CookieParser.buildTokenText(
            account.cookie, account.visitorData, account.effectiveDataSyncId, account.authUser,
            account.name, account.email, account.handle,
        )
        val clients = listOf(
            Triple("Metrolist", listOf("com.metrolist.music"), "metrolist://token-login"),
            Triple("Prism", listOf("com.prism.music", "com.prism.music.dev"), null),
            Triple("LastWave", listOf("com.lastwave.app"), null),
            Triple("Echo", listOf("echo.music.iad1tya"), null),
            Triple("ArchiveTune", listOf("moe.rukamori.archivetune"), null),
            Triple("vivi", listOf("com.vivi.vivimusic"), null),
            Triple("Convx", listOf("com.convx.music"), null),
            Triple("Muzza", listOf("com.maloy.muzza"), null),
            Triple("Flow", listOf("io.github.aedev.flow"), null),
            Triple("SimpMusic", listOf("com.maxrave.simpmusic"), null),
        )
        ModalBottomSheet(
            onDismissRequest = { showClients = false },
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Open in", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Copies the token, then opens the app at its paste screen where available.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                clients.forEach { (label, pkgs, deepLink) ->
                    val installed = remember(label) {
                        pkgs.any {
                            runCatching { ctx.packageManager.getPackageInfo(it, 0) }.isSuccess ||
                                ctx.packageManager.getLaunchIntentForPackage(it) != null
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable(enabled = installed) {
                                onCopy("Cookie Vault token", sheetToken)
                                val deep = deepLink?.let { link ->
                                    Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(pkgs.first())
                                        .takeIf { it.resolveActivity(ctx.packageManager) != null }
                                }
                                val intent = deep ?: pkgs.firstNotNullOfOrNull { ctx.packageManager.getLaunchIntentForPackage(it) }
                                if (intent != null) ctx.startActivity(intent)
                                showClients = false
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(42.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label.take(1), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (installed) pkgs.first() else "Not installed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (installed) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
    if (showQr) {
        val token = CookieParser.buildTokenText(
            account.cookie, account.visitorData, account.effectiveDataSyncId, account.authUser,
            account.name, account.email, account.handle,
        )
        val bitmap = remember(token) {
            runCatching {
                val matrix = com.google.zxing.qrcode.QRCodeWriter()
                    .encode(token, com.google.zxing.BarcodeFormat.QR_CODE, 640, 640)
                val bmp = android.graphics.Bitmap.createBitmap(640, 640, android.graphics.Bitmap.Config.ARGB_8888)
                for (x in 0 until 640) for (y in 0 until 640) {
                    bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                }
                bmp
            }.getOrNull()
        }
        AlertDialog(
            onDismissRequest = { showQr = false },
            title = { Text("Token QR code", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column {
                    Text("Scan with another phone running Cookie Vault \u2192 Accounts \u2192 Add \u2192 Paste (or any QR scanner), then paste the text.")
                    Spacer(Modifier.height(14.dp))
                    if (bitmap != null) {
                        Image(bitmap.asImageBitmap(), contentDescription = "Token QR code", modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                    } else {
                        Text("Token is too long for one QR code — use Copy instead.")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQr = false }) { Text("Done", maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove this account?", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = { Text("Its saved cookie will be deleted from this device. Other accounts are unaffected.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(account) }) { Text("Remove", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel", maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        )
    }
}

private val pasteCapablePlayers = listOf(
    "Metrolist", "Prism", "LastWave", "Echo", "ArchiveTune", "SimpMusic", "vivi", "Convx", "Muzza", "Flow", "Generic",
)
private val webViewOnlyPlayers = listOf("BitChord", "Mochy", "InnerTune")

/** Where the user can copy a token/cookie FROM, per source player. */
private fun copySourceInstructions(player: String): String = when (player) {
    "Metrolist" -> "In Metrolist open Settings \u2192 Account and copy the token (or use Backup & restore \u2192 Export). Paste that whole token blob here."
    "Prism" -> "In Prism open Settings \u2192 Account \u2192 Copy token / export, then paste the whole blob here."
    "LastWave" -> "In LastWave open Settings \u2192 Account and copy your token, then paste it here."
    "Echo" -> "In Echo open Settings \u2192 Account \u2192 copy token, then paste it here."
    "ArchiveTune" -> "In ArchiveTune open Settings \u2192 Account \u2192 copy token, then paste it here."
    "SimpMusic" -> "In SimpMusic open Settings \u2192 Account \u2192 copy token, then paste it here."
    else -> "Copy from a signed-in music.youtube.com tab in your browser (DevTools \u2192 Network \u2192 copy the Cookie header), a Metrolist-format token, browser JSON, or a cookies.txt export \u2014 then paste it here."
}

@Composable
private fun AddMethodScreen(
    selectedPlayer: String = "Generic",
    onPlayerSelected: (String) -> Unit = {},
    onWeb: () -> Unit, onPaste: () -> Unit, onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Accounts", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text("Add an account", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Sign in once here, then copy the token into any YTM client in one tap.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        Text("Which music player do you use?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Pick your player and we'll tailor the steps for it.\nWe never read other apps' data.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        (pasteCapablePlayers + webViewOnlyPlayers).chunked(3).forEach { rowPlayers ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowPlayers.forEach { player ->
                    FilterChip(
                        selected = selectedPlayer == player,
                        onClick = { onPlayerSelected(player) },
                        label = { Text(player, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - rowPlayers.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (selectedPlayer in webViewOnlyPlayers) {
            Text(
                "$selectedPlayer signs in inside its own WebView by design \u2014 there is no token to copy from it, and Cookie Vault can't inject one. Sign in directly inside $selectedPlayer, or add the account here and copy into a paste-capable player like Metrolist or Prism.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFBBF24),
            )
            Spacer(Modifier.height(8.dp))
        } else {
            Text(
                copySourceInstructions(selectedPlayer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Card(onClick = onWeb, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Sign in with Google", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text("Opens Google sign-in inside Cookie Vault and captures the session automatically. Best for phones.")
            }
        }
        Spacer(Modifier.height(14.dp))
        Card(onClick = onPaste, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Paste token or cookie", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (selectedPlayer in webViewOnlyPlayers) "Still works to keep a backup copy here \u2014 but $selectedPlayer itself can't import it."
                    else "Paste a Metrolist token blob, a Cookie header, a browser JSON export, or a cookies.txt. Best if you already signed in on desktop."
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun PasteAccountScreen(
    targetApp: String = "Generic",
    onBack: () -> Unit, onSave: (GoogleAccount) -> Unit,
) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text = it }
        }
    }
    val parsed = remember(text) { if (text.isBlank()) null else CookieParser.parseToken(text) }
    val hasSid = parsed?.let { CookieParser.hasAuthCookie(it.cookie) } == true

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Back", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text("Paste token or cookie", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        if (targetApp in webViewOnlyPlayers) {
            Text(
                "$targetApp is WebView-only: it can't import a pasted token. You can still save a backup copy here and copy it into a paste-capable player later.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFFBBF24),
            )
        } else {
            Text(
                copySourceInstructions(targetApp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(14.dp))
        Text("What to paste (example)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(14.dp),
        ) {
            Text(
                "***INNERTUBE COOKIE***\nSAPISID=\u2026; __Secure-3PAPISID=\u2026; \u2026\n***VISITOR DATA***\n\u2026\n***DATASYNC ID***\n\u2026\n***AUTH USER***\n0",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "A raw Cookie header, browser JSON, or Netscape cookies.txt also works.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = text, onValueChange = { text = it },
            label = { Text("Cookie / token text", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text("SAPISID=…; __Secure-3PAPISID=…; …", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.fillMaxWidth().height(190.dp),
            shape = RoundedCornerShape(18.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    val clip = context.getSystemService(ClipboardManager::class.java)
                    text = clip?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                },
                modifier = Modifier.weight(1f),
            ) { Text("Use clipboard", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            OutlinedButton(
                onClick = { fileLauncher.launch(arrayOf("text/*", "application/json", "*/*")) },
                modifier = Modifier.weight(1f),
            ) { Text("Import file", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("Label / account name (optional)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text("e.g. Main, Work, Alt", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = email, onValueChange = { email = it },
                label = { Text("Email (optional)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(16.dp),
            )
            OutlinedTextField(
                value = handle, onValueChange = { handle = it },
                label = { Text("@handle (optional)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(16.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        when {
            text.isBlank() -> Text("Paste something above to check it.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            hasSid -> Text("Looks valid — contains SAPISID.", color = Color(0xFF34D399))
            else -> Text("No SAPISID found — this won't sign requests yet.", color = Color(0xFFF87171))
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val p = parsed ?: return@Button
                onSave(
                    GoogleAccount(
                        name = name.ifBlank { p.accountName.orEmpty() },
                        email = email.ifBlank { p.accountEmail.orEmpty() },
                        handle = handle.ifBlank { p.accountChannelHandle.orEmpty() },
                        cookie = p.cookie,
                        visitorData = p.visitorData.orEmpty(),
                        dataSyncId = p.dataSyncId.orEmpty(),
                        authUser = p.authUser ?: "0",
                    ),
                )
            },
            enabled = hasSid,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(18.dp),
        ) { Text(if (targetApp == "Generic") "Save account" else "Save account from $targetApp", maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
private fun KeysScreen(
    keys: ScrobbleKeys,
    onSave: (ScrobbleKeys) -> Unit,
    onCopy: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var username by remember(keys.lastFmUsername) { mutableStateOf(keys.lastFmUsername) }
    var apiKey by remember(keys.lastFmApiKey) { mutableStateOf(keys.lastFmApiKey) }
    var secret by remember(keys.lastFmSecret) { mutableStateOf(keys.lastFmSecret) }
    var session by remember(keys.lastFmSession) { mutableStateOf(keys.lastFmSession) }
    var lbToken by remember(keys.listenBrainzToken) { mutableStateOf(keys.listenBrainzToken) }
    var lbMsg by remember { mutableStateOf("") }
    var lfmMsg by remember { mutableStateOf("") }
    var spotifyClientId by remember(keys.spotifyClientId) { mutableStateOf(keys.spotifyClientId) }
    var spotifyMsg by remember { mutableStateOf("") }
    var discordToken by remember(keys.discordToken) { mutableStateOf(keys.discordToken) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("API keys", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Everything Cookie Vault stores here stays on this device, encrypted.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        Text("Last.fm", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("Create an API account at last.fm/api/account/create, paste key + secret, then authorize in the browser. Cookie Vault keeps the long-lived session key.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(username, { username = it }, label = { Text("Username", maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API key", maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(secret, { secret = it }, label = { Text("API secret", maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(session, { session = it }, label = { Text("Session key (sk)", maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
        if (lfmMsg.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(lfmMsg, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(
                onClick = {
                    onSave(keys.copy(lastFmUsername = username.trim(), lastFmApiKey = apiKey.trim(), lastFmSecret = secret.trim(), lastFmSession = session.trim()))
                    lfmMsg = "Saved."
                },
                modifier = Modifier.weight(1f),
            ) { Text("Save", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            OutlinedButton(
                onClick = {
                    if (apiKey.isBlank()) { lfmMsg = "Paste your API key first." }
                    else {
                        onSave(keys.copy(lastFmUsername = username.trim(), lastFmApiKey = apiKey.trim(), lastFmSecret = secret.trim(), lastFmSession = session.trim()))
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Scrobblers.lastFmAuthUrl(apiKey.trim()))))
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("Authorize", maxLines = 1) }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        val user = Scrobblers.lastFmValidate(apiKey, secret, session)
                        withContext(Dispatchers.Main) {
                            lfmMsg = if (user != null) "Connected as $user" else "Session invalid — authorize again."
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("Validate", maxLines = 1) }
            OutlinedButton(
                onClick = { if (session.isNotBlank()) onCopy("Last.fm session key", session) },
                modifier = Modifier.weight(1f),
            ) { Text("Copy session key", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }

        Spacer(Modifier.height(32.dp))
        Text("ListenBrainz", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("Copy your user token from listenbrainz.org settings. Cookie Vault validates it live.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(lbToken, { lbToken = it }, label = { Text("User token", maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
        if (lbMsg.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(lbMsg, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(
                onClick = {
                    onSave(keys.copy(listenBrainzToken = lbToken.trim()))
                    lbMsg = "Saved."
                },
                modifier = Modifier.weight(1f),
            ) { Text("Save", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            OutlinedButton(
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        val result = Scrobblers.listenBrainzValidate(lbToken)
                        withContext(Dispatchers.Main) {
                            lbMsg = if (result.valid) "Valid token for ${result.username}" else "Token rejected."
                            if (result.valid) onSave(keys.copy(listenBrainzToken = lbToken.trim(), listenBrainzUsername = result.username))
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("Validate", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            OutlinedButton(
                onClick = { if (lbToken.isNotBlank()) onCopy("ListenBrainz token", lbToken) },
                modifier = Modifier.weight(1f),
            ) { Text("Copy", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }

        Spacer(Modifier.height(32.dp))
        Text("Spotify", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Bring your own Spotify developer app (dashboard.spotify.com). Cookie Vault uses PKCE — no client secret on the phone. Redirect URI to register: cookievault://spotify",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(spotifyClientId, { spotifyClientId = it }, label = { Text("Spotify client ID", maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
        if (spotifyMsg.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(spotifyMsg, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    if (spotifyClientId.isBlank()) { spotifyMsg = "Paste your client ID first." }
                    else {
                        val verifier = SpotifyAuth.newVerifier()
                        context.getSharedPreferences("spotify_pkce", Context.MODE_PRIVATE).edit()
                            .putString("verifier", verifier).putString("client_id", spotifyClientId).apply()
                        onSave(keys.copy(spotifyClientId = spotifyClientId.trim()))
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SpotifyAuth.authorizeUrl(spotifyClientId, verifier))))
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("Authorize", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            OutlinedButton(
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        val current = keys
                        val tokens = when {
                            current.spotifyExpiresAt > System.currentTimeMillis() + 60_000 && current.spotifyAccessToken.isNotBlank() ->
                                null
                            current.spotifyRefreshToken.isNotBlank() ->
                                SpotifyAuth.refresh(current.spotifyClientId.ifBlank { spotifyClientId }, current.spotifyRefreshToken)
                            else -> null
                        }
                        if (tokens != null) {
                            val me = runCatching { SpotifyAuth.me(tokens.accessToken) }.getOrNull().orEmpty()
                            withContext(Dispatchers.Main) {
                                onSave(current.copy(spotifyAccessToken = tokens.accessToken, spotifyRefreshToken = tokens.refreshToken.ifBlank { current.spotifyRefreshToken }, spotifyExpiresAt = tokens.expiresAt, spotifyUser = me))
                                spotifyMsg = "Refreshed${me.let { if (it.isNotBlank()) " for $it" else "" }}"
                            }
                        } else {
                            val me = if (current.spotifyAccessToken.isNotBlank()) runCatching { SpotifyAuth.me(current.spotifyAccessToken) }.getOrNull() else null
                            withContext(Dispatchers.Main) {
                                spotifyMsg = if (me != null) "Connected as $me" else "No valid token — authorize first."
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("Validate", maxLines = 1) }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { if (keys.spotifyAccessToken.isNotBlank()) onCopy("Spotify access token", keys.spotifyAccessToken) }, modifier = Modifier.weight(1f)) { Text("Copy access", maxLines = 1) }
            OutlinedButton(onClick = { if (keys.spotifyRefreshToken.isNotBlank()) onCopy("Spotify refresh token", keys.spotifyRefreshToken) }, modifier = Modifier.weight(1f)) { Text("Copy refresh", maxLines = 1) }
        }

        Spacer(Modifier.height(32.dp))
        Text("Discord (optional)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Some clients (SimpMusic FOSS) use a pasted Discord user token for Rich Presence. Treat it like a password — anyone holding it is you.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(discordToken, { discordToken = it }, label = { Text("Discord user token", maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = { onSave(keys.copy(discordToken = discordToken.trim())) }, modifier = Modifier.weight(1f)) { Text("Save", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            OutlinedButton(onClick = { if (discordToken.isNotBlank()) onCopy("Discord token", discordToken) }, modifier = Modifier.weight(1f)) { Text("Copy", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Spacer(Modifier.height(110.dp))
    }
}


@Composable
private fun Modifier.thenGlassCard(): Modifier =
    with(Glass) { glassCard(RoundedCornerShape(LocalAppTokens.current.cornerCard.dp)) }

@Composable
private fun SettingsGroupCard(title: String, content: @Composable () -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Box(
        Modifier.fillMaxWidth().thenGlassCard(),
    ) {
        Column { content() }
    }
    Spacer(Modifier.height(18.dp))
}

@Composable
private fun GroupDivider() {
    androidx.compose.material3.HorizontalDivider(
        modifier = Modifier.padding(start = 18.dp),
        color = Glass.hairline(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceSettingRow(
    title: String,
    value: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed) 0.97f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
        ),
        label = "pressScale",
    )
    Row(
        Modifier.fillMaxWidth()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clickable(interactionSource = interaction, indication = null) { open = true }
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
    if (open) {
        ModalBottomSheet(
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                options.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (option == selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .clickable { onSelect(option); open = false }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(option, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (option == selected) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    value: String,
    tile: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed) 0.97f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
        ),
        label = "pressScale",
    )
    Row(
        Modifier.fillMaxWidth()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tile),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsScreen(
    previewAccount: GoogleAccount? = null,
    keysSummary: String = "",
    appearance: AppearanceState,
    onAppearanceChange: (AppearanceState) -> Unit,
    onOpen: (Sheet) -> Unit = {},
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val behaviourValue = listOf(
        if (appearance.reduceMotion) "Reduced motion" else null,
        if (appearance.islandOverlay) "Island overlay" else null,
        if (context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE)
                .getBoolean("minimize_on_copy", false)
        ) "Minimise on copy" else null,
    ).filterNotNull().joinToString(" \u00b7 ").ifBlank { "Defaults" }
    val savedCount = context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE)
        .getStringSet("saved_looks", emptySet()).orEmpty().size
    data class Entry(val title: String, val value: String, val tile: Color, val icon: androidx.compose.ui.graphics.vector.ImageVector, val keywords: String, val sheet: Sheet)
    val entries = listOf(
        Entry(
            "Appearance",
            "${appearance.look} \u00b7 ${appearance.themeMode}" + if (appearance.dayNight) " \u00b7 Day & night" else "",
            MaterialTheme.colorScheme.primary, Icons.Filled.Settings,
            "look theme color colour accent dynamic hex font corners density cards icon day night violet sunset mono pure black",
            Sheet.SettingsAppearance,
        ),
        Entry(
            "Behaviour & reliability", behaviourValue,
            MaterialTheme.colorScheme.tertiary, Icons.Filled.Refresh,
            "minimise minimize copy haptics clipboard clear island motion navigation bar slim shizuku battery keepalive",
            Sheet.SettingsBehaviour,
        ),
        Entry(
            "Keys & scrobbling", keysSummary.ifBlank { "Last.fm \u00b7 ListenBrainz \u00b7 Spotify \u00b7 Discord" },
            MaterialTheme.colorScheme.secondary, Icons.Filled.Lock,
            "keys last.fm lastfm listenbrainz spotify discord token scrobble",
            Sheet.Keys,
        ),
        Entry(
            "Sync devices", "QR \u00b7 Wi-Fi / free tunnel",
            Color(0xFF0F766E), Icons.Filled.Share,
            "sync transfer qr tunnel wifi send receive other phone localhost serveo",
            Sheet.Sync,
        ),
        Entry(
            "Sharing & looks", if (savedCount == 0) "Share codes, saved looks, reset" else "$savedCount saved look${if (savedCount == 1) "" else "s"}",
            MaterialTheme.colorScheme.secondaryContainer, Icons.Filled.Share,
            "share look code import saved reset copy paste community",
            Sheet.SettingsSharing,
        ),
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text("Search settings", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text("accent, minimise, look code\u2026", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
        )
        Spacer(Modifier.height(16.dp))
        // Live preview: this mini card uses the theme being edited.
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f)),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                Modifier.fillMaxWidth().height(44.dp)
                    .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary))),
            )
            Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(previewAccount?.initials ?: "?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        previewAccount?.displayName ?: "Your account",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        previewAccount?.email?.ifBlank { previewAccount.handle }?.ifBlank { "Signed in" } ?: "Add an account to preview it here",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                StatusChip(previewAccount?.status ?: AccountStatus.UNKNOWN)
            }
            Row(Modifier.padding(horizontal = 18.dp).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {}, modifier = Modifier.weight(1f)) {
                    Text("Copy token", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(onClick = {}) { Icon(Icons.Filled.Refresh, contentDescription = null) }
            }
        }
        Spacer(Modifier.height(18.dp))
        Spacer(Modifier.height(20.dp))
        val q = query.trim().lowercase()
        val visible = if (q.isBlank()) entries else entries.filter { (it.title + " " + it.keywords).lowercase().contains(q) }
        if (visible.isEmpty()) {
            Text("Nothing matches \u201c$query\u201d.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Box(
                Modifier.fillMaxWidth().thenGlassCard(),
            ) {
                Column {
                    visible.forEachIndexed { idx, e ->
                        SettingsNavRow(e.title, e.value, e.tile, e.icon) { onOpen(e.sheet) }
                        if (idx < visible.lastIndex) {
                            androidx.compose.material3.HorizontalDivider(
                                modifier = Modifier.padding(start = 72.dp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(110.dp))
    }
}

@Composable
private fun AppearanceSettingsPage(
    appearance: AppearanceState,
    onAppearanceChange: (AppearanceState) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var hexInput by remember { mutableStateOf(appearance.accentHex) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("\u2190 Settings", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text("Appearance", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Text("Community looks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("Named full looks inspired by Prism, Echo, BitChord and Metrolist. One tap applies theme, corners, cards and nav together.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        val communityLooks = listOf(
            "Prism Original" to appearance.copy(look = "Aurora", themeMode = "dark", fontFamily = "Manrope", corners = "Rounded", cardStyle = "Gradient", navStyle = "Floating", accentHex = ""),
            "Echo Minimal" to appearance.copy(look = "Mono", themeMode = "system", fontFamily = "System", corners = "Compact", density = "Compact", cardStyle = "Flat", navStyle = "Docked", navSlim = true, accentHex = ""),
            "BitChord AMOLED" to appearance.copy(look = "Ocean", themeMode = "dark", pureBlack = true, fontFamily = "System", corners = "Compact", cardStyle = "Flat", navStyle = "Docked", accentHex = ""),
            "Metrolist Violet" to appearance.copy(look = "Dynamic", themeMode = "system", accentHex = "6750A4", corners = "Extra round", cardStyle = "Gradient", navStyle = "Floating"),
            "Sakura Soft" to appearance.copy(look = "Sakura", themeMode = "light", fontFamily = "Outfit", density = "Roomy", corners = "Extra round", cardStyle = "Glass", accentHex = ""),
            "Midnight Pro" to appearance.copy(look = "Midnight", themeMode = "dark", pureBlack = true, fontFamily = "System", corners = "Compact", cardStyle = "Flat", navStyle = "Docked", navSlim = true, accentHex = ""),
        )
        communityLooks.chunked(2).forEach { rowLooks ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowLooks.forEach { (name, preset) ->
                    val isSelected = appearance.look == preset.look && appearance.themeMode == preset.themeMode &&
                        appearance.cardStyle == preset.cardStyle && appearance.accentHex == preset.accentHex
                    val thumb = remember(preset.look, preset.accentHex) {
                        val sch = Looks.scheme(context, preset.look, true, preset.accentHex, preset.pureBlack, preset.dynamicColor)
                        sch.primary to sch.tertiary
                    }
                    Box(
                        Modifier.weight(1f).height(86.dp).clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f))
                            .border(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                RoundedCornerShape(20.dp),
                            )
                            .clickable { onAppearanceChange(preset) },
                    ) {
                        Column {
                            Box(
                                Modifier.fillMaxWidth().height(36.dp)
                                    .background(Brush.horizontalGradient(listOf(thumb.first, thumb.second))),
                            )
                            Text(
                                name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                repeat(2 - rowLooks.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(10.dp))
        Spacer(Modifier.height(18.dp))
        SettingsGroupCard("Theme & colours") {
        ChoiceSettingRow(
            title = "Theme",
            value = mapOf("system" to "System", "light" to "Light", "dark" to "Dark")[appearance.themeMode] ?: "System",
            options = listOf("System", "Light", "Dark"),
            selected = mapOf("system" to "System", "light" to "Light", "dark" to "Dark")[appearance.themeMode] ?: "System",
            onSelect = { label -> onAppearanceChange(appearance.copy(themeMode = mapOf("System" to "system", "Light" to "light", "Dark" to "dark")[label] ?: "system")) },
        )
        Spacer(Modifier.height(16.dp))
        GroupDivider()
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Day & night auto", style = MaterialTheme.typography.titleSmall)
                Text("Light by day (07:00-19:00), dark by night \u2014 overrides Theme above", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            androidx.compose.material3.Switch(checked = appearance.dayNight, onCheckedChange = { onAppearanceChange(appearance.copy(dayNight = it)) })
        }
        Spacer(Modifier.height(10.dp))
        GroupDivider()
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Dynamic colour", style = MaterialTheme.typography.titleSmall)
                Text("Follow your wallpaper, or use Cookie Vault's fixed scheme with the accent below", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            androidx.compose.material3.Switch(checked = appearance.dynamicColor, onCheckedChange = { onAppearanceChange(appearance.copy(dynamicColor = it)) })
        }
        GroupDivider()
        Text("Accent color", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 18.dp, top = 12.dp))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            val swatches = listOf(
                "" to "Auto", "6750A4" to "Violet", "0369A1" to "Ocean", "BE185D" to "Rose",
                "15803D" to "Forest", "B45309" to "Amber", "0F766E" to "Teal", "1C1B1F" to "Ink",
            )
            swatches.forEach { (hex, label) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape)
                            .background(if (hex.isEmpty()) MaterialTheme.colorScheme.surfaceContainerHighest else Color(0xFF000000L or hex.toInt(16).toLong()))
                            .clickable { onAppearanceChange(appearance.copy(accentHex = hex)) }
                            .padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (appearance.accentHex == hex) Icon(Icons.Filled.Check, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 14.dp)) {
            OutlinedTextField(
                value = hexInput, onValueChange = { hexInput = it },
                label = { Text("Custom accent hex", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                placeholder = { Text("6750A4", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(16.dp),
            )
            FilledTonalButton(
                onClick = {
                    val cleaned = hexInput.trim().removePrefix("#")
                    if (cleaned.length == 6 && cleaned.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) {
                        onAppearanceChange(appearance.copy(accentHex = cleaned.uppercase()))
                    }
                },
            ) { Text("Apply", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Spacer(Modifier.height(14.dp))
        GroupDivider()
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Pure black (AMOLED)", style = MaterialTheme.typography.titleSmall)
                Text("True-black surfaces in dark theme", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.Switch(checked = appearance.pureBlack, onCheckedChange = { onAppearanceChange(appearance.copy(pureBlack = it)) })
        }
        Spacer(Modifier.height(16.dp))
        }
        SettingsGroupCard("Text & shape") {
        ChoiceSettingRow(
            title = "Font size",
            value = mapOf("S" to "Small", "M" to "Medium", "L" to "Large")[appearance.fontSize] ?: "Medium",
            options = listOf("Small", "Medium", "Large"),
            selected = mapOf("S" to "Small", "M" to "Medium", "L" to "Large")[appearance.fontSize] ?: "Medium",
            onSelect = { label -> onAppearanceChange(appearance.copy(fontSize = mapOf("Small" to "S", "Medium" to "M", "Large" to "L")[label] ?: "M")) },
        )
        Spacer(Modifier.height(12.dp))
        GroupDivider()
        ChoiceSettingRow(
            title = "Font family",
            value = appearance.fontFamily,
            options = listOf("System", "Manrope", "Outfit"),
            selected = appearance.fontFamily,
            onSelect = { onAppearanceChange(appearance.copy(fontFamily = it)) },
        )
        Spacer(Modifier.height(12.dp))
        GroupDivider()
        ChoiceSettingRow(
            title = "Corners",
            value = appearance.corners,
            options = listOf("Compact", "Rounded", "Extra round"),
            selected = appearance.corners,
            onSelect = { onAppearanceChange(appearance.copy(corners = it)) },
        )
        Spacer(Modifier.height(12.dp))
        GroupDivider()
        ChoiceSettingRow(
            title = "Density",
            value = appearance.density,
            options = listOf("Compact", "Standard", "Roomy"),
            selected = appearance.density,
            onSelect = { onAppearanceChange(appearance.copy(density = it)) },
        )
        Spacer(Modifier.height(12.dp))
        }
        SettingsGroupCard("Cards, icons & looks") {
        ChoiceSettingRow(
            title = "Account cards",
            value = appearance.cardStyle,
            options = listOf("Flat", "Gradient", "Glass"),
            selected = appearance.cardStyle,
            onSelect = { onAppearanceChange(appearance.copy(cardStyle = it)) },
        )
        Spacer(Modifier.height(12.dp))
        GroupDivider()
        ChoiceSettingRow(
            title = "App icon",
            value = appearance.iconVariant,
            options = listOf("Sunset", "Violet", "Mono"),
            selected = appearance.iconVariant,
            onSelect = { onAppearanceChange(appearance.copy(iconVariant = it)) },
        )
        Spacer(Modifier.height(12.dp))
        GroupDivider()
        ChoiceSettingRow(
            title = "Look",
            value = appearance.look,
            options = Looks.names,
            selected = appearance.look,
            onSelect = { onAppearanceChange(appearance.copy(look = it)) },
        )
        }
        Spacer(Modifier.height(110.dp))
    }
}



/** CameraX preview + ML Kit QR decoding, tailored to the sync sheet (own UI, no library screens). */
@OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
private fun QrScannerView(modifier: Modifier = Modifier, onQr: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val previewView = remember { androidx.camera.view.PreviewView(context) }
    var handled by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val providerFuture = androidx.camera.lifecycle.ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = androidx.camera.core.Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val analysis = androidx.camera.core.ImageAnalysis.Builder()
                .setBackpressureStrategy(androidx.camera.core.ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            val scanner = com.google.mlkit.vision.barcode.BarcodeScanning.getClient(
                com.google.mlkit.vision.barcode.BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE)
                    .build(),
            )
            analysis.setAnalyzer(
                java.util.concurrent.Executors.newSingleThreadExecutor(),
            ) { proxy ->
                val media = proxy.image
                if (media != null && !handled) {
                    val image = com.google.mlkit.vision.common.InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
                    scanner.process(image)
                        .addOnSuccessListener { barcodes ->
                            val raw = barcodes.firstOrNull()?.rawValue
                            if (raw != null && !handled) {
                                handled = true
                                onQr(raw)
                            }
                        }
                        .addOnCompleteListener { proxy.close() }
                } else {
                    proxy.close()
                }
            }
            runCatching {
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis,
                )
            }
        }, androidx.core.content.ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { providerFuture.get().unbindAll() }
        }
    }
    AndroidView(factory = { previewView }, modifier = modifier)
}

@Composable
private fun SyncSettingsPage(
    accountsJson: () -> String,
    onReceived: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var server by remember { mutableStateOf<SyncServer?>(null) }
    var offer by remember { mutableStateOf<SyncOffer?>(null) }
    var status by remember { mutableStateOf("The other phone scans your QR. Nothing leaves this phone until you tap Start sending.") }
    var sending by remember { mutableStateOf(false) }
    var receiveStatus by remember { mutableStateOf("") }
    var manualCode by remember { mutableStateOf("") }

    fun stopAll() {
        runCatching { server?.stop() }
        server = null
        offer = null
        sending = false
    }
    DisposableEffect(Unit) { onDispose { stopAll() } }

    fun receive(off: SyncOffer) {
        receiveStatus = "Fetching from the other phone…"
        scope.launch(Dispatchers.IO) {
            val ciphertext = (if (off.mode == "internet" && off.relay != null) {
                    com.cookievault.app.net.RelayClient.fetch(off.relay)
                } else null) ?: listOfNotNull(off.url, off.lan).firstNotNullOfOrNull { u ->
                runCatching {
                    val conn = (URL(u).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 10_000
                    }
                    if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else null
                }.getOrNull()
            }
            if (ciphertext == null) {
                withContext(Dispatchers.Main) {
                    receiveStatus = "Couldn't reach the other phone — the tunnel may have expired, or the phones are on different networks. Ask them to tap Start sending again."
                }
                return@launch
            }
            val plain = runCatching { SyncCrypto.decrypt(ciphertext, SyncCrypto.decodeKey(off.key)) }.getOrNull()
            withContext(Dispatchers.Main) {
                if (plain == null) {
                    receiveStatus = "That QR doesn't match this phone's key. Scan again from the sending phone."
                } else {
                    onReceived(plain)
                    receiveStatus = "Received. Accounts were added and are validating."
                }
            }
        }
    }

    var showScanner by remember { mutableStateOf(false) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) showScanner = true
        else receiveStatus = "Camera permission denied — you can paste the sync code instead."
    }
    if (showScanner) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showScanner = false }) {
            Box(
                Modifier.fillMaxWidth().height(420.dp).clip(RoundedCornerShape(24.dp))
                    .background(Color.Black),
            ) {
                QrScannerView(
                    modifier = Modifier.fillMaxSize(),
                    onQr = { text ->
                        showScanner = false
                        val off = SyncOffer.fromQrText(text)
                        if (off != null) receive(off)
                        else receiveStatus = "That QR isn't a Cookie Vault sync code."
                    },
                )
                Text(
                    "Scan the sending phone's QR",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.align(Alignment.TopCenter).padding(16.dp),
                )
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Settings", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text("Sync devices", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.fillMaxWidth()
                .thenGlassCard()
                .padding(18.dp),
        ) {
            Column {
                Text("Send to another phone", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Your accounts are encrypted with a one-time key inside the QR — the free relay and the tunnel only ever see ciphertext.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                val currentOffer = offer
                if (currentOffer == null) {
                    fun startSending(viaInternet: Boolean) {
                        sending = true
                        status = "Encrypting vault and starting server\u2026"
                        scope.launch(Dispatchers.IO) {
                            val key = SyncCrypto.newKey()
                            val payload = SyncCrypto.encrypt(accountsJson(), key)
                            val id = java.util.UUID.randomUUID().toString().take(8)
                            val srv = SyncServer(id, payload)
                            srv.start()
                            withContext(Dispatchers.Main) { server = srv }
                            val port = srv.listeningPort
                            val lanUrl = srv.lanAddress()?.let { "http://$it:$port/s/$id" }
                            var tunnelUrl: String? = null
                            var relayRoom: String? = null
                            var provider: String? = null
                            if (viaInternet) {
                                withContext(Dispatchers.Main) { status = "Server up. Publishing to free relay\u2026" }
                                val room = java.util.UUID.randomUUID().toString()
                                val ok = runCatching { com.cookievault.app.net.RelayClient.publish(room, payload) }.getOrDefault(false)
                                if (ok) {
                                    relayRoom = room
                                    provider = "Cloudflare relay"
                                }
                            }
                            val off = SyncOffer(
                                url = tunnelUrl,
                                lan = lanUrl,
                                key = SyncCrypto.encodeKey(key),
                                mode = if (viaInternet) "internet" else "wifi",
                                relay = relayRoom,
                            )
                            withContext(Dispatchers.Main) {
                                offer = off
                                status = when {
                                    relayRoom != null -> "Internet sync ready via $provider \u2014 works on any network."
                                    viaInternet -> "Relay unavailable right now \u2014 this QR works on the same Wi-Fi only."
                                    else -> "Wi-Fi mode \u2014 scan with a phone on this network."
                                }
                            }
                            delay(10 * 60_000)
                            withContext(Dispatchers.Main) {
                                if (offer == off) {
                                    stopAll()
                                    status = "Expired after 10 minutes. Tap a button above to share again."
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { startSending(true) },
                        enabled = !sending,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = RoundedCornerShape(18.dp),
                    ) { Text(if (sending) "Starting\u2026" else "Over the internet (free tunnel)", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { startSending(false) },
                        enabled = !sending,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(18.dp),
                    ) { Text("Same Wi-Fi only", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Internet works anywhere via a free Cloudflare relay. Wi-Fi is instant and private \u2014 both phones on the same network.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val qrText = currentOffer.toQrText()
                    val bitmap = remember(qrText) {
                        runCatching {
                            val matrix = com.google.zxing.qrcode.QRCodeWriter()
                                .encode(qrText, com.google.zxing.BarcodeFormat.QR_CODE, 640, 640)
                            val bmp = android.graphics.Bitmap.createBitmap(640, 640, android.graphics.Bitmap.Config.ARGB_8888)
                            for (x in 0 until 640) for (y in 0 until 640) {
                                bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                            }
                            bmp
                        }.getOrNull()
                    }
                    Box(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(20.dp)).background(Color.White).padding(12.dp)) {
                        if (bitmap != null) {
                            Image(bitmap.asImageBitmap(), contentDescription = "Sync QR code", modifier = Modifier.size(220.dp))
                        } else {
                            Text("QR too large to draw — use the code below.", color = Color.Black)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    currentOffer.url?.let {
                        Text("Internet: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    currentOffer.lan?.let {
                        Text("This Wi-Fi: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { stopAll(); status = "Stopped. The link no longer works." },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(18.dp),
                    ) { Text("Stop sending", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.fillMaxWidth()
                .thenGlassCard()
                .padding(18.dp),
        ) {
            Column {
                Text("Receive on this phone", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Scan the QR on the sending phone. Accounts arrive encrypted and are validated as usual — nothing is overwritten silently.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (context.checkSelfPermission(android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            showScanner = true
                        } else {
                            cameraPermission.launch(android.Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(18.dp),
                ) { Text("Scan QR code", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Spacer(Modifier.height(14.dp))
                Text("— or paste a sync code —", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = manualCode, onValueChange = { manualCode = it },
                    label = { Text("Sync code", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                    shape = RoundedCornerShape(16.dp),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val off = SyncOffer.fromQrText(manualCode)
                        if (off != null) receive(off)
                        else receiveStatus = "That doesn't look like a Cookie Vault sync code."
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp),
                ) { Text("Receive from code", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                if (receiveStatus.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(receiveStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Internet mode stores ciphertext on a free Cloudflare relay (1 hour TTL) using the key in the QR; Wi-Fi mode serves it from this phone. The relay cannot read your accounts. Links expire after 10 minutes or when you tap Stop.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(110.dp))
    }
}

@Composable
private fun BehaviourSettingsPage(
    appearance: AppearanceState,
    onAppearanceChange: (AppearanceState) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var shizukuMsg by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("\u2190 Settings", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text("Behaviour & reliability", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        SettingsGroupCard("Copy & feedback") {
        var clearSecs by remember { mutableStateOf(clipboardClearSeconds(context)) }
        ChoiceSettingRow(
            title = "Clipboard auto-clear",
            value = mapOf(30 to "30s", 60 to "60s", 120 to "2m", 0 to "Never")[clearSecs] ?: "60s",
            options = listOf("30s", "60s", "2m", "Never"),
            selected = mapOf(30 to "30s", 60 to "60s", 120 to "2m", 0 to "Never")[clearSecs] ?: "60s",
            onSelect = { label ->
                val secs = mapOf("30s" to 30, "60s" to 60, "2m" to 120, "Never" to 0)[label] ?: 60
                clearSecs = secs
                context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE)
                    .edit().putInt("clip_clear_seconds", secs).apply()
            },
        )
        Spacer(Modifier.height(14.dp))
        GroupDivider()
        var hapticsOn by remember {
            mutableStateOf(context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE).getBoolean("haptics", true))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Haptic feedback", style = MaterialTheme.typography.titleSmall)
                Text("Vibrate on copy actions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.Switch(
                checked = hapticsOn,
                onCheckedChange = {
                    hapticsOn = it
                    context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE)
                        .edit().putBoolean("haptics", it).apply()
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupDivider()
        var minimizeOnCopy by remember {
            mutableStateOf(context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE).getBoolean("minimize_on_copy", false))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Minimise on copy", style = MaterialTheme.typography.titleSmall)
                Text("After copying a token or code, jump to the home screen so you can paste into your player", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            androidx.compose.material3.Switch(
                checked = minimizeOnCopy,
                onCheckedChange = {
                    minimizeOnCopy = it
                    context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE)
                        .edit().putBoolean("minimize_on_copy", it).apply()
                },
            )
        }
        Spacer(Modifier.height(16.dp))
        }
        SettingsGroupCard("Floating island") {

        GroupDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            Column {
        Text(
            "On iQOO/Vivo/Oppo/Xiaomi, also allow Autostart, background pop-ups and unrestricted battery in system settings \u2014 otherwise Android kills the floating pill.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        TextButton(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(Uri.parse("package:${context.packageName}")),
                    )
                }
            },
        ) { Text("Open app settings", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Island over other apps", style = MaterialTheme.typography.titleSmall)
                Text("Floating pill on copy/validate, Origin-Island style. Needs overlay permission.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            androidx.compose.material3.Switch(
                checked = appearance.islandOverlay,
                onCheckedChange = { enabled ->
                    onAppearanceChange(appearance.copy(islandOverlay = enabled))
                    if (enabled && !com.cookievault.app.ui.IslandOverlay.canDraw(context)) {
                        runCatching {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
                            )
                        }
                    }
                },
            )
        }
        Spacer(Modifier.height(14.dp))
            }
        }
        }
        SettingsGroupCard("Navigation & motion") {
        ChoiceSettingRow(
            title = "Navigation bar",
            value = mapOf("Floating" to "Echo pill", "Docked" to "Docked bar")[appearance.navStyle] ?: "Echo pill",
            options = listOf("Echo pill", "Docked bar"),
            selected = mapOf("Floating" to "Echo pill", "Docked" to "Docked bar")[appearance.navStyle] ?: "Echo pill",
            onSelect = { label -> onAppearanceChange(appearance.copy(navStyle = mapOf("Echo pill" to "Floating", "Docked bar" to "Docked")[label] ?: "Floating")) },
        )
        Spacer(Modifier.height(10.dp))
        GroupDivider()
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Slim bar (icons only)", style = MaterialTheme.typography.titleSmall)
                Text("Docked bar only", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.Switch(
                checked = appearance.navSlim,
                onCheckedChange = { onAppearanceChange(appearance.copy(navSlim = it)) },
            )
        }
        Spacer(Modifier.height(12.dp))
        GroupDivider()
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Reduce motion", style = MaterialTheme.typography.titleSmall)
                Text("Fade-only transitions, no sliding", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.Switch(checked = appearance.reduceMotion, onCheckedChange = { onAppearanceChange(appearance.copy(reduceMotion = it)) })
        }
        Spacer(Modifier.height(18.dp))
        }
        SettingsGroupCard("Shizuku & battery") {
        Text("Shizuku (optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Cookie Vault works without Shizuku. With it, Cookie Vault can whitelist itself from battery optimization so 6-hour keep-alive checks run on time even on aggressive OEMs. Shizuku cannot read other apps' cookies, and Cookie Vault never tries.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(
                onClick = {
                    when {
                        !ShizukuHelper.isInstalled(context) -> shizukuMsg = "Shizuku is not installed."
                        !ShizukuHelper.isRunning() -> shizukuMsg = "Shizuku is installed but not running — open it and start the service."
                        ShizukuHelper.hasPermission() -> shizukuMsg = "Permission already granted."
                        else -> { ShizukuHelper.requestPermission(); shizukuMsg = "Permission requested — approve the Shizuku dialog." }
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("Request permission", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            OutlinedButton(
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        val result = if (ShizukuHelper.hasPermission()) {
                            ShizukuHelper.boostReliability(context)
                            "Boosted. Whitelisted: ${ShizukuHelper.batteryWhitelisted(context)}"
                        } else "Needs Shizuku permission first."
                        withContext(Dispatchers.Main) { shizukuMsg = result }
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("Boost reliability", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        if (shizukuMsg.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(shizukuMsg, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(20.dp))
        GroupDivider()
        Text("Battery & keep-alive checks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Samsung, Xiaomi and Motorola aggressively kill background work. If checks seem late, allow Cookie Vault to run unrestricted (or use the Shizuku boost above):",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                            .setData(Uri.parse("package:${context.packageName}")),
                    )
                }
            },
        ) { Text("Allow background runs", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        HelpSection("One sign-in, many accounts", "Sign in once per Google account inside Cookie Vault's browser. Each login is stored independently and encrypted on this device. Your home-screen widget is bound to one account and copies that account's token on tap.")
        HelpSection("Pasting from desktop", "In Chrome/Firefox on music.youtube.com, open DevTools → Network, reload, click a request to youtubei/v1, and copy its Cookie header — or use a cookie-editor export (JSON) or cookies.txt. Cookie Vault accepts all three, plus Metrolist's ***INNERTUBE COOKIE*** token format.")
        HelpSection("Will my login last forever?", "Honestly: no credential lasts forever. Google rotates session cookies and there is no refresh API. Cookie Vault re-checks every account every 6 hours, warns you before (not after) it matters, and re-sign-in takes under a minute. __Secure-3PAPISID cookies tend to survive longest.")
        HelpSection("Where do the copies go?", "Metrolist, Prism, BitChord and LastWave all accept the same token text under their account / token-login screens. Cookie Vault only copies on your tap, and clears the clipboard after 60 seconds.")
        HelpSection("Privacy", "No server, no analytics, no tracking. The vault is AES-256-GCM sealed with a device Keystore key and excluded from backups. Removing an account deletes its credentials here — sign out on Google too if you want the session fully revoked.")
        Spacer(Modifier.height(110.dp))
    }
}

@Composable
private fun SharingSettingsPage(
    appearance: AppearanceState,
    onAppearanceChange: (AppearanceState) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("\u2190 Settings", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text("Sharing & looks", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Text("Share this look", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "A look code carries look + theme + font size + corners. Send it to a friend; paste theirs below to wear it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        var lookImport by remember { mutableStateOf("") }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { copySecret(context, "Cookie Vault look", appearance.encode()) },
                modifier = Modifier.weight(1f),
            ) { Text("Copy my look code", maxLines = 1) }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = lookImport, onValueChange = { lookImport = it },
                label = { Text("Paste a look code", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(16.dp),
            )
            FilledTonalButton(
                onClick = { AppearanceState.decode(lookImport)?.let(onAppearanceChange) },
            ) { Text("Apply", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Spacer(Modifier.height(20.dp))
        Text("Saved looks", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        var lookName by remember { mutableStateOf("") }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = lookName, onValueChange = { lookName = it },
                label = { Text("Name this look") },
                modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(16.dp),
            )
            FilledTonalButton(
                onClick = {
                    if (lookName.isNotBlank()) {
                        val prefs = context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE)
                        val saved = prefs.getStringSet("saved_looks", emptySet()).orEmpty().toMutableSet()
                        saved.add("${lookName.trim()}|${appearance.encode()}")
                        prefs.edit().putStringSet("saved_looks", saved).apply()
                        lookName = ""
                    }
                },
            ) { Text("Save") }
        }
        val savedLooks = remember(appearance) {
            context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE)
                .getStringSet("saved_looks", emptySet()).orEmpty().toList().sorted()
        }
        savedLooks.forEach { entry ->
            val parts = entry.split("|", limit = 2)
            if (parts.size == 2) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(parts[0], style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = { AppearanceState.decode(parts[1])?.let(onAppearanceChange) }) { Text("Apply") }
                    TextButton(onClick = {
                        val prefs = context.getSharedPreferences("ui_prefs", android.content.Context.MODE_PRIVATE)
                        val saved = prefs.getStringSet("saved_looks", emptySet()).orEmpty().toMutableSet()
                        saved.remove(entry)
                        prefs.edit().putStringSet("saved_looks", saved).apply()
                    }) { Text("Delete") }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        Spacer(Modifier.height(20.dp))
        Text("Reset", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("Put every appearance choice back to fresh-install defaults. Saved looks and accounts stay.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        var confirmReset by remember { mutableStateOf(false) }
        OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Reset appearance", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (confirmReset) {
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                title = { Text("Reset appearance?", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                text = { Text("Look, theme, accent, fonts, corners, card style, navigation and motion return to defaults.") },
                confirmButton = {
                    TextButton(onClick = { confirmReset = false; onAppearanceChange(AppearanceState()) }) { Text("Reset", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                },
                dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel", maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            )
        }
        Spacer(Modifier.height(110.dp))
    }
}

@Composable
private fun HelpSection(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(18.dp))
}
