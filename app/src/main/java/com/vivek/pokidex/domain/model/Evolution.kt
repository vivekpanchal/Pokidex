package com.vivek.pokidex.domain.model

import com.vivek.pokidex.data.remote.models.ChainLink
import com.vivek.pokidex.data.remote.models.EvolutionDetail
import com.vivek.pokidex.data.remote.models.idFromUrl

data class EvolutionNode(
    val id: Int,
    val name: String,
    val methods: List<EvolutionMethod>,
    val children: List<EvolutionNode>,
) {
    fun contains(id: Int): Boolean = this.id == id || children.any { it.contains(id) }
}

sealed class EvolutionMethod {
    abstract val timeOfDay: String?

    data class Level(val min: Int, override val timeOfDay: String? = null) : EvolutionMethod()
    data class UseItem(val item: String, override val timeOfDay: String? = null) : EvolutionMethod()
    data class Trade(
        val heldItem: String? = null,
        val forSpecies: String? = null,
        override val timeOfDay: String? = null,
    ) : EvolutionMethod()
    data class Friendship(override val timeOfDay: String? = null) : EvolutionMethod()
    data class Affection(override val timeOfDay: String? = null) : EvolutionMethod()
    data class KnowsMove(val move: String, override val timeOfDay: String? = null) : EvolutionMethod()
    data class KnowsMoveType(val type: String, override val timeOfDay: String? = null) : EvolutionMethod()
    data class AtLocation(val location: String, override val timeOfDay: String? = null) : EvolutionMethod()
    data class LevelUp(override val timeOfDay: String? = null) : EvolutionMethod()
    data class Other(val trigger: String, override val timeOfDay: String? = null) : EvolutionMethod()
}

fun ChainLink.toEvolutionNode(): EvolutionNode = EvolutionNode(
    id = idFromUrl(species.url).toInt(),
    name = species.name,
    methods = evolutionDetails.map { it.toEvolutionMethod() }.distinct(),
    children = evolvesTo.map { it.toEvolutionNode() },
)

private fun EvolutionDetail.toEvolutionMethod(): EvolutionMethod {
    val time = timeOfDay.ifBlank { null }
    val triggerName = trigger?.name.orEmpty()
    return when (triggerName) {
        "level-up" -> when {
            minLevel != null -> EvolutionMethod.Level(minLevel, time)
            knownMove != null -> EvolutionMethod.KnowsMove(knownMove.name, time)
            knownMoveType != null -> EvolutionMethod.KnowsMoveType(knownMoveType.name, time)
            location != null -> EvolutionMethod.AtLocation(location.name, time)
            minHappiness != null -> EvolutionMethod.Friendship(time)
            minAffection != null -> EvolutionMethod.Affection(time)
            else -> EvolutionMethod.LevelUp(time)
        }
        "use-item" -> item?.let { EvolutionMethod.UseItem(it.name, time) } ?: EvolutionMethod.Other(triggerName, time)
        "trade" -> EvolutionMethod.Trade(heldItem?.name, tradeSpecies?.name, time)
        else -> EvolutionMethod.Other(triggerName, time)
    }
}
