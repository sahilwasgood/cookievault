package com.cookievault.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Everything appearance-related in one persisted state, modelled on Prism's
 * Look system + Metrolist/BitChord appearance settings. Encode/decode is the
 * shareable "look code" — community looks travel as text (or QR via the
 * detail screen's existing QR export of tokens).
 */
data class AppearanceState(
    val look: String = "Dynamic",
    val themeMode: String = "dark", // system | light | dark (dark-first, Prism-style glass)
    val fontFamily: String = "Manrope", // System | Manrope | Outfit
    val fontSize: String = "M", // S | M | L
    val corners: String = "Rounded", // Compact | Rounded | Extra round
    val density: String = "Standard", // Compact | Standard | Roomy
    val pureBlack: Boolean = false,
    val cardStyle: String = "Gradient", // Flat | Gradient | Glass
    val accentHex: String = "", // "" = follow look, else RRGGBB
    val iconVariant: String = "Sunset", // Sunset (orange, default) | Violet | Mono
    val reduceMotion: Boolean = false,
    val navStyle: String = "Floating", // Floating | Docked
    val navSlim: Boolean = false,
    val islandOverlay: Boolean = false,
    val dynamicColor: Boolean = true, // Prism's colour source: wallpaper vs fixed scheme
    val dayNight: Boolean = false, // light by day, dark by night, ignoring themeMode when on
) {
    val fontScale: Float get() = when (fontSize) { "S" -> 0.9f; "L" -> 1.15f; else -> 1.0f }
    val densityFactor: Float get() = when (density) { "Compact" -> 0.9f; "Roomy" -> 1.12f; else -> 1.0f }
    val cornerFactor: Float get() = when (corners) { "Compact" -> 0.65f; "Extra round" -> 1.35f; else -> 1.0f }

    fun encode(): String =
        "CV2:" + listOf(look, themeMode, fontFamily, fontSize, corners, density,
            if (pureBlack) "1" else "0", cardStyle, accentHex, iconVariant,
            if (reduceMotion) "1" else "0", navStyle,
            if (navSlim) "1" else "0", if (islandOverlay) "1" else "0",
            if (dynamicColor) "1" else "0", if (dayNight) "1" else "0").joinToString("|")

    companion object {
        fun decode(code: String): AppearanceState? {
            val trimmed = code.trim()
            if (trimmed.startsWith("CV2:")) {
                val p = trimmed.removePrefix("CV2:").split("|")
                if (p.size < 2) return null
                fun at(i: Int, fallback: String) = p.getOrNull(i)?.ifBlank { fallback } ?: fallback
                return AppearanceState(
                    look = at(0, "Dynamic"),
                    themeMode = at(1, "system"),
                    fontFamily = at(2, "Manrope"),
                    fontSize = at(3, "M"),
                    corners = at(4, "Rounded"),
                    density = at(5, "Standard"),
                    pureBlack = at(6, "0") == "1",
                    cardStyle = at(7, "Gradient"),
                    accentHex = at(8, ""),
                    iconVariant = at(9, "Violet"),
                    reduceMotion = at(10, "0") == "1",
                    navStyle = at(11, "Floating"),
                    navSlim = at(12, "0") == "1",
                    islandOverlay = at(13, "0") == "1",
                    dynamicColor = at(14, "1") == "1",
                    dayNight = at(15, "0") == "1",
                )
            }
            if (trimmed.startsWith("TV1:")) {
                val p = trimmed.removePrefix("TV1:").split(":")
                if (p.size < 2) return null
                return AppearanceState(
                    look = p[0].ifBlank { "Dynamic" },
                    themeMode = p[1].ifBlank { "system" },
                    fontSize = p.getOrNull(2)?.ifBlank { "M" } ?: "M",
                    corners = p.getOrNull(3)?.ifBlank { "Rounded" } ?: "Rounded",
                )
            }
            return null
        }

        fun load(context: Context): AppearanceState {
            val p = context.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE)
            return AppearanceState(
                look = p.getString("look", "Dynamic") ?: "Dynamic",
                themeMode = p.getString("theme_mode", "dark") ?: "system",
                fontFamily = p.getString("font_family", "Manrope") ?: "Manrope",
                fontSize = p.getString("font_size", "M") ?: "M",
                corners = p.getString("corners", "Rounded") ?: "Rounded",
                density = p.getString("density", "Standard") ?: "Standard",
                pureBlack = p.getBoolean("pure_black", false),
                cardStyle = p.getString("card_style", "Gradient") ?: "Gradient",
                accentHex = p.getString("accent_hex", "") ?: "",
                iconVariant = p.getString("icon_variant", "Sunset") ?: "Violet",
                reduceMotion = p.getBoolean("reduce_motion", false),
                navStyle = p.getString("nav_style", "Floating") ?: "Floating",
                navSlim = p.getBoolean("nav_slim", false),
                islandOverlay = p.getBoolean("island_overlay", false),
                dynamicColor = p.getBoolean("dynamic_color", true),
                dayNight = p.getBoolean("day_night", false),
            )
        }

        fun save(context: Context, s: AppearanceState) {
            context.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE).edit()
                .putString("look", s.look)
                .putString("theme_mode", s.themeMode)
                .putString("font_family", s.fontFamily)
                .putString("font_size", s.fontSize)
                .putString("corners", s.corners)
                .putString("density", s.density)
                .putBoolean("pure_black", s.pureBlack)
                .putString("card_style", s.cardStyle)
                .putString("accent_hex", s.accentHex)
                .putString("icon_variant", s.iconVariant)
                .putBoolean("reduce_motion", s.reduceMotion)
                .putString("nav_style", s.navStyle)
                .putBoolean("nav_slim", s.navSlim)
                .putBoolean("island_overlay", s.islandOverlay)
                .putBoolean("dynamic_color", s.dynamicColor)
                .putBoolean("day_night", s.dayNight)
                .apply()
        }
    }
}

/** Runtime app-icon switching via activity aliases (Prism/Metrolist do the same). */
object IconSwitcher {
    private val aliases = mapOf(
        "Sunset" to "com.cookievault.app.MainActivity",
        "Violet" to "com.cookievault.app.MainActivityIconSunset",
        "Mono" to "com.cookievault.app.MainActivityIconMono",
    )

    fun apply(context: Context, variant: String) {
        val pm = context.packageManager
        val target = aliases[variant] ?: aliases.getValue("Sunset")
        // Enable the new entry point first so the app is never icon-less.
        pm.setComponentEnabledSetting(
            ComponentName(context, target),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        aliases.values.filter { it != target }.forEach { name ->
            pm.setComponentEnabledSetting(
                ComponentName(context, name),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
