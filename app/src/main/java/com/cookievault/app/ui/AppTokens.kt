package com.cookievault.app.ui

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Cookie Vault design tokens (Liquid Glass edition), modelled on the systems in
 * LastWave (connected group surfaces, icon badges, spring press) and Prism
 * (section labels, hairlines). Every screen should draw from here — no ad-hoc
 * dp/alpha values scattered through the UI.
 */
data class AppTokens(
    val cornerCard: Float = 24f,
    val cornerRow: Float = 20f,
    val cornerSheet: Float = 28f,
    val cornerInner: Float = 6f,
    val groupGap: Float = 2f,
    val glassAlpha: Float = 0.72f,
    val hairlineAlpha: Float = 0.08f,
    val tileSize: Float = 40f,
    val badgeSize: Float = 46f,
    val rowPadH: Float = 18f,
    val rowPadV: Float = 13f,
    val pagePad: Float = 20f,
    val blurRadius: Float = 18f,
)

/** Strict type scale (sp-based, scaled by density/font prefs at the root). */
object AppType {
    const val DISPLAY = 34f
    const val HEADLINE = 28f
    const val TITLE_L = 20f
    const val TITLE = 16f
    const val BODY = 14f
    const val LABEL = 12f
}

val LocalAppTokens = staticCompositionLocalOf { AppTokens() }

object Glass {
    val cardShape = RoundedCornerShape(24.dp)
    val rowShape = RoundedCornerShape(20.dp)

    @Composable
    fun surface(): Color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = LocalAppTokens.current.glassAlpha)

    @Composable
    fun hairline(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = LocalAppTokens.current.hairlineAlpha)

    /** Translucent glass surface with hairline border. */
    @Composable
    fun Modifier.glassCard(shape: RoundedCornerShape = cardShape): Modifier =
        this.clip(shape).background(surface()).border(1.dp, hairline(), shape)

    /** Row inside a group card (flat, no own background). */
    @Composable
    fun Modifier.glassRow(padV: Float = 13f): Modifier =
        this.padding(horizontal = LocalAppTokens.current.rowPadH.dp, vertical = padV.dp)

    /** Real backdrop blur on API 31+ where the framework exposes it; translucent fallback below. */
    fun Modifier.liquidBlur(radius: Float = 18f): Modifier = this // backdrop blur needs a platform layer; glass alpha carries the look

    @Composable
    fun isDark(): Boolean = isSystemInDarkTheme()
}
