package com.eggfine.xgo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleContractTest {
    @Test fun onlyMainPackageOfXIsAccepted() {
        val x = "com.twitter.android"
        val app = "com.x.android.XApplication"
        assertTrue(XTarget.accepts(x, x, true, app))
        assertFalse(XTarget.accepts(x, "$x:push", true, app))
        assertFalse(XTarget.accepts(x, null, true, app))
        assertFalse(XTarget.accepts("other", x, true, app))
        assertFalse(XTarget.accepts(x, x, false, app))
        assertFalse(XTarget.accepts(x, x, true, "android.app.Application"))
    }

    @Test fun configurationAloneNeverIndicatesALoadedModule() {
        assertEquals(ModuleStatus.DISCONNECTED, resolveStatus(false, null, null, null))
        assertEquals(ModuleStatus.INCOMPATIBLE, resolveStatus(true, 101, true, null))
        assertEquals(ModuleStatus.UNKNOWN, resolveStatus(true, 102, null, null))
        assertEquals(ModuleStatus.NO_SCOPE, resolveStatus(true, 102, false, null))
        assertEquals(ModuleStatus.WAITING, resolveStatus(true, 102, true, null))
    }

    @Test fun preservesFrameworkResultsIncludingQueryFailure() {
        for (state in listOf(ModuleStatus.LOADED, ModuleStatus.STALE, ModuleStatus.RELOADING, ModuleStatus.FAILED, ModuleStatus.UNKNOWN)) {
            assertEquals(state, resolveStatus(true, 102, true, state))
        }
    }
}
