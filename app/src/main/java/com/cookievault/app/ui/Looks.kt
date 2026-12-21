package com.cookievault.app.ui

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Prism-style "Looks": named color personalities on top of dynamic color.
 * Only accent roles change; surfaces stay dynamic so the OS wallpaper still
 * drives the base. Stored as a plain (non-secret) preference.
 */
object Looks {
    val names = listOf(
        "Dynamic", "Aurora", "Ocean", "Sakura", "Forest", "Amber", "Mono",
        "Midnight", "Sunset", "Lagoon", "Lavender", "Crimson",
    )

    private data class Accent(val primary: Color, val secondary: Color, val tertiary: Color)

    private fun accentFor(name: String, dark: Boolean): Accent? = when (name) {
        "Aurora" -> if (dark) Accent(Color(0xFFC4B5FD), Color(0xFFA5B4FC), Color(0xFFF9A8D4))
            else Accent(Color(0xFF6D28D9), Color(0xFF4F46E5), Color(0xFFDB2777))
        "Ocean" -> if (dark) Accent(Color(0xFF7DD3FC), Color(0xFF38BDF8), Color(0xFF2DD4BF))
            else Accent(Color(0xFF0369A1), Color(0xFF0284C7), Color(0xFF0D9488))
        "Sakura" -> if (dark) Accent(Color(0xFFF9A8D4), Color(0xFFF472B6), Color(0xFFFB7185))
            else Accent(Color(0xFFBE185D), Color(0xFFDB2777), Color(0xFFE11D48))
        "Forest" -> if (dark) Accent(Color(0xFF86EFAC), Color(0xFF4ADE80), Color(0xFFA3E635))
            else Accent(Color(0xFF15803D), Color(0xFF16A34A), Color(0xFF65A30D))
        "Amber" -> if (dark) Accent(Color(0xFFFCD34D), Color(0xFFF59E0B), Color(0xFFF97316))
            else Accent(Color(0xFFB45309), Color(0xFFD97706), Color(0xFFEA580C))
        "Mono" -> if (dark) Accent(Color(0xFFE7E5E4), Color(0xFFA8A29E), Color(0xFFD6D3D1))
            else Accent(Color(0xFF292524), Color(0xFF57534E), Color(0xFF78716C))
        "Midnight" -> if (dark) Accent(Color(0xFFA5B4FC), Color(0xFF818CF8), Color(0xFFC4B5FD))
            else Accent(Color(0xFF3730A3), Color(0xFF4338CA), Color(0xFF6D28D9))
        "Sunset" -> if (dark) Accent(Color(0xFFFB923C), Color(0xFFF472B6), Color(0xFFFACC15))
            else Accent(Color(0xFFC2410C), Color(0xFFDB2777), Color(0xFFCA8A04))
        "Lagoon" -> if (dark) Accent(Color(0xFF5EEAD4), Color(0xFF2DD4BF), Color(0xFF38BDF8))
            else Accent(Color(0xFF0F766E), Color(0xFF0891B2), Color(0xFF0369A1))
        "Lavender" -> if (dark) Accent(Color(0xFFDDD6FE), Color(0xFFC4B5FD), Color(0xFFFBCFE8))
            else Accent(Color(0xFF6D28D9), Color(0xFF7C3AED), Color(0xFFBE185D))
        "Crimson" -> if (dark) Accent(Color(0xFFFCA5A5), Color(0xFFF87171), Color(0xFFFB923C))
            else Accent(Color(0xFF991B1B), Color(0xFFB91C1C), Color(0xFFEA580C))
        else -> null
    }

    fun scheme(
        context: Context,
        look: String,
        dark: Boolean,
        accentHex: String = "",
        pureBlack: Boolean = false,
        dynamic: Boolean = true,
    ): ColorScheme {
        val base = if (!dynamic) {
            if (dark) darkColorScheme() else lightColorScheme()
        } else if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        val accent = accentFor(look, dark)
        var scheme = if (accent != null) base.copy(
            primary = accent.primary,
            secondary = accent.secondary,
            tertiary = accent.tertiary,
            primaryContainer = accent.primary.copy(alpha = 0.30f),
            secondaryContainer = accent.secondary.copy(alpha = 0.25f),
        ) else base
        val custom = accentHex.trim().removePrefix("#")
            .takeIf { it.length == 6 && it.all { c -> c.isDigit() || c in 'a'..'f' || c in 'A'..'F' } }
            ?.let { Color(0xFF000000L or it.toInt(16).toLong()) }
        if (custom != null) {
            scheme = scheme.copy(
                primary = custom,
                secondary = custom.copy(alpha = 0.85f),
                primaryContainer = custom.copy(alpha = 0.30f),
            )
        }
        if (pureBlack && dark) {
            scheme = scheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF0A0A0A),
                surfaceContainer = Color(0xFF101010),
                surfaceContainerHigh = Color(0xFF161616),
                surfaceContainerHighest = Color(0xFF1C1C1C),
            )
        }
        return scheme
    }

    fun load(context: Context): String =
        context.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE).getString("look", "Dynamic") ?: "Dynamic"

    fun save(context: Context, look: String) {
        context.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE).edit().putString("look", look).apply()
    }
}
