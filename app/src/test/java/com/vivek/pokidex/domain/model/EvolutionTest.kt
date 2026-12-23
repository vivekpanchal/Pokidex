package com.vivek.pokidex.domain.model

import com.squareup.moshi.Moshi
import com.vivek.pokidex.data.remote.models.ChainLink
import com.vivek.pokidex.data.remote.models.EvolutionChainResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EvolutionTest {

    private val adapter = Moshi.Builder().build().adapter(EvolutionChainResponse::class.java)

    private fun chain(root: String): ChainLink =
        checkNotNull(adapter.fromJson("""{"id":1,"chain":$root}""")).chain

    private fun ref(kind: String, name: String) =
        """{"name":"$name","url":"https://pokeapi.co/api/v2/$kind/$name/"}"""

    private fun field(key: String, value: String) = "\"$key\":$value"

    private fun detail(trigger: String, vararg fields: String) =
        """{"trigger":${ref("evolution-trigger", trigger)}${fields.joinToString("") { ",$it" }}}"""

    private fun link(
        name: String,
        id: Int,
        details: List<String> = emptyList(),
        children: List<String> = emptyList(),
    ): String {
        val species = """{"name":"$name","url":"https://pokeapi.co/api/v2/pokemon-species/$id/"}"""
        return """{"is_baby":false,"species":$species,"evolution_details":${details.joinToString(",", "[", "]")},"evolves_to":${children.joinToString(",", "[", "]")}}"""
    }

    private fun bulbasaur(): EvolutionNode {
        val venusaur = link("venusaur", 3, listOf(detail("level-up", field("min_level", "32"))))
        val ivysaur = link("ivysaur", 2, listOf(detail("level-up", field("min_level", "16"))), listOf(venusaur))
        return chain(link("bulbasaur", 1, children = listOf(ivysaur))).toEvolutionNode()
    }

    @Test
    fun `bulbasaur chain maps to three linear nodes with level methods`() {
        val root = bulbasaur()

        assertEquals(1, root.id)
        assertEquals("bulbasaur", root.name)
        assertTrue(root.methods.isEmpty())

        val ivysaur = root.children.single()
        assertEquals(2, ivysaur.id)
        assertEquals("ivysaur", ivysaur.name)
        val level16 = ivysaur.methods.single() as EvolutionMethod.Level
        assertEquals(16, level16.min)
        assertNull(level16.timeOfDay)

        val venusaur = ivysaur.children.single()
        assertEquals(3, venusaur.id)
        assertEquals("venusaur", venusaur.name)
        assertEquals(32, (venusaur.methods.single() as EvolutionMethod.Level).min)
        assertTrue(venusaur.children.isEmpty())
    }

    @Test
    fun `contains finds ids anywhere in the tree`() {
        val root = bulbasaur()

        assertTrue(root.contains(1))
        assertTrue(root.contains(3))
        assertFalse(root.contains(25))
    }

    @Test
    fun `eevee maps to a root with eight branches and their methods`() {
        val children = listOf(
            link("vaporeon", 134, listOf(detail("use-item", field("item", ref("item", "water-stone"))))),
            link("jolteon", 135, listOf(detail("use-item", field("item", ref("item", "thunder-stone"))))),
            link("flareon", 136, listOf(detail("use-item", field("item", ref("item", "fire-stone"))))),
            link("espeon", 196, listOf(detail("level-up", field("min_happiness", "160"), field("time_of_day", "\"day\"")))),
            link("umbreon", 197, listOf(detail("level-up", field("min_happiness", "160"), field("time_of_day", "\"night\"")))),
            link("leafeon", 470, listOf(detail("level-up", field("location", ref("location", "eterna-forest"))))),
            link("glaceon", 471, listOf(detail("level-up", field("location", ref("location", "sinnoh-route-217"))))),
            link("sylveon", 700, listOf(detail("level-up", field("known_move_type", ref("type", "fairy"))))),
        )
        val root = chain(link("eevee", 133, children = children)).toEvolutionNode()

        assertEquals(133, root.id)
        assertEquals(listOf(134, 135, 136, 196, 197, 470, 471, 700), root.children.map { it.id })

        fun method(name: String) = root.children.single { it.name == name }.methods.single()
        assertEquals("water-stone", (method("vaporeon") as EvolutionMethod.UseItem).item)
        assertEquals("day", (method("espeon") as EvolutionMethod.Friendship).timeOfDay)
        assertEquals("night", (method("umbreon") as EvolutionMethod.Friendship).timeOfDay)
        assertEquals("eterna-forest", (method("leafeon") as EvolutionMethod.AtLocation).location)
        assertEquals("fairy", (method("sylveon") as EvolutionMethod.KnowsMoveType).type)
    }

    @Test
    fun `trade maps held item and trade species`() {
        val steelix = link("steelix", 208, listOf(detail("trade", field("held_item", ref("item", "metal-coat")))))
        val onix = chain(link("onix", 95, children = listOf(steelix))).toEvolutionNode()

        val metalCoat = onix.children.single().methods.single() as EvolutionMethod.Trade
        assertEquals("metal-coat", metalCoat.heldItem)
        assertNull(metalCoat.forSpecies)

        val escavalier = link("escavalier", 589, listOf(detail("trade", field("trade_species", ref("pokemon-species", "shelmet")))))
        val karrablast = chain(link("karrablast", 588, children = listOf(escavalier))).toEvolutionNode()

        val forShelmet = karrablast.children.single().methods.single() as EvolutionMethod.Trade
        assertNull(forShelmet.heldItem)
        assertEquals("shelmet", forShelmet.forSpecies)
    }

    @Test
    fun `unknown trigger maps to other`() {
        val shedinja = link("shedinja", 292, listOf(detail("shed")))
        val nincada = chain(link("nincada", 290, children = listOf(shedinja))).toEvolutionNode()

        assertEquals("shed", (nincada.children.single().methods.single() as EvolutionMethod.Other).trigger)
    }
}
