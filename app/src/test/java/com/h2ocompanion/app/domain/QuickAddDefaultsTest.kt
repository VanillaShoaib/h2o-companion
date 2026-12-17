package com.h2ocompanion.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickAddDefaultsTest {
    @Test
    fun defaultsIncludeCupAndGlass() {
        val labels = QuickAddDefaults.OPTIONS.map { it.label }
        assertTrue("1 cup" in labels)
        assertTrue("1 glass" in labels)
        assertEquals(4, QuickAddDefaults.OPTIONS.size)
    }

    @Test
    fun sanitizeDropsInvalidOptionsAndKeepsOrder() {
        val sanitized = QuickAddDefaults.sanitize(
            listOf(
                QuickAddOption("  My bottle  ", 600),
                QuickAddOption("", 250),
                QuickAddOption("Too small", 1),
                QuickAddOption("Cup", 240),
            ),
        )

        assertEquals(
            listOf(
                QuickAddOption("My bottle", 600),
                QuickAddOption("Cup", 240),
            ),
            sanitized,
        )
    }

    @Test
    fun sanitizeFallsBackToDefaultsWhenEmpty() {
        assertEquals(
            QuickAddDefaults.OPTIONS,
            QuickAddDefaults.sanitize(listOf(QuickAddOption("", 250))),
        )
    }

    @Test
    fun sanitizeCapsOptionCount() {
        val options = (1..10).map { QuickAddOption("Option $it", 100 + it) }
        val sanitized = QuickAddDefaults.sanitize(options)
        assertEquals(QuickAddDefaults.MAX_OPTIONS, sanitized.size)
    }
}
