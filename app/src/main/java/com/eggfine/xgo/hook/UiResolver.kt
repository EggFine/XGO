package com.eggfine.xgo.hook

/** Only concrete public static void methods from the host are supplied to this resolver. */
internal data class UiMethod<T>(val name: String, val parameters: List<String>, val value: T)

internal enum class Mismatch { MISSING, AMBIGUOUS, INCOMPLETE }
internal class NoUiMatch(val site: UiSite, val reason: Mismatch) : Exception()

/**
 * Exact references are the fast path. Only on a miss do we look for a renamed
 * owner in the same package and obfuscation family. No APK scan on X's main thread.
 * A child must resolve in the same class as its anchor, even when it moved.
 */
internal class UiResolver<T>(
    private val adaptive: Boolean,
    private val declared: (String) -> List<UiMethod<T>>,
    private val relocated: (UiSite) -> Unit = {},
) {
    private data class Match<T>(val owner: String, val method: UiMethod<T>)
    private val matches = mutableMapOf<UiSite, Result<Match<T>>>()

    fun target(site: UiSite): T = resolve(site).method.value

    private fun resolve(site: UiSite): Match<T> {
        matches[site]?.let { return it.getOrThrow() }
        val result = runCatching { find(site) }
        matches[site] = result
        return result.getOrThrow()
    }

    private fun find(site: UiSite): Match<T> {
        val anchor = site.anchor
        val expected = if (anchor == site) site.owner else resolve(anchor).owner
        fun inClass(owner: String): Match<T>? {
            val methods = try {
                declared(owner)
            } catch (_: ClassNotFoundException) {
                return null
            } catch (_: LinkageError) {
                // An incomplete view of the candidate set cannot establish uniqueness.
                throw NoUiMatch(site, Mismatch.INCOMPLETE)
            }
            val candidates = methods.filter {
                (adaptive || it.name == site.member) && it.parameters == site.parameters
            }
            if (candidates.size > 1) throw NoUiMatch(site, Mismatch.AMBIGUOUS)
            return candidates.singleOrNull()?.let { Match(owner, it) }
        }
        var hit = inClass(expected)
        if (adaptive && anchor == site && (hit == null || hit.method.name != site.member)) {
            // The original owner may now describe an unrelated component.
            val stem = expected.substringBeforeLast('.') + "."
            val suffix = expected.removePrefix(stem).drop(1)
            for (letter in 'a'..'z') {
                val owner = stem + letter + suffix
                if (owner == expected) continue
                val candidate = inClass(owner) ?: continue
                if (hit != null) throw NoUiMatch(site, Mismatch.AMBIGUOUS)
                hit = candidate
            }
        }
        val chosen = hit ?: throw NoUiMatch(site, Mismatch.MISSING)
        if (chosen.owner != site.owner || chosen.method.name != site.member) relocated(site)
        return chosen
    }
}
