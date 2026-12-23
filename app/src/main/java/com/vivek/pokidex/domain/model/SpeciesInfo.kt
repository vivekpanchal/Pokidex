package com.vivek.pokidex.domain.model

import com.vivek.pokidex.data.remote.models.SpeciesResponse
import com.vivek.pokidex.data.remote.models.idFromUrl

private const val ENGLISH = "en"
private val WHITESPACE = Regex("\\s+")

data class SpeciesInfo(
    val flavorText: String,
    val genus: String,
    val evolutionChainId: Int?,
)

fun SpeciesResponse.toSpeciesInfo() = SpeciesInfo(
    flavorText = flavorTextEntries.lastOrNull { it.language.name == ENGLISH }?.flavorText?.let(::normaliseFlavorText).orEmpty(),
    genus = genera.firstOrNull { it.language.name == ENGLISH }?.genus.orEmpty(),
    evolutionChainId = evolutionChain?.url?.let { idFromUrl(it).toIntOrNull() },
)

// Game text uses line feeds, form feeds and soft hyphens as layout breaks.
private fun normaliseFlavorText(text: String): String =
    text.replace('\n', ' ')
        .replace('\u000c', ' ')
        .replace('\u00ad', ' ')
        .replace(WHITESPACE, " ")
        .trim()
