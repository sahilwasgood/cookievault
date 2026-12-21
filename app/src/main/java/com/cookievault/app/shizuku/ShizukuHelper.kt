package com.cookievault.app.shizuku

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Optional Shizuku integration. Cookie Vault works fully without it; Shizuku only
 * unlocks shell-privileged helpers (battery-whitelist for reliable keep-alive
 * checks). It cannot — and we do not attempt to — read other apps' private
 * cookies: shell uid (2000) has no access to app data directories.
 */
object ShizukuHelper {

    const val REQUEST_CODE = 1001
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    fun isInstalled(context: Context): Boolean = runCatching {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0); true
    }.getOrDefault(false)

    fun isRunning(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun hasPermission(): Boolean = runCatching {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun requestPermission() {
        runCatching { Shizuku.requestPermission(REQUEST_CODE) }
    }

    /**
     * Runs a shell command via Shizuku; returns combined output. No secrets in commands.
     * Shizuku.newProcess became private in API 13.1.5, so reach it reflectively
     * (the route Hail uses); failures degrade to an explanatory string.
     */
    fun exec(command: String): String {
        val method = runCatching {
            Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java,
            ).apply { isAccessible = true }
        }.getOrNull() ?: return "Shizuku shell unavailable on this version"
        val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        val out = process.inputStream.bufferedReader().use { it.readText() }
        val err = process.errorStream.bufferedReader().use { it.readText() }
        process.waitFor()
        return (out + err).trim().take(4000)
    }

    /** One-tap reliability boost: doze whitelist + background-run appop + notifications grant. */
    fun boostReliability(context: Context): String {
        val pkg = context.packageName
        val results = listOf(
            exec("dumpsys deviceidle whitelist +$pkg"),
            exec("appops set $pkg RUN_ANY_IN_BACKGROUND allow"),
            exec("pm grant $pkg android.permission.POST_NOTIFICATIONS"),
        )
        return results.joinToString(" | ").take(4000)
    }

    fun whitelistBattery(context: Context): String =
        exec("dumpsys deviceidle whitelist +${context.packageName}")

    fun batteryWhitelisted(context: Context): Boolean =
        runCatching { exec("dumpsys deviceidle whitelist").contains(context.packageName) }.getOrDefault(false)
}
