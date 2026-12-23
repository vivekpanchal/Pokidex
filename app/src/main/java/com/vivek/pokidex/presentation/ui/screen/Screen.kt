package com.vivek.pokidex.presentation.ui.screen

import android.net.Uri

sealed class Screen(val route: String) {
    data object PokemonList : Screen("pokemon_list")
    data object PokemonDetail : Screen("pokemon_detail/{pokemonId}/{name}") {
        fun createRoute(pokemonId: String, name: String) =
            "pokemon_detail/$pokemonId/${Uri.encode(name)}"
    }
}
