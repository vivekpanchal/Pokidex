package com.vivek.pokidex.presentation.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class StatBarTest {

    @Test
    fun `fraction is value over 255`() {
        assertEquals(45f / 255f, statFraction(45), 0.0001f)
    }

    @Test
    fun `zero gives zero`() {
        assertEquals(0f, statFraction(0), 0f)
    }

    @Test
    fun `above max clamps to one`() {
        assertEquals(1f, statFraction(300), 0f)
    }

    @Test
    fun `negative clamps to zero`() {
        assertEquals(0f, statFraction(-5), 0f)
    }

    @Test
    fun `custom max is honoured`() {
        assertEquals(0.5f, statFraction(50, max = 100), 0.0001f)
    }
}
