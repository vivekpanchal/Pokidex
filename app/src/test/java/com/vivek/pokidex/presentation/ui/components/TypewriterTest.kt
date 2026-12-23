package com.vivek.pokidex.presentation.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypewriterTest {

    private val cap = 1200L

    @Test
    fun `nothing is typed at elapsed 0`() {
        assertEquals(0, typedLength(textLength = 10, elapsedMs = 0L, maxDurationMs = cap))
    }

    @Test
    fun `part of the text is typed mid-way`() {
        val mid = typedLength(textLength = 10, elapsedMs = cap / 2, maxDurationMs = cap)
        assertTrue("mid was $mid", mid in 1..9)
    }

    @Test
    fun `typed length never decreases`() {
        var previous = 0
        for (elapsed in 0L..cap step 50L) {
            val now = typedLength(textLength = 40, elapsedMs = elapsed, maxDurationMs = cap)
            assertTrue("went back at $elapsed ms", now >= previous)
            previous = now
        }
    }

    @Test
    fun `full text is typed at the end`() {
        assertEquals(10, typedLength(textLength = 10, elapsedMs = cap, maxDurationMs = cap))
    }

    @Test
    fun `long text still finishes within the cap and never overshoots`() {
        assertEquals(500, typedLength(textLength = 500, elapsedMs = cap, maxDurationMs = cap))
        assertEquals(500, typedLength(textLength = 500, elapsedMs = cap * 5, maxDurationMs = cap))
    }

    @Test
    fun `empty text is always 0`() {
        assertEquals(0, typedLength(textLength = 0, elapsedMs = 0L, maxDurationMs = cap))
        assertEquals(0, typedLength(textLength = 0, elapsedMs = cap, maxDurationMs = cap))
    }
}
