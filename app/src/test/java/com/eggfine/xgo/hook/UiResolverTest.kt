package com.eggfine.xgo.hook

import org.junit.Assert.*
import org.junit.Test

class UiResolverTest {
    private val methods = mutableMapOf<String, MutableList<UiMethod<String>>>()
    private val reads = mutableListOf<String>()
    private val moved = mutableListOf<UiSite>()

    private fun declare(site: UiSite, owner: String = site.owner, name: String = site.member) {
        methods.getOrPut(owner) { mutableListOf() }.add(UiMethod(name, site.parameters, "$owner#$name"))
    }

    private fun resolver(automatic: Boolean = true) = UiResolver<String>(automatic, { owner ->
        reads += owner
        methods[owner] ?: throw ClassNotFoundException(owner)
    }) { moved += it }

    @Test fun referenceBuildUsesOnlyRecordedOwnersAndMethodNames() {
        UiSite.entries.forEach { declare(it) }
        val resolver = resolver(automatic = false)
        UiSite.entries.forEach { assertEquals("${it.owner}#${it.member}", resolver.target(it)) }
        assertTrue(moved.isEmpty())
        assertEquals(UiSite.entries.size, reads.size)
    }

    @Test fun renamedHomeResolvesOnceAndDoesNotDependOnVersionNumber() {
        val site = UiSite.HOME
        val shifted = "com.x.subscriptions.l"
        declare(site, shifted)
        val resolver = resolver()
        assertEquals("$shifted#k", resolver.target(site))
        val attempts = reads.size
        assertTrue(attempts in 2..26)
        assertEquals("$shifted#k", resolver.target(site))
        assertEquals(attempts, reads.size)
        assertEquals(listOf(site), moved)
    }

    @Test fun referenceBuildWillNotSpeculateAfterAMiss() {
        declare(UiSite.HOME, "com.x.subscriptions.l")
        val error = assertThrows(NoUiMatch::class.java) { resolver(false).target(UiSite.HOME) }
        assertEquals(Mismatch.MISSING, error.reason)
        assertEquals(listOf(UiSite.HOME.owner), reads)
    }

    @Test fun ambiguityIsCachedAndDoesNotPoisonUnrelatedSites() {
        declare(UiSite.HOME, "com.x.subscriptions.l")
        declare(UiSite.HOME, "com.x.subscriptions.s", "a")
        declare(UiSite.TITLE)
        val resolver = resolver()
        val error = assertThrows(NoUiMatch::class.java) { resolver.target(UiSite.HOME) }
        assertEquals(Mismatch.AMBIGUOUS, error.reason)
        val count = reads.size
        assertThrows(NoUiMatch::class.java) { resolver.target(UiSite.HOME) }
        assertEquals(count, reads.size)
        assertEquals("${UiSite.TITLE.owner}#i", resolver.target(UiSite.TITLE))
    }

    @Test fun aCommonSignatureIsNeverSearchedOutsideTheVerifiedDrawer() {
        declare(UiSite.DRAWER)
        declare(UiSite.THEME, "com.x.main.drawer.z")
        val error = assertThrows(NoUiMatch::class.java) { resolver().target(UiSite.THEME) }
        assertEquals(UiSite.THEME, error.site)
        assertEquals(Mismatch.MISSING, error.reason)
        assertEquals(setOf(UiSite.DRAWER.owner), reads.toSet())
    }

    @Test fun renamedDrawerUsesItsOwnChildrenOnly() {
        val owner = "com.x.main.drawer.m"
        declare(UiSite.DRAWER, owner, "z")
        declare(UiSite.THEME, owner, "e")
        declare(UiSite.THEME)
        assertEquals("$owner#e", resolver().target(UiSite.THEME))
    }

    @Test fun sameOwnerWithTwoMatchingMethodsIsNotUnique() {
        declare(UiSite.DRAWER)
        declare(UiSite.THEME)
        declare(UiSite.THEME, name = "z")
        assertEquals(Mismatch.AMBIGUOUS,
            assertThrows(NoUiMatch::class.java) { resolver().target(UiSite.THEME) }.reason)
    }

    @Test fun incompleteCandidateSetCannotProveUniqueness() {
        val resolve = UiResolver<String>(true, { owner ->
            when (owner) {
                "com.x.subscriptions.b" -> throw NoClassDefFoundError()
                "com.x.subscriptions.a" -> listOf(UiMethod("k", UiSite.HOME.parameters, "possible"))
                else -> emptyList()
            }
        })
        assertEquals(Mismatch.INCOMPLETE,
            assertThrows(NoUiMatch::class.java) { resolve.target(UiSite.HOME) }.reason)
    }

    @Test fun matchingArityAndAPartialSignatureAreNotEnough() {
        val site = UiSite.HOME
        val args = site.parameters.toMutableList().apply { this[12] = "int" }
        methods[site.owner] = mutableListOf(UiMethod(site.member, args, "wrong"))
        assertEquals(Mismatch.MISSING,
            assertThrows(NoUiMatch::class.java) { resolver().target(site) }.reason)
    }

    @Test fun partialRegistrationsRollBackInReverseEvenIfOneRemovalFails() {
        val removed = mutableListOf<Int>()
        val group = FeatureHooks<Int> { id -> removed.add(id); if (id == 2) error("fixture") }
        assertThrows(IllegalStateException::class.java) {
            group.install { record ->
                record(1)
                record(2)
                assertFalse(group.active)
                error("registration failed")
            }
        }
        assertFalse(group.active)
        assertEquals(listOf(2, 1), removed)
        val other = FeatureHooks<Int> { fail() }
        other.install { it(3) }
        assertTrue(other.active)
    }
}
