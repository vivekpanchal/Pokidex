package com.vivek.pokidex.data.remote.models

import com.vivek.pokidex.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PokemonExtensionsTest {

    @Test
    fun `formatDexNumber pads to three digits`() {
        assertEquals("#001", formatDexNumber(1))
        assertEquals("#025", formatDexNumber(25))
        assertEquals("#151", formatDexNumber(151))
    }

    @Test
    fun `formatDexNumber keeps four digit ids`() {
        assertEquals("#1025", formatDexNumber(1025))
    }

    @Test
    fun `heightMetres converts decimetres`() {
        assertEquals(0.7, heightMetres(7).toDouble(), 1e-6)
        assertEquals(2.0, heightMetres(20).toDouble(), 1e-6)
    }

    @Test
    fun `weightKg converts hectograms`() {
        assertEquals(6.9, weightKg(69).toDouble(), 1e-6)
        assertEquals(100.0, weightKg(1000).toDouble(), 1e-6)
    }

    @Test
    fun `displayName turns hyphens into spaces and title cases`() {
        assertEquals("Mr Mime", displayName("mr-mime"))
        assertEquals("Bulbasaur", displayName("bulbasaur"))
        assertEquals("Special Attack", displayName("special-attack"))
    }

    @Test
    fun `statLabelRes maps all six stats`() {
        assertEquals(R.string.stat_hp, statLabelRes("hp"))
        assertEquals(R.string.stat_attack, statLabelRes("attack"))
        assertEquals(R.string.stat_defense, statLabelRes("defense"))
        assertEquals(R.string.stat_special_attack, statLabelRes("special-attack"))
        assertEquals(R.string.stat_special_defense, statLabelRes("special-defense"))
        assertEquals(R.string.stat_speed, statLabelRes("speed"))
    }

    @Test
    fun `statLabelRes returns null for unknown stats so callers use displayName`() {
        assertNull(statLabelRes("accuracy"))
        assertEquals("Accuracy", displayName("accuracy"))
    }

    @Test
    fun `sortedTypes orders by slot`() {
        val poison = TypeSlot(slot = 2, type = NamedResource(name = "poison", url = ""))
        val grass = TypeSlot(slot = 1, type = NamedResource(name = "grass", url = ""))
        assertEquals(listOf(grass, poison), listOf(poison, grass).sortedTypes())
    }

    @Test
    fun `idFromUrl works with and without trailing slash`() {
        assertEquals("1", idFromUrl("https://pokeapi.co/api/v2/pokemon-species/1/"))
        assertEquals("133", idFromUrl("https://pokeapi.co/api/v2/pokemon-species/133"))
    }
}
