package com.vivek.pokidex.domain.model

import com.squareup.moshi.Moshi
import com.vivek.pokidex.data.remote.models.SpeciesResponse
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeciesInfoTest {

    private fun species(json: String): SpeciesResponse =
        checkNotNull(Moshi.Builder().build().adapter(SpeciesResponse::class.java).fromJson(json))

    private fun entry(text: String, language: String) =
        """{"flavor_text":"$text","language":{"name":"$language","url":"https://pokeapi.co/api/v2/language/$language/"},"version":{"name":"red","url":"https://pokeapi.co/api/v2/version/1/"}}"""

    private fun genus(text: String, language: String) =
        """{"genus":"$text","language":{"name":"$language","url":"https://pokeapi.co/api/v2/language/$language/"}}"""

    // JSON escapes (\n, \u000c, \u00ad) mirror how PokeAPI ships raw game text.
    private val info = species(
        """
        {
          "id": 1,
          "name": "bulbasaur",
          "flavor_text_entries": [
            ${entry("Older English entry.", "en")},
            ${entry("Japanese entry", "ja")},
            ${entry("A strange seed was\\nplanted on its\\u000cback at birth.\\u00adIt grows.", "en")},
            ${entry("Newer Japanese entry", "ja")}
          ],
          "genera": [
            ${genus("Tane Pokemon", "ja")},
            ${genus("Seed Pokemon", "en")}
          ],
          "evolution_chain": {"url": "https://pokeapi.co/api/v2/evolution-chain/1/"}
        }
        """,
    ).toSpeciesInfo()

    @Test
    fun `picks the last English flavor text with line breaks and soft hyphens as spaces`() {
        assertEquals("A strange seed was planted on its back at birth. It grows.", info.flavorText)
    }

    @Test
    fun `picks the English genus`() {
        assertEquals("Seed Pokemon", info.genus)
    }

    @Test
    fun `parses the evolution chain id from its url`() {
        assertEquals(1, info.evolutionChainId)
    }
}
