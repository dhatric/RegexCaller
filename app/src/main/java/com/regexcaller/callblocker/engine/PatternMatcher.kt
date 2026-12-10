package com.regexcaller.callblocker.engine

import com.regexcaller.callblocker.data.db.BlockRule
import com.regexcaller.callblocker.data.model.BlockAction
import java.util.concurrent.ConcurrentHashMap

/**
 * Core matching engine: decides whether an incoming number matches a rule.
 *
 * Runs on the call-screening hot path, so compiled patterns are cached and user-supplied
 * regexes are evaluated against a deadline to protect against catastrophic backtracking.
 */
object PatternMatcher {

    /** Longest pattern accepted from the UI or a backup file. */
    const val MAX_PATTERN_LENGTH = 200

    /** Per-evaluation budget for a single user regex. */
    private const val REGEX_TIME_BUDGET_MS = 250L

    private const val MAX_CACHED_PATTERNS = 512

    private val regexCache = ConcurrentHashMap<String, Regex>()

    /**
     * Converts a wildcard pattern into a standard regex.
     */
    fun buildWildcardRegex(pattern: String): String {
        val sb = StringBuilder("^")
        for (char in pattern) {
            when (char) {
                '*'  -> sb.append(".*")
                '?'  -> sb.append(".")
                '.', '+', '^', '$', '{', '}', '[', ']', '(', ')', '|', '\\' ->
                    sb.append("\\$char")
                else -> sb.append(char)
            }
        }
        sb.append("$")
        return sb.toString()
    }

    /**
     * Generates a plain English description of what the wildcard pattern does.
     */
    fun getPatternDescription(pattern: String): String {
        if (pattern.isBlank()) return ""

        if (pattern.all { it == '*' }) {
            return "Matches absolutely ALL numbers"
        }

        val hasPrefixStar = pattern.startsWith("*")
        val hasSuffixStar = pattern.endsWith("*")
        val hasQuestionMark = pattern.contains("?")

        // Strip out the start/end stars for the message
        val coreContent = pattern.trim('*')

        if (hasPrefixStar && hasSuffixStar) {
            return "Matches any number containing \"$coreContent\""
        }

        if (hasSuffixStar) {
            return "Matches numbers starting with \"$coreContent\""
        }

        if (hasPrefixStar) {
            return "Matches numbers ending with \"$coreContent\""
        }

        if (hasQuestionMark) {
            return "Matches numbers of this exact length, where each ? is any single digit"
        }

        return "Matches this exact number"
    }

    /**
     * Matches using wildcard semantics (exact, whole number match bounded by pattern).
     */
    fun matchWildcard(number: String, pattern: String): Boolean {
        val cleanPattern = pattern.trim()
        if (cleanPattern.isBlank()) return false
        val regex = compiled(WILDCARD_PREFIX + cleanPattern) {
            buildWildcardRegex(cleanPattern)
        } ?: return false
        return regex.matches(number.trim())
    }

    /**
     * Matches raw regex. Allows un-anchored substrings depending on user input regex.
     * Gives up (no match) if evaluation exceeds the time budget.
     */
    fun matchRegex(number: String, pattern: String): Boolean {
        val cleanPattern = pattern.trim()
        if (cleanPattern.isBlank()) return false
        val regex = compiled(REGEX_PREFIX + cleanPattern) { cleanPattern } ?: return false
        val input = DeadlineCharSequence(
            number.trim(),
            System.nanoTime() + REGEX_TIME_BUDGET_MS * 1_000_000
        )
        return try {
            regex.containsMatchIn(input)
        } catch (e: RegexTimeoutException) {
            false
        }
    }

    /**
     * Determines if a single [rule] matches a given [incomingRaw] number.
     * Takes care of checking all matching variants of the number.
     */
    fun matches(incomingRaw: String, rule: BlockRule): Boolean =
        matches(NumberNormalizer.allVariants(incomingRaw), rule)

    private fun matches(variants: List<String>, rule: BlockRule): Boolean {
        if (!rule.isEnabled) return false
        if (variants.isEmpty()) return false

        return variants.any { number ->
            if (rule.isRegex) {
                matchRegex(number, rule.pattern)
            } else {
                matchWildcard(number, rule.pattern)
            }
        }
    }

    /**
     * Evaluates a number against an entire list of rules.
     * ALLOW rules win over everything else; otherwise list order is preserved.
     */
    fun findMatchingRule(incomingRaw: String, rules: List<BlockRule>): BlockRule? {
        if (incomingRaw.isBlank()) return null
        val variants = NumberNormalizer.allVariants(incomingRaw)
        val (allowRules, otherRules) = rules.partition {
            it.action.trim().equals(BlockAction.ALLOW, ignoreCase = true)
        }
        return allowRules.firstOrNull { matches(variants, it) }
            ?: otherRules.firstOrNull { matches(variants, it) }
    }

    /**
     * Checks if a user's typed pattern is valid or going to crash regex compiler.
     * Returns a user-facing error message, or null when the pattern is valid.
     */
    fun validatePattern(pattern: String, isRegex: Boolean): String? {
        if (pattern.isBlank()) return "Pattern cannot be empty"
        if (pattern.length > MAX_PATTERN_LENGTH) {
            return "Pattern is too long (max $MAX_PATTERN_LENGTH characters)"
        }
        return try {
            Regex(if (isRegex) pattern else buildWildcardRegex(pattern))
            null
        } catch (e: IllegalArgumentException) {
            "Invalid pattern: ${e.message?.lineSequence()?.firstOrNull().orEmpty()}"
        }
    }

    private inline fun compiled(key: String, source: () -> String): Regex? {
        regexCache[key]?.let { return it }
        val regex = try {
            Regex(source())
        } catch (e: IllegalArgumentException) {
            return null
        }
        if (regexCache.size >= MAX_CACHED_PATTERNS) regexCache.clear()
        regexCache[key] = regex
        return regex
    }

    private const val WILDCARD_PREFIX = "w:"
    private const val REGEX_PREFIX = "r:"

    private class RegexTimeoutException : RuntimeException() {
        override fun fillInStackTrace(): Throwable = this
    }

    /**
     * A CharSequence that aborts regex evaluation once a deadline passes. The JVM's
     * java.util.regex reads input through charAt(), so checking the clock there bounds runaway
     * backtracking. Android's ICU-backed regex copies the input first, so on device the real
     * guards are the short input (numbers are capped in CallBlockerService), the pattern
     * length limit, and the service awaiting the lookup under a timeout.
     */
    private class DeadlineCharSequence(
        private val inner: CharSequence,
        private val deadlineNanos: Long
    ) : CharSequence {
        override val length: Int get() = inner.length

        override fun get(index: Int): Char {
            if (System.nanoTime() > deadlineNanos) throw RegexTimeoutException()
            return inner[index]
        }

        override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
            DeadlineCharSequence(inner.subSequence(startIndex, endIndex), deadlineNanos)

        override fun toString(): String = inner.toString()
    }
}
