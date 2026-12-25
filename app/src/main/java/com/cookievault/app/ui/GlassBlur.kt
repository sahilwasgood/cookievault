package com.cookievault.app.ui

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer

/** True backdrop blur via Compose BlurEffect (API 31+). Below that, glass alpha carries the look. */
object GlassBlur {
    fun Modifier.blur(radius: Float = 20f): Modifier = graphicsLayer {
        renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
    }

    fun Modifier.blurCompat(radius: Float = 20f): Modifier =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) blur(radius) else this
}
