package com.eggfine.xgo

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eggfine.shadow.ui.ShadowTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var revision by mutableIntStateOf(0)
    private val preferences by lazy { getSharedPreferences("display", MODE_PRIVATE) }
    private val repository by lazy { ModuleRepository(packageManager) }

    override fun onResume() {
        super.onResume()
        revision++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }

    @Composable
    private fun App() {
        val service by (application as XgoApplication).service.collectAsStateWithLifecycle()
        var snapshot by remember(service) { mutableStateOf<ModuleSnapshot?>(null) }
        var page by rememberSaveable { mutableIntStateOf(0) }
        var saving by remember { mutableStateOf(false) }
        var appearance by remember { mutableIntStateOf(preferences.getInt("mode", 0).coerceIn(0, 2)) }
        val dark = when (appearance) {
            1 -> false
            2 -> true
            else -> isSystemInDarkTheme()
        }
        val scope = rememberCoroutineScope()

        LaunchedEffect(service, revision) { snapshot = repository.read(service) }
        LaunchedEffect(dark) {
            val bars = SystemBarStyle.auto(0, 0) { dark }
            enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        }
        BackHandler(enabled = page != 0) { page = 0 }

        ShadowTheme(dark = dark) {
            XgoScreen(
                snapshot = snapshot,
                saving = saving,
                page = page,
                appearance = appearance,
                onPage = { page = it },
                onRefresh = { revision++ },
                onOpenX = { open(packageManager.getLaunchIntentForPackage(XTarget.PACKAGE), R.string.launch_failed) },
                onRepository = { name ->
                    open(Intent(Intent.ACTION_VIEW, "https://github.com/EggFine/$name".toUri()), R.string.no_browser)
                },
                onAppearance = {
                    appearance = it
                    preferences.edit { putInt("mode", it) }
                },
                onOption = { option, enabled ->
                    val connected = service
                    if (connected != null && !saving) {
                        saving = true
                        scope.launch {
                            try {
                                val saved = repository.writeOption(connected, option, enabled)
                                notifyUser(if (saved) R.string.restart else R.string.save_failed)
                                if (saved && connected === service) {
                                    snapshot = repository.read(connected)
                                }
                            } finally {
                                saving = false
                            }
                        }
                    }
                },
            )
        }
    }

    private fun open(intent: Intent?, errorMessage: Int) {
        if (intent == null) return notifyUser(errorMessage)
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            notifyUser(errorMessage)
        } catch (_: SecurityException) {
            notifyUser(errorMessage)
        }
    }

    private fun notifyUser(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
