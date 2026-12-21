package com.cookievault.app.keepalive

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
import com.cookievault.app.R
import com.cookievault.app.model.AccountStatus
import com.cookievault.app.net.AccountValidator
import com.cookievault.app.vault.CryptoVault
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
        val snapshot = vault.load().accounts.toList()
        var anyExpired = false
        for (account in snapshot) {
            val withVisitor = if (account.visitorData.isBlank()) {
                account.copy(visitorData = AccountValidator.fetchFreshVisitorData().orEmpty())
            } else account
            val result = AccountValidator.validate(withVisitor)
            // Stamp and save per account transactionally: a worker killed
            // mid-loop must not lose earlier results, and concurrent UI writes
            // must not be clobbered by our snapshot.
            vault.update { state ->
                val target = state.accounts.firstOrNull { it.id == account.id } ?: return@update
                when (result.state) {
                    AccountValidator.State.VALID -> {
                        target.status = AccountStatus.VALID
                        AccountValidator.fetchProfiles(withVisitor)?.let { fetched ->
                            if (fetched.profiles.isNotEmpty()) {
                                target.profiles = fetched.profiles
                                if (fetched.profiles.none { it.id == target.activeProfileId }) {
                                    target.activeProfileId =
                                        fetched.profiles.firstOrNull { it.isSelected }?.id ?: fetched.profiles.firstOrNull()?.id
                                }
                            }
                            if (target.email.isBlank() && fetched.email.isNotBlank()) target.email = fetched.email
                        }
                    }
                    AccountValidator.State.EXPIRED -> {
                        if (target.status != AccountStatus.EXPIRED) anyExpired = true
                        target.status = AccountStatus.EXPIRED
                    }
                    AccountValidator.State.UNKNOWN -> Unit // inconclusive: keep status and timestamp
                }
                if (result.state != AccountValidator.State.UNKNOWN) {
                    target.lastValidatedAt = System.currentTimeMillis()
                }
                if (withVisitor.visitorData.isNotBlank()) target.visitorData = withVisitor.visitorData
                if (result.name.isNotBlank() && target.name.isBlank()) target.name = result.name
                if (result.email.isNotBlank() && target.email.isBlank()) target.email = result.email
                if (result.handle.isNotBlank() && target.handle.isBlank()) target.handle = result.handle
            }
        }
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
            .setContentTitle("A Cookie Vault login expired")
            .setContentText("Open Cookie Vault to sign in again — takes under a minute.")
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
