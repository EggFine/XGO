package com.eggfine.xgo

internal enum class ModuleStatus {
    DISCONNECTED, INCOMPATIBLE, UNKNOWN, NO_SCOPE, WAITING, LOADED, STALE, RELOADING, FAILED
}

internal data class ModuleSnapshot(
    val targetVersion: String?,
    val status: ModuleStatus,
    val framework: String? = null,
    val inScope: Boolean? = null,
    val settings: ModuleSettings? = null,
    val build: Long? = null,
)

// Scope is a configuration fact. Only a running target can confirm a loaded module.
internal fun resolveStatus(
    connected: Boolean,
    api: Int?,
    scoped: Boolean?,
    running: ModuleStatus?,
): ModuleStatus = when {
    !connected -> ModuleStatus.DISCONNECTED
    api == null -> ModuleStatus.UNKNOWN
    api < 102 -> ModuleStatus.INCOMPATIBLE
    scoped == null -> ModuleStatus.UNKNOWN
    !scoped -> ModuleStatus.NO_SCOPE
    else -> running ?: ModuleStatus.WAITING
}
