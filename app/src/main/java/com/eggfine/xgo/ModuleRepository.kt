package com.eggfine.xgo

import android.content.pm.PackageManager
import io.github.libxposed.service.HookedTarget
import io.github.libxposed.service.XposedService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class ModuleRepository(private val packages: PackageManager) {
    suspend fun read(service: XposedService?): ModuleSnapshot = withContext(Dispatchers.IO) {
        val client = try {
            packages.getPackageInfo(XTarget.PACKAGE, PackageManager.PackageInfoFlags.of(0))
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
        val version = client?.let { it.versionName ?: "—" }
        if (service == null) return@withContext ModuleSnapshot(
            version, ModuleStatus.DISCONNECTED, build = client?.longVersionCode,
        )

        val api = runCatching { service.apiVersion }.getOrNull()
        val name = runCatching { "${service.frameworkName} (API $api)" }.getOrNull().takeIf { api != null }
        val scoped = runCatching { XTarget.PACKAGE in service.scope }.getOrNull()
        val running = if (api != null && api >= 102 && scoped == true) {
            runCatching {
                when (service.runningTargets.firstOrNull { it.processName == XTarget.PACKAGE }?.state) {
                    HookedTarget.State.UP_TO_DATE -> ModuleStatus.LOADED
                    HookedTarget.State.STALE -> ModuleStatus.STALE
                    HookedTarget.State.RELOADING -> ModuleStatus.RELOADING
                    HookedTarget.State.FAILED -> ModuleStatus.FAILED
                    null -> null
                }
            }.getOrDefault(ModuleStatus.UNKNOWN)
        } else null
        val settings = runCatching {
            if (api != null && api >= 102 && service.frameworkProperties and XposedService.PROP_CAP_REMOTE != 0L) {
                val prefs = service.getRemotePreferences(XTarget.SETTINGS)
                ModuleSettings.read(prefs)
            } else null
        }.getOrNull()

        ModuleSnapshot(
            version, resolveStatus(true, api, scoped, running), name, scoped, settings, client?.longVersionCode,
        )
    }

    suspend fun write(service: XposedService, settings: ModuleSettings): Boolean = withContext(Dispatchers.IO) {
        runCatching { settings.writeTo(service.getRemotePreferences(XTarget.SETTINGS)) }.getOrDefault(false)
    }
}
