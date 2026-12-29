package com.vivek.pokidex.presentation.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class PokemonTypeTest {

    private val namedTypes = setOf(
        "NORMAL", "FIRE", "WATER", "ELECTRIC", "GRASS", "ICE",
        "FIGHTING", "POISON", "GROUND", "FLYING", "PSYCHIC", "BUG",
        "ROCK", "GHOST", "DRAGON", "DARK", "STEEL", "FAIRY",
    )

    @Test
    fun `enum has exactly 18 named types plus UNKNOWN`() {
        assertEquals(19, PokemonType.entries.size)
        assertEquals(namedTypes + "UNKNOWN", PokemonType.entries.map { it.name }.toSet())
    }

    @Test
    fun `fromApiName maps every lowercase api name`() {
        namedTypes.forEach { name ->
            assertEquals(PokemonType.valueOf(name), PokemonType.fromApiName(name.lowercase()))
        }
    }

    @Test
    fun `fromApiName is case-insensitive`() {
        assertEquals(PokemonType.FIRE, PokemonType.fromApiName("FIRE"))
        assertEquals(PokemonType.FIRE, PokemonType.fromApiName("Fire"))
        assertEquals(PokemonType.PSYCHIC, PokemonType.fromApiName("pSyChIc"))
    }

    @Test
    fun `fromApiName falls back to UNKNOWN`() {
        assertEquals(PokemonType.UNKNOWN, PokemonType.fromApiName("shadow"))
        assertEquals(PokemonType.UNKNOWN, PokemonType.fromApiName(""))
        assertEquals(PokemonType.UNKNOWN, PokemonType.fromApiName("unknown"))
    }
}
