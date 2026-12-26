package com.eggfine.xgo.hook

import android.app.Application
import android.os.SystemClock
import android.util.Log
import com.eggfine.xgo.FeedStyle
import com.eggfine.xgo.Capability
import com.eggfine.xgo.SessionReport
import com.eggfine.xgo.ModuleSettings
import com.eggfine.xgo.Option
import com.eggfine.xgo.XTarget
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.util.concurrent.atomic.AtomicBoolean

class XgoModule : XposedModule() {
    private val installed = AtomicBoolean()
    private var process: String? = null

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        if (!param.isSystemServer) process = param.processName
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!XTarget.accepts(param.packageName, process, param.isFirstPackage, param.applicationInfo.className)) return
        if (!installed.compareAndSet(false, true)) return
        try {
            if (frameworkProperties and XposedInterface.PROP_CAP_REMOTE == 0L) return
            val prefs = getRemotePreferences(XTarget.SETTINGS)
            val settings = ModuleSettings.read(prefs)
            val options = settings.options
            val navigation = settings.navigation
            val stats = if (settings.diagnostics) SessionReport() else null
            val customizeFeed = settings.feed != FeedStyle.ORIGINAL || settings.filters.active || settings.downloads.enabled
            val customize = navigation.enabled || customizeFeed
            if (!customize && stats == null && Option.TIMING !in options) return
            val loader = param.classLoader

            val app = Class.forName(XTarget.APPLICATION, false, loader)
                .asSubclass(Application::class.java)
            val method = app.getDeclaredMethod("onCreate")
            if (method.returnType != Void.TYPE) return
            hook(method).setId("xgo.application.onCreate")
                .setExceptionMode(XposedInterface.ExceptionMode.DEFAULT)
                .intercept { chain ->
                    if (stats != null) runCatching { stats.listen(chain.thisObject as Application) }
                        .onFailure { report(Log.WARN, "event=report_unavailable") }
                    if (customize) {
                        runCatching {
                            val context = chain.thisObject as Application
                            val version = context.packageManager.getPackageInfo(
                                XTarget.PACKAGE, android.content.pm.PackageManager.PackageInfoFlags.of(0),
                            ).longVersionCode
                            val mode = XTarget.mode(version)
                            if (mode != XTarget.Mode.UNAVAILABLE) {
                                report(Log.INFO, "event=compatibility build=$version mode=$mode")
                                val adaptive = mode == XTarget.Mode.AUTOMATIC
                                val immersive = if (customizeFeed) {
                                    if (settings.feed != FeedStyle.ORIGINAL) stats?.matched(Capability.FEED, false)
                                    if (settings.filters.ads) stats?.matched(Capability.ADS, false)
                                    if (settings.filters.content) stats?.matched(Capability.FILTER, false)
                                    if (settings.downloads.enabled) stats?.matched(Capability.MEDIA, false)
                                    runCatching {
                                        val host = HostCompose(loader, adaptive) {
                                            report(Log.INFO, "event=compatibility_matched site=${it.name}")
                                        }
                                        HomeFeed(host, settings.feed, settings, stats).install(this) { report(Log.INFO, it) }
                                    }.onFailure {
                                        report(Log.WARN, "event=feature_skipped feature=feed reason=${it.javaClass.simpleName}")
                                    }.getOrDefault(false) && settings.feed == FeedStyle.PAGES
                                } else false
                                if (navigation.enabled || immersive) {
                                    XNavigation(this, navigation, loader, adaptive, immersive, stats).install()
                                }
                            } else report(Log.WARN, "event=missing_x_build")
                        }.onFailure {
                            report(Log.WARN, "event=navigation_skipped reason=${it.javaClass.simpleName}")
                        }
                    }
                    if (Option.TIMING !in options) return@intercept chain.proceed()
                    val start = SystemClock.elapsedRealtimeNanos()
                    // Let X propagate its own exceptions. Never retry or replace its onCreate.
                    val result = chain.proceed()
                    val durationUs = (SystemClock.elapsedRealtimeNanos() - start) / 1_000L
                    report(Log.INFO, "event=application_created duration_us=$durationUs")
                    result
                }
        } catch (e: Exception) {
            report(Log.WARN, "event=diagnostic_skipped reason=${e.javaClass.simpleName}")
        } catch (e: LinkageError) {
            report(Log.WARN, "event=diagnostic_skipped reason=${e.javaClass.simpleName}")
        }
    }

    private fun report(priority: Int, message: String) {
        runCatching { log(priority, "XGO", message) }
    }
}
