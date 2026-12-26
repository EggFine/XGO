package com.eggfine.xgo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import java.util.concurrent.atomic.AtomicIntegerArray
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

internal enum class Capability(val title: Label) {
    NAVIGATION(Label.NAV_GROUP), DRAWER(Label.DRAWER), FEED(Label.FEED),
    ADS(Label.HIDE_PROMOTION), FILTER(Label.FILTERS), MEDIA(Label.MEDIA), VIDEO(Label.PLAYBACK),
}

internal enum class Metric(val title: Label) {
    ADS(Label.HIDE_PROMOTION), FILTERED(Label.HITS), RENDERED(Label.RENDERED),
    SPECIAL(Label.SPECIAL), NATIVE(Label.FALLBACK), ERRORS(Label.MISMATCH), SAVED(Label.QUEUED),
}

internal enum class Match(val title: Label) {
    OFF(Label.INACTIVE), READY(Label.READY), SKIPPED(Label.SKIPPED),
}

/** This wire format contains only fixed-size enums and counters. No arbitrary strings. */
internal class SessionSnapshot private constructor(private val states: IntArray, private val counts: IntArray) {
    operator fun get(feature: Capability) = Match.entries[states[feature.ordinal]]
    operator fun get(event: Metric) = counts[event.ordinal]

    companion object {
        fun parse(states: IntArray?, counts: IntArray?): SessionSnapshot? {
            if (states == null || states.size != Capability.entries.size || states.any { it !in Match.entries.indices }) return null
            if (counts == null || counts.size != Metric.entries.size || counts.any { it < 0 }) return null
            return SessionSnapshot(states.copyOf(), counts.copyOf())
        }
    }
}

internal class SessionReport {
    private val states = AtomicIntegerArray(Capability.entries.size)
    private val counts = AtomicIntegerArray(Metric.entries.size)
    fun matched(feature: Capability, ready: Boolean) {
        states.set(feature.ordinal, if (ready) Match.READY.ordinal else Match.SKIPPED.ordinal)
    }
    fun hit(event: Metric) { counts.incrementAndGet(event.ordinal) }
    private fun AtomicIntegerArray.copy() = IntArray(length()) { get(it) }
    fun snapshot() = SessionSnapshot.parse(states.copy(), counts.copy())!!

    /** Installed only when requested. The sender must hold XGO's signature permission. */
    fun listen(context: Context) {
        context.registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != QUERY || !isOrderedBroadcast) return
                setResultExtras(Bundle().apply {
                    putIntArray(STATUS, states.copy())
                    putIntArray(COUNTS, counts.copy())
                })
                resultCode = VERSION
            }
        }, IntentFilter(QUERY), PERMISSION, null, Context.RECEIVER_EXPORTED)
    }

    companion object {
        private const val QUERY = "com.eggfine.xgo.CHECK_SESSION"
        private const val PERMISSION = "com.eggfine.xgo.permission.CHECK_SESSION"
        private const val VERSION = 1
        private const val STATUS = "matches"
        private const val COUNTS = "counts"

        // Registered-only targets a running process without starting X.
        suspend fun request(context: Context): SessionSnapshot? = withTimeoutOrNull(2200L) {
            suspendCancellableCoroutine { continuation ->
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context, intent: Intent) {
                        if (!continuation.isActive) return
                        val snapshot = runCatching {
                            val data = getResultExtras(false)
                            if (resultCode == VERSION && data != null)
                                SessionSnapshot.parse(data.getIntArray(STATUS), data.getIntArray(COUNTS))
                            else null
                        }.getOrNull()
                        continuation.resume(snapshot)
                    }
                }
                val intent = Intent(QUERY).setPackage(XTarget.PACKAGE)
                    .addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY)
                try {
                    context.applicationContext.sendOrderedBroadcast(intent, null, receiver, null, 0, null, null)
                } catch (_: RuntimeException) {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
    }
}
