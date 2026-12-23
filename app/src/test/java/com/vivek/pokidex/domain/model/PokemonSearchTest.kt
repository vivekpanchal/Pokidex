package com.vivek.pokidex.domain.model

import com.vivek.pokidex.data.remote.models.PokemonItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PokemonSearchTest {

    private fun pokemon(id: Int, name: String) = PokemonItem(name, "https://pokeapi.co/api/v2/pokemon/$id/")

    private val all = listOf(
        pokemon(1, "bulbasaur"),
        pokemon(16, "pidgey"),
        pokemon(25, "pikachu"),
        pokemon(26, "raichu"),
        pokemon(122, "mr-mime"),
        pokemon(172, "pichu"),
        pokemon(250, "ho-oh"),
        pokemon(327, "spinda"),
        pokemon(439, "mime-jr"),
    )

    private fun names(query: String) = searchPokemon(all, query).map { it.name }

    @Test
    fun `blank query gives an empty list`() {
        assertTrue(names("").isEmpty())
        assertTrue(names("   ").isEmpty())
    }

    @Test
    fun `dex number finds pikachu first with or without hash and leading zeros`() {
        listOf("25", "#025", "025").forEach { query ->
            assertEquals(query, "pikachu", names(query).firstOrNull())
        }
    }

    @Test
    fun `name match is case-insensitive and trimmed`() {
        assertEquals(listOf("pikachu"), names("PIKA "))
    }

    @Test
    fun `space and hyphen are treated alike`() {
        assertEquals(listOf("mr-mime"), names("mr mime"))
        assertEquals(listOf("ho-oh"), names("Ho Oh"))
    }

    @Test
    fun `prefix matches rank before contains matches and keep dex order`() {
        assertEquals(listOf("pidgey", "pikachu", "pichu", "spinda"), names("pi"))
        assertEquals(listOf("mime-jr", "mr-mime"), names("mime"))
    }

    @Test
    fun `non-matching query gives an empty list`() {
        assertTrue(names("zzz").isEmpty())
    }
}
