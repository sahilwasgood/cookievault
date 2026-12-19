package com.tunevault.helper.widget

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.action.toParametersKey
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.tunevault.helper.MainActivity
import com.tunevault.helper.auth.CookieParser
import com.tunevault.helper.model.AccountStatus
import com.tunevault.helper.vault.CryptoVault
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

val AccountIdKey = stringPreferencesKey("widget_account_id")
val AccountIdParam = AccountIdKey.toParametersKey()

/** Copies one account's full token text — the widget's whole job. */
class CopyAccountAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val accountId = parameters[AccountIdParam].orEmpty()
        val vault = CryptoVault(context.applicationContext).load()
        val account = vault.accounts.firstOrNull { it.id == accountId } ?: vault.active
        if (account == null) {
            Toast.makeText(context, "No account saved yet — open TuneVault first", Toast.LENGTH_SHORT).show()
            return
        }
        val token = CookieParser.buildTokenText(
            cookie = account.cookie,
            visitorData = account.visitorData,
            dataSyncId = account.dataSyncId,
            authUser = account.authUser,
            accountName = account.name,
            accountEmail = account.email,
            accountChannelHandle = account.handle,
        )
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("TuneVault token", token))
        Toast.makeText(context, "Copied token for ${account.displayName}", Toast.LENGTH_SHORT).show()
    }
}

class AccountWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val accounts = CryptoVault(context.applicationContext).load().accounts

        provideContent {
            val prefs = currentState<Preferences>()
            val accountId = prefs[AccountIdKey]
            val account = accounts.firstOrNull { it.id == accountId } ?: accounts.firstOrNull()
            WidgetBody(
                name = account?.displayName ?: "No account yet",
                initials = account?.initials ?: "?",
                status = account?.status ?: AccountStatus.UNKNOWN,
                hasAccount = account != null,
                accountId = account?.id.orEmpty(),
            )
        }
    }

    @Composable
    private fun WidgetBody(
        name: String,
        initials: String,
        status: AccountStatus,
        hasAccount: Boolean,
        accountId: String,
    ) {
        val dotColor = when (status) {
            AccountStatus.VALID -> ColorProvider(Color.parseColor("#34D399"))
            AccountStatus.EXPIRED -> ColorProvider(Color.parseColor("#F87171"))
            AccountStatus.UNKNOWN -> ColorProvider(Color.parseColor("#FBBF24"))
        }
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color.parseColor("#1C1B1F")))
                .padding(16.dp)
                .clickable(actionRunCallback<CopyAccountAction>(actionParametersOf(AccountIdParam to accountId))),
            contentAlignment = Alignment.Center,
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier.size(44.dp)
                            .background(ColorProvider(Color.parseColor("#6750A4"))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            initials,
                            style = TextStyle(
                                color = ColorProvider(Color.WHITE),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                    Spacer(GlanceModifier.size(12.dp))
                    Column {
                        Text(
                            name,
                            style = TextStyle(
                                color = ColorProvider(Color.WHITE),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                        Text(
                            if (hasAccount) "Tap to copy token" else "Open TuneVault to add one",
                            style = TextStyle(
                                color = ColorProvider(Color.parseColor("#CAC4D0")),
                                fontSize = 12.sp,
                            ),
                        )
                    }
                    Spacer(GlanceModifier.size(10.dp))
                    Box(
                        modifier = GlanceModifier.size(10.dp).background(dotColor),
                        contentAlignment = Alignment.Center,
                    ) {}
                }
                Spacer(GlanceModifier.size(10.dp))
                Text(
                    if (hasAccount) "Full token for Metrolist · Prism · BitChord · LastWave" else "",
                    style = TextStyle(
                        color = ColorProvider(Color.parseColor("#938F99")),
                        fontSize = 11.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            MainScope().launch {
                val manager = GlanceAppWidgetManager(context)
                val ids = manager.getGlanceIds(AccountWidget::class.java)
                val widget = AccountWidget()
                ids.forEach { widget.update(context, it) }
            }
        }
    }
}

class AccountWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AccountWidget()
}
