package com.vivek.pokidex.data.remote.models

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SpeciesResponse(
    val id: Int,
    val name: String,
    @Json(name = "flavor_text_entries")
    val flavorTextEntries: List<FlavorTextEntry> = emptyList(),
    val genera: List<Genus> = emptyList(),
    @Json(name = "evolution_chain")
    val evolutionChain: ApiResource? = null,
)

@JsonClass(generateAdapter = true)
data class FlavorTextEntry(
    @Json(name = "flavor_text")
    val flavorText: String,
    val language: NamedResource,
    val version: NamedResource? = null,
)

@JsonClass(generateAdapter = true)
data class Genus(
    val genus: String,
    val language: NamedResource,
)

@JsonClass(generateAdapter = true)
data class ApiResource(
    val url: String,
)

@JsonClass(generateAdapter = true)
data class EvolutionChainResponse(
    val id: Int,
    val chain: ChainLink,
)

@JsonClass(generateAdapter = true)
data class ChainLink(
    @Json(name = "is_baby")
    val isBaby: Boolean = false,
    val species: NamedResource,
    @Json(name = "evolution_details")
    val evolutionDetails: List<EvolutionDetail> = emptyList(),
    @Json(name = "evolves_to")
    val evolvesTo: List<ChainLink> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class EvolutionDetail(
    val trigger: NamedResource? = null,
    @Json(name = "min_level")
    val minLevel: Int? = null,
    val item: NamedResource? = null,
    @Json(name = "held_item")
    val heldItem: NamedResource? = null,
    @Json(name = "known_move")
    val knownMove: NamedResource? = null,
    @Json(name = "known_move_type")
    val knownMoveType: NamedResource? = null,
    val location: NamedResource? = null,
    @Json(name = "trade_species")
    val tradeSpecies: NamedResource? = null,
    @Json(name = "min_happiness")
    val minHappiness: Int? = null,
    @Json(name = "min_affection")
    val minAffection: Int? = null,
    @Json(name = "time_of_day")
    val timeOfDay: String = "",
)

@JsonClass(generateAdapter = true)
data class TypeResponse(
    val id: Int,
    val name: String,
    @Json(name = "damage_relations")
    val damageRelations: DamageRelations,
)

@JsonClass(generateAdapter = true)
data class DamageRelations(
    @Json(name = "double_damage_from")
    val doubleDamageFrom: List<NamedResource> = emptyList(),
    @Json(name = "half_damage_from")
    val halfDamageFrom: List<NamedResource> = emptyList(),
    @Json(name = "no_damage_from")
    val noDamageFrom: List<NamedResource> = emptyList(),
    @Json(name = "double_damage_to")
    val doubleDamageTo: List<NamedResource> = emptyList(),
    @Json(name = "half_damage_to")
    val halfDamageTo: List<NamedResource> = emptyList(),
    @Json(name = "no_damage_to")
    val noDamageTo: List<NamedResource> = emptyList(),
)
