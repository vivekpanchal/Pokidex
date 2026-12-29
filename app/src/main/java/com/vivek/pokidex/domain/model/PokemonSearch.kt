package com.vivek.pokidex.domain.model

import com.vivek.pokidex.data.remote.models.PokemonItem

/**
 * Dex-number queries ("25", "#025") put id matches first. Name queries are trimmed and
 * case-insensitive, treat hyphen and space alike, rank exact/prefix before contains, and keep dex order.
 */
fun searchPokemon(all: List<PokemonItem>, query: String): List<PokemonItem> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return emptyList()

    val number = trimmed.removePrefix("#")
    val idMatches = if (number.isNotEmpty() && number.all { it.isDigit() }) {
        val id = number.trimStart('0').ifEmpty { "0" }
        all.filter { it.id == id }
    } else {
        emptyList()
    }

    val needle = normaliseName(trimmed)
    val (prefix, contains) = all
        .filter { normaliseName(it.name).contains(needle) }
        .partition { normaliseName(it.name).startsWith(needle) }
    return (idMatches + prefix + contains).distinct()
}

private fun normaliseName(name: String) = name.lowercase().replace('-', ' ')
