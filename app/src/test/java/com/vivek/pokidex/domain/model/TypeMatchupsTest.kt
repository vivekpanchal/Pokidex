package com.vivek.pokidex.domain.model

import com.squareup.moshi.Moshi
import com.vivek.pokidex.data.remote.models.DamageRelations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypeMatchupsTest {

    private val adapter = Moshi.Builder().build().adapter(DamageRelations::class.java)

    private fun relations(
        double: List<String> = emptyList(),
        half: List<String> = emptyList(),
        none: List<String> = emptyList(),
    ): DamageRelations {
        fun refs(names: List<String>) =
            names.joinToString(",", "[", "]") { """{"name":"$it","url":"https://pokeapi.co/api/v2/type/$it/"}""" }
        val json = """{"double_damage_from":${refs(double)},"half_damage_from":${refs(half)},"no_damage_from":${refs(none)},"double_damage_to":[],"half_damage_to":[],"no_damage_to":[]}"""
        return checkNotNull(adapter.fromJson(json))
    }

    private val grass = relations(
        double = listOf("fire", "ice", "flying", "bug"),
        half = listOf("water", "electric", "grass", "ground"),
    )
    private val poison = relations(
        double = listOf("ground", "psychic"),
        half = listOf("fighting", "poison", "bug", "grass", "fairy"),
    )
    private val ground = relations(
        double = listOf("water", "grass", "ice"),
        half = listOf("poison", "rock"),
        none = listOf("electric"),
    )
    private val flying = relations(
        double = listOf("electric", "ice", "rock"),
        half = listOf("grass", "fighting", "bug"),
        none = listOf("ground"),
    )

    private fun assertMultipliers(expected: Map<String, Float>, actual: List<Pair<String, Float>>) {
        assertEquals("duplicate types in $actual", actual.size, actual.map { it.first }.toSet().size)
        val byType = actual.toMap()
        assertEquals(expected.keys, byType.keys)
        expected.forEach { (type, multiplier) -> assertEquals(type, multiplier, byType.getValue(type), 0.0001f) }
    }

    @Test
    fun `grass and poison are weak to four types and quarter grass damage`() {
        val matchups = combineMatchups(listOf(grass, poison))

        assertMultipliers(mapOf("fire" to 2f, "ice" to 2f, "flying" to 2f, "psychic" to 2f), matchups.weak)
        assertMultipliers(
            mapOf(
                "grass" to 0.25f,
                "water" to 0.5f,
                "electric" to 0.5f,
                "fighting" to 0.5f,
                "poison" to 0.5f,
                "fairy" to 0.5f,
            ),
            matchups.resist,
        )
        assertTrue(matchups.immune.isEmpty())
    }

    @Test
    fun `ground and flying are immune to electric and ground and take 4x from ice`() {
        val matchups = combineMatchups(listOf(ground, flying))

        assertMultipliers(mapOf("electric" to 0f, "ground" to 0f), matchups.immune)
        assertMultipliers(mapOf("ice" to 4f, "water" to 2f), matchups.weak)
        assertMultipliers(mapOf("poison" to 0.5f, "fighting" to 0.5f, "bug" to 0.5f), matchups.resist)
    }

    @Test
    fun `a single type matches its own relations`() {
        val fire = relations(
            double = listOf("water", "ground", "rock"),
            half = listOf("fire", "grass", "ice", "bug", "steel", "fairy"),
        )

        val matchups = combineMatchups(listOf(fire))

        assertMultipliers(mapOf("water" to 2f, "ground" to 2f, "rock" to 2f), matchups.weak)
        assertMultipliers(
            listOf("fire", "grass", "ice", "bug", "steel", "fairy").associateWith { 0.5f },
            matchups.resist,
        )
        assertTrue(matchups.immune.isEmpty())
    }

    @Test
    fun `a no-damage relation cancels a 2x weakness to 0`() {
        val normal = relations(double = listOf("fighting"), none = listOf("ghost"))
        val ghost = relations(
            double = listOf("ghost", "dark"),
            half = listOf("poison", "bug"),
            none = listOf("normal", "fighting"),
        )

        val matchups = combineMatchups(listOf(normal, ghost))

        assertMultipliers(mapOf("normal" to 0f, "fighting" to 0f, "ghost" to 0f), matchups.immune)
        assertMultipliers(mapOf("dark" to 2f), matchups.weak)
        assertMultipliers(mapOf("poison" to 0.5f, "bug" to 0.5f), matchups.resist)
    }
}
