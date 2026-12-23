package com.vivek.pokidex.domain.usecase

import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.domain.model.searchPokemon
import com.vivek.pokidex.domain.repository.PokemonRepository
import javax.inject.Inject

class SearchPokemonUseCase @Inject constructor(private val repository: PokemonRepository) {

    // A blank query skips the index fetch, because searchPokemon returns empty for it.
    suspend operator fun invoke(query: String): List<PokemonItem> =
        if (query.isBlank()) emptyList() else searchPokemon(repository.getAllPokemon(), query)
}
