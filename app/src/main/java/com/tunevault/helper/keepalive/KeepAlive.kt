package com.tunevault.helper.keepalive

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tunevault.helper.R
import com.tunevault.helper.model.AccountStatus
import com.tunevault.helper.net.AccountValidator
import com.tunevault.helper.vault.CryptoVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * "Keep it alive" = watch it like a hawk. Google rotates session cookies with
 * no refresh API, so immortality is impossible; what we can do is detect death
 * within hours, tell the user, and make re-harvest one tap. Validation never
 * extends a cookie — it only proves (or disproves) that it still signs.
 */
class KeepAliveWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val vault = CryptoVault(applicationContext)
        val state = vault.load()
        var changed = false
        var anyExpired = false
        for (account in state.accounts) {
            val result = runCatching { AccountValidator.validate(account) }.getOrNull() ?: continue
            when (result.state) {
                AccountValidator.State.VALID -> {
                    account.status = AccountStatus.VALID
                    AccountValidator.fetchProfiles(account)?.let { fetched ->
                        if (fetched.profiles.isNotEmpty()) {
                            account.profiles = fetched.profiles
                            if (fetched.profiles.none { it.id == account.activeProfileId }) {
                                account.activeProfileId =
                                    fetched.profiles.firstOrNull { it.isSelected }?.id ?: fetched.profiles.firstOrNull()?.id
                            }
                        }
                        if (account.email.isBlank() && fetched.email.isNotBlank()) account.email = fetched.email
                    }
                }
                AccountValidator.State.EXPIRED -> {
                    if (account.status != AccountStatus.EXPIRED) anyExpired = true
                    account.status = AccountStatus.EXPIRED
                }
                AccountValidator.State.UNKNOWN -> Unit // inconclusive: keep prior status
            }
            if (result.name.isNotBlank() && account.name.isBlank()) account.name = result.name
            if (result.email.isNotBlank() && account.email.isBlank()) account.email = result.email
            if (result.handle.isNotBlank() && account.handle.isBlank()) account.handle = result.handle
            account.lastValidatedAt = System.currentTimeMillis()
            changed = true
        }
        if (changed) vault.save(state)
        if (anyExpired) notifyExpired(applicationContext)
        Result.success()
    }

    private fun notifyExpired(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Session expiry", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        val note = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("A TuneVault login expired")
            .setContentText("Open TuneVault to sign in again — takes under a minute.")
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(1001, note) }
    }

    companion object {
        const val CHANNEL = "tunevault-expiry"
        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<KeepAliveWorker>(6, TimeUnit.HOURS)
                .setInitialDelay(30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "tunevault-keepalive", ExistingPeriodicWorkPolicy.KEEP, request,
            )
        }
    }
}
