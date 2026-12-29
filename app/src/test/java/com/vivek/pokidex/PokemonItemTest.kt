package com.vivek.pokidex

import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.data.remote.models.artworkUrl
import com.vivek.pokidex.data.remote.models.spriteUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class PokemonItemTest {

    private val bulbasaur = PokemonItem("bulbasaur", "https://pokeapi.co/api/v2/pokemon/1/")

    @Test
    fun `id is parsed from the url`() {
        assertEquals("1", bulbasaur.id)
    }

    @Test
    fun `id is parsed when the url has no trailing slash`() {
        assertEquals("25", PokemonItem("pikachu", "https://pokeapi.co/api/v2/pokemon/25").id)
    }

    @Test
    fun `artworkUrl points at the official artwork for the id`() {
        assertEquals(
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/1.png",
            artworkUrl("1"),
        )
    }

    @Test
    fun `imageUrl is the official artwork url`() {
        assertEquals(artworkUrl(bulbasaur.id), bulbasaur.imageUrl)
        assertEquals(
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/1.png",
            bulbasaur.imageUrl,
        )
    }

    @Test
    fun `spriteUrl still builds the small sprite url`() {
        assertEquals(
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/1.png",
            spriteUrl("1"),
        )
    }
}
