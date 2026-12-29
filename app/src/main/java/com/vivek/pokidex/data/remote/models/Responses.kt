package com.vivek.pokidex.data.remote.models

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

private const val SPRITE_BASE_URL =
    "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon"
private const val ARTWORK_BASE_URL = "$SPRITE_BASE_URL/other/official-artwork"

fun spriteUrl(id: String): String = "$SPRITE_BASE_URL/$id.png"

fun artworkUrl(id: String): String = "$ARTWORK_BASE_URL/$id.png"

@JsonClass(generateAdapter = true)
data class PokemonResponse(
    @Json(name = "count")
    val count: Int,
    @Json(name = "results")
    val results: List<PokemonItem>
)

@JsonClass(generateAdapter = true)
data class PokemonItem(
    @Json(name = "name")
    val name: String,
    @Json(name = "url")
    val url: String
) {
    // Getters (no backing field) so Moshi ignores them.
    val id: String get() = idFromUrl(url)
    val imageUrl: String get() = artworkUrl(id)
}

@JsonClass(generateAdapter = true)
data class PokemonDetailResponse(
    val id: Int,
    val name: String,
    val height: Int,
    val weight: Int,
    val types: List<TypeSlot>,
    val stats: List<StatSlot>,
    val abilities: List<AbilitySlot> = emptyList(),
    val species: NamedResource? = null,
)

@JsonClass(generateAdapter = true)
data class TypeSlot(
    val slot: Int,
    val type: NamedResource
)

@JsonClass(generateAdapter = true)
data class StatSlot(
    @Json(name = "base_stat")
    val baseStat: Int,
    val stat: NamedResource
)

@JsonClass(generateAdapter = true)
data class AbilitySlot(
    val ability: NamedResource,
    @Json(name = "is_hidden")
    val isHidden: Boolean
)

@JsonClass(generateAdapter = true)
data class NamedResource(
    val name: String,
    val url: String
)
