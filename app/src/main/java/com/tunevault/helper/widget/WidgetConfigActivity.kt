package com.tunevault.helper.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.state.updateAppWidgetState
import com.tunevault.helper.model.GoogleAccount
import com.tunevault.helper.vault.CryptoVault
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class WidgetConfigActivity : ComponentActivity() {

    private var widgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) finish()

        val accounts = CryptoVault(this).load().accounts

        setContent {
            MaterialTheme(colorScheme = dynamicDarkColorScheme(this)) {
                Scaffold(
                    topBar = { TopAppBar(title = { Text("Choose account") }) },
                ) { padding ->
                    Column(
                        Modifier.fillMaxSize().padding(padding).padding(20.dp),
                    ) {
                        Text(
                            "This widget will copy the selected account's full token on tap.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(16.dp))
                        if (accounts.isEmpty()) {
                            Text("No accounts yet. Open TuneVault, add an account, then place the widget again.")
                        } else {
                            var selected by remember { mutableStateOf(accounts.first().id) }
                            accounts.forEach { account: GoogleAccount ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { selected = account.id }.padding(vertical = 10.dp),
                                ) {
                                    RadioButton(selected = selected == account.id, onClick = { selected = account.id })
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(account.displayName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            account.email.ifBlank { account.handle },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = {
                                    val scope = MainScope()
                                    scope.launch {
                                        val glanceId = GlanceAppWidgetManager(this@WidgetConfigActivity).getGlanceIdBy(widgetId)
                                        updateAppWidgetState(this@WidgetConfigActivity, glanceId) { prefs: Preferences ->
                                            prefs.toMutablePreferences().apply { this[AccountIdKey] = selected }
                                        }
                                        AccountWidget().update(this@WidgetConfigActivity, glanceId)
                                    }
                                    val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                                    setResult(Activity.RESULT_OK, result)
                                    finish()
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                            ) { Text("Place widget") }
                        }
                    }
                }
            }
        }
    }
}
