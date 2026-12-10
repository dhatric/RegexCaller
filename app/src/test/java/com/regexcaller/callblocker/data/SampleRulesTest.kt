package com.regexcaller.callblocker.data

import com.regexcaller.callblocker.data.db.SampleRules
import com.regexcaller.callblocker.data.model.BlockAction
import com.regexcaller.callblocker.engine.PatternMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleRulesTest {

    @Test
    fun `there are one to three samples, all disabled`() {
        assertTrue(SampleRules.rules.size in 1..3)
        SampleRules.rules.forEach { assertFalse(it.label, it.isEnabled) }
    }

    @Test
    fun `every sample is a valid rule`() {
        SampleRules.rules.forEach { rule ->
            assertNull(rule.label, PatternMatcher.validatePattern(rule.pattern, rule.isRegex))
            assertTrue(rule.label, BlockAction.isValid(rule.action))
        }
    }

    @Test
    fun `samples behave as their names say once enabled`() {
        val enabled = SampleRules.rules.map { it.copy(isEnabled = true) }
        assertEquals(BlockAction.BLOCK, PatternMatcher.findMatchingRule("+911401234567", enabled)?.action)
        assertEquals(BlockAction.SILENCE, PatternMatcher.findMatchingRule("9876500000", enabled)?.action)
        assertEquals(BlockAction.ALLOW, PatternMatcher.findMatchingRule("18001234567", enabled)?.action)
        assertNull(PatternMatcher.findMatchingRule("9876543210", enabled))
    }

    @Test
    fun `disabled samples never match`() {
        assertNull(PatternMatcher.findMatchingRule("+911401234567", SampleRules.rules))
    }
}
