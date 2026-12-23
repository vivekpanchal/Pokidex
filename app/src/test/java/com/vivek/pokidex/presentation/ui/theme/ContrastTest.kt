package com.vivek.pokidex.presentation.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val AA = 4.5

class ContrastTest {

    private fun assertAa(label: String, foreground: Color, background: Color) {
        val ratio = contrastRatio(foreground, background).toDouble()
        assertTrue("$label contrast $ratio < $AA", ratio >= AA)
    }

    @Test
    fun `black on white is 21 and identical colours are 1`() {
        assertEquals(21.0, contrastRatio(Color.Black, Color.White).toDouble(), 0.01)
        assertEquals(1.0, contrastRatio(ShellRed, ShellRed).toDouble(), 0.01)
    }

    @Test
    fun `contrastRatio is symmetric`() {
        assertEquals(
            contrastRatio(OnShell, ShellRed).toDouble(),
            contrastRatio(ShellRed, OnShell).toDouble(),
            0.0001,
        )
    }

    @Test
    fun `every type chip meets AA`() {
        PokemonType.entries.forEach { type ->
            assertAa(type.name, type.onContainer, type.container)
        }
    }

    @Test
    fun `shell text meets AA on light and dark shell red`() {
        assertAa("OnShell/ShellRed", OnShell, ShellRed)
        assertAa("OnShell/ShellRedDark", OnShell, ShellRedDark)
    }

    @Test
    fun `light scheme text meets AA`() {
        assertAa("light onSurface/surface", LightColorScheme.onSurface, LightColorScheme.surface)
        assertAa("light onPrimary/primary", LightColorScheme.onPrimary, LightColorScheme.primary)
    }

    @Test
    fun `dark scheme text meets AA`() {
        assertAa("dark onSurface/surface", DarkColorScheme.onSurface, DarkColorScheme.surface)
        assertAa("dark onPrimary/primary", DarkColorScheme.onPrimary, DarkColorScheme.primary)
    }
}
