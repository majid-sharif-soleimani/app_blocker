package com.majid.appblocker.domain.policy

/**
 * Reusable Unicode-aware whole-term matching utility to prevent partial substring false positives.
 */
object TermMatcher {

    fun containsWholeTerm(haystack: String, needle: String): Boolean {
        if (needle.isEmpty()) return false
        if (haystack == needle) return true
        if (!haystack.contains(needle)) return false
        val escaped = Regex.escape(needle)
        val regex = Regex("(^|[^\\p{L}\\p{N}])$escaped($|[^\\p{L}\\p{N}])")
        return regex.containsMatchIn(haystack)
    }

    fun anyTextMatchesAnyTerm(texts: List<String>, terms: Set<String>): Boolean {
        if (texts.isEmpty() || terms.isEmpty()) return false
        return texts.any { text ->
            terms.any { term -> containsWholeTerm(text, term) }
        }
    }
}
