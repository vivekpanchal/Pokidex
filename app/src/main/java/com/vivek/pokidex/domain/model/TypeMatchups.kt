package com.vivek.pokidex.domain.model

import com.vivek.pokidex.data.remote.models.DamageRelations

/** Defensive multipliers per attacking type: weak > 1, resist in (0, 1), immune = 0. */
data class TypeMatchups(
    val weak: List<Pair<String, Float>>,
    val resist: List<Pair<String, Float>>,
    val immune: List<Pair<String, Float>>,
)

/** Multiplies each defending type's relations: double x2, half x0.5, none x0. */
fun combineMatchups(relations: List<DamageRelations>): TypeMatchups {
    val multipliers = linkedMapOf<String, Float>()
    fun apply(types: List<String>, factor: Float) = types.forEach { multipliers[it] = (multipliers[it] ?: 1f) * factor }
    relations.forEach { relation ->
        apply(relation.doubleDamageFrom.map { it.name }, 2f)
        apply(relation.halfDamageFrom.map { it.name }, 0.5f)
        apply(relation.noDamageFrom.map { it.name }, 0f)
    }
    val entries = multipliers.toList()
    return TypeMatchups(
        weak = entries.filter { it.second > 1f }.sortedByDescending { it.second },
        resist = entries.filter { it.second > 0f && it.second < 1f }.sortedBy { it.second },
        immune = entries.filter { it.second == 0f },
    )
}
