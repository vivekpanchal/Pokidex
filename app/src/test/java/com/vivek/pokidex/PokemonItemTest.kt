package com.vivek.pokidex

import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.data.remote.models.spriteUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    fun `imageUrl ends with the sprite path for the id`() {
        assertTrue(bulbasaur.imageUrl, bulbasaur.imageUrl.endsWith("/pokemon/1.png"))
    }

    @Test
    fun `imageUrl is built by spriteUrl`() {
        assertEquals(spriteUrl(bulbasaur.id), bulbasaur.imageUrl)
    }

    @Test
    fun `imageUrl is unchanged from the previous list screen url`() {
        assertEquals(
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/1.png",
            bulbasaur.imageUrl
        )
    }
}
