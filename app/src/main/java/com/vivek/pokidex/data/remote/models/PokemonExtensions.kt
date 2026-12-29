package com.vivek.pokidex.data.remote.models

import androidx.annotation.StringRes
import com.vivek.pokidex.R

/** "#001" for 1, "#1025" for 1025. */
fun formatDexNumber(id: Int): String = "#" + id.toString().padStart(3, '0')

/** PokeAPI height is in decimetres. */
fun heightMetres(decimetres: Int): Float = decimetres / 10f

/** PokeAPI weight is in hectograms. */
fun weightKg(hectograms: Int): Float = hectograms / 10f

/** "mr-mime" becomes "Mr Mime". */
fun displayName(apiName: String): String =
    apiName.split('-')
        .filter { it.isNotEmpty() }
        .joinToString(" ") { part -> part.replaceFirstChar { it.titlecase() } }

/** Label for one of the six base stats, or null so callers fall back to [displayName]. */
@StringRes
fun statLabelRes(statName: String): Int? = when (statName) {
    "hp" -> R.string.stat_hp
    "attack" -> R.string.stat_attack
    "defense" -> R.string.stat_defense
    "special-attack" -> R.string.stat_special_attack
    "special-defense" -> R.string.stat_special_defense
    "speed" -> R.string.stat_speed
    else -> null
}

fun List<TypeSlot>.sortedTypes(): List<TypeSlot> = sortedBy { it.slot }

/** Last path segment of a PokeAPI resource url, with or without a trailing slash. */
fun idFromUrl(url: String): String = url.trimEnd('/').substringAfterLast('/')
