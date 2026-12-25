package com.eggfine.xgo

import android.annotation.SuppressLint
import android.content.pm.PackageManager
import io.github.libxposed.service.HookedTarget
import io.github.libxposed.service.XposedService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class ModuleRepository(private val packages: PackageManager) {
    suspend fun read(service: XposedService?): ModuleSnapshot = withContext(Dispatchers.IO) {
        val version = try {
            packages.getPackageInfo(XTarget.PACKAGE, PackageManager.PackageInfoFlags.of(0)).versionName ?: "—"
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
        if (service == null) return@withContext ModuleSnapshot(version, ModuleStatus.DISCONNECTED)

        val api = runCatching { service.apiVersion }.getOrNull()
        val name = runCatching { "${service.frameworkName} · API $api" }.getOrNull().takeIf { api != null }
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
        val timing = runCatching {
            if (api != null && api >= 102 && service.frameworkProperties and XposedService.PROP_CAP_REMOTE != 0L) {
                service.getRemotePreferences(XTarget.SETTINGS).getBoolean(XTarget.TIME_INITIALIZATION, false)
            } else null
        }.getOrNull()

        ModuleSnapshot(
            version, resolveStatus(true, api, scoped, running), name, scoped, timing,
        )
    }

    // The KTX edit extension discards the remote commit result needed for error reporting.
    @SuppressLint("UseKtx")
    suspend fun writeTiming(service: XposedService, enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            service.getRemotePreferences(XTarget.SETTINGS)
                .edit().putBoolean(XTarget.TIME_INITIALIZATION, enabled).commit()
        }.getOrDefault(false)
    }
}
