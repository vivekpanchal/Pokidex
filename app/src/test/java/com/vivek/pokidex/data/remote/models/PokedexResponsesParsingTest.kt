package com.vivek.pokidex.data.remote.models

import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PokedexResponsesParsingTest {

    private val moshi = Moshi.Builder().build()

    private fun <T> parse(type: Class<T>, json: String): T = checkNotNull(moshi.adapter(type).fromJson(json))

    @Test
    fun `species parses English and Japanese entries, genera and chain url`() {
        val species = parse(
            SpeciesResponse::class.java,
            """
            {
              "id": 1,
              "name": "bulbasaur",
              "flavor_text_entries": [
                {
                  "flavor_text": "A strange seed was\nplanted on its back.",
                  "language": {"name": "en", "url": "https://pokeapi.co/api/v2/language/9/"},
                  "version": {"name": "red", "url": "https://pokeapi.co/api/v2/version/1/"}
                },
                {
                  "flavor_text": "Japanese text",
                  "language": {"name": "ja", "url": "https://pokeapi.co/api/v2/language/1/"},
                  "version": {"name": "red", "url": "https://pokeapi.co/api/v2/version/1/"}
                }
              ],
              "genera": [
                {"genus": "Seed Pokemon", "language": {"name": "en", "url": "https://pokeapi.co/api/v2/language/9/"}},
                {"genus": "Tane Pokemon", "language": {"name": "ja", "url": "https://pokeapi.co/api/v2/language/1/"}}
              ],
              "evolution_chain": {"url": "https://pokeapi.co/api/v2/evolution-chain/1/"}
            }
            """,
        )

        assertEquals(listOf("en", "ja"), species.flavorTextEntries.map { it.language.name })
        assertEquals("A strange seed was\nplanted on its back.", species.flavorTextEntries.first().flavorText)
        assertEquals(listOf("Seed Pokemon", "Tane Pokemon"), species.genera.map { it.genus })
        assertEquals(listOf("en", "ja"), species.genera.map { it.language.name })
        assertEquals("https://pokeapi.co/api/v2/evolution-chain/1/", species.evolutionChain?.url)
    }

    @Test
    fun `evolution chain parses two branches with null and present detail fields`() {
        val response = parse(
            EvolutionChainResponse::class.java,
            """
            {
              "id": 135,
              "chain": {
                "is_baby": false,
                "species": {"name": "wurmple", "url": "https://pokeapi.co/api/v2/pokemon-species/265/"},
                "evolution_details": [],
                "evolves_to": [
                  {
                    "is_baby": false,
                    "species": {"name": "silcoon", "url": "https://pokeapi.co/api/v2/pokemon-species/266/"},
                    "evolution_details": [
                      {
                        "trigger": {"name": "level-up", "url": "https://pokeapi.co/api/v2/evolution-trigger/1/"},
                        "min_level": 7,
                        "item": null,
                        "held_item": null,
                        "known_move": null,
                        "location": null
                      }
                    ],
                    "evolves_to": []
                  },
                  {
                    "is_baby": false,
                    "species": {"name": "cascoon", "url": "https://pokeapi.co/api/v2/pokemon-species/268/"},
                    "evolution_details": [
                      {
                        "trigger": {"name": "use-item", "url": "https://pokeapi.co/api/v2/evolution-trigger/3/"},
                        "min_level": null,
                        "item": {"name": "moon-stone", "url": "https://pokeapi.co/api/v2/item/81/"},
                        "time_of_day": "night"
                      }
                    ],
                    "evolves_to": []
                  }
                ]
              }
            }
            """,
        )

        val root = response.chain
        assertEquals("wurmple", root.species.name)
        assertTrue(root.evolutionDetails.isEmpty())
        assertEquals(listOf("silcoon", "cascoon"), root.evolvesTo.map { it.species.name })

        val silcoon = root.evolvesTo[0].evolutionDetails.single()
        assertEquals("level-up", silcoon.trigger?.name)
        assertEquals(7, silcoon.minLevel)
        assertNull(silcoon.item)
        assertNull(silcoon.heldItem)
        assertNull(silcoon.knownMove)
        assertNull(silcoon.location)
        assertEquals("", silcoon.timeOfDay)
        assertTrue(root.evolvesTo[0].evolvesTo.isEmpty())

        val cascoon = root.evolvesTo[1].evolutionDetails.single()
        assertEquals("use-item", cascoon.trigger?.name)
        assertNull(cascoon.minLevel)
        assertEquals("moon-stone", cascoon.item?.name)
        assertEquals("night", cascoon.timeOfDay)
    }

    @Test
    fun `type parses damage relations`() {
        val type = parse(
            TypeResponse::class.java,
            """
            {
              "id": 5,
              "name": "ground",
              "damage_relations": {
                "double_damage_from": [
                  {"name": "water", "url": "https://pokeapi.co/api/v2/type/11/"},
                  {"name": "grass", "url": "https://pokeapi.co/api/v2/type/12/"},
                  {"name": "ice", "url": "https://pokeapi.co/api/v2/type/15/"}
                ],
                "half_damage_from": [
                  {"name": "poison", "url": "https://pokeapi.co/api/v2/type/4/"},
                  {"name": "rock", "url": "https://pokeapi.co/api/v2/type/6/"}
                ],
                "no_damage_from": [
                  {"name": "electric", "url": "https://pokeapi.co/api/v2/type/13/"}
                ],
                "double_damage_to": [],
                "half_damage_to": [],
                "no_damage_to": []
              }
            }
            """,
        )

        assertEquals("ground", type.name)
        val relations = type.damageRelations
        assertEquals(listOf("water", "grass", "ice"), relations.doubleDamageFrom.map { it.name })
        assertEquals(listOf("poison", "rock"), relations.halfDamageFrom.map { it.name })
        assertEquals(listOf("electric"), relations.noDamageFrom.map { it.name })
    }
}
