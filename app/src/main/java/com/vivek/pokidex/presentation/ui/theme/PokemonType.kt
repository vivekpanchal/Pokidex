package com.vivek.pokidex.presentation.ui.theme

import androidx.compose.ui.graphics.Color

// Each container/onContainer pair is >= 4.5:1, asserted in ContrastTest.
enum class PokemonType(val container: Color, val onContainer: Color) {
    NORMAL(Color(0xFF9099A1), Ink),
    FIRE(Color(0xFFFF9D55), Ink),
    WATER(Color(0xFF4D90D5), Ink),
    ELECTRIC(Color(0xFFF4D23C), Ink),
    GRASS(Color(0xFF63BC5A), Ink),
    ICE(Color(0xFF73CEC0), Ink),
    FIGHTING(Color(0xFFB5375A), Color.White),
    POISON(Color(0xFF8E4FB0), Color.White),
    GROUND(Color(0xFFD97845), Ink),
    FLYING(Color(0xFF8FA8DD), Ink),
    PSYCHIC(Color(0xFFFA7179), Ink),
    BUG(Color(0xFF90C12C), Ink),
    ROCK(Color(0xFFC7B78B), Ink),
    GHOST(Color(0xFF5269AC), Color.White),
    DRAGON(Color(0xFF0B6DC3), Color.White),
    DARK(Color(0xFF5A5366), Color.White),
    STEEL(Color(0xFF5A8EA2), Ink),
    FAIRY(Color(0xFFEC8FE6), Ink),
    UNKNOWN(Color(0xFF5F6670), Color.White),
    ;

    val displayName: String get() = name.lowercase().replaceFirstChar { it.uppercase() }

    companion object {
        fun fromApiName(name: String): PokemonType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: UNKNOWN
    }
}
