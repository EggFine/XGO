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
        var pending by remember(service) { mutableStateOf<ModuleSettings?>(null) }
        var appearance by remember { mutableIntStateOf(preferences.getInt("mode", 0).coerceIn(0, 2)) }
        val dark = when (appearance) {
            1 -> false
            2 -> true
            else -> isSystemInDarkTheme()
        }
        val scope = rememberCoroutineScope()

        LaunchedEffect(service, revision) {
            val previous = snapshot
            val fresh = repository.read(service)
            if (snapshot === previous) snapshot = fresh
        }
        LaunchedEffect(dark) {
            val bars = SystemBarStyle.auto(0, 0) { dark }
            enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        }
        BackHandler(enabled = page != 0) { page = 0 }

        ShadowTheme(dark = dark) {
            XgoScreen(
                snapshot = pending?.let { snapshot?.copy(settings = it) } ?: snapshot,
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
                onSettings = { updated ->
                    val connected = service
                    if (connected != null && snapshot?.settings != null) {
                        // Reflect taps immediately. Each commit contains the entire settings
                        // snapshot, so rapid edits need only one writer and the latest value.
                        val idle = pending == null
                        pending = updated
                        if (idle) scope.launch {
                            while (connected === service) {
                                val next = pending ?: break
                                val saved = repository.write(connected, next)
                                if (connected !== service) break
                                if (saved) snapshot = snapshot?.copy(settings = next)
                                if (pending == next) {
                                    pending = null
                                    if (!saved) notifyUser(R.string.save_failed)
                                }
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
