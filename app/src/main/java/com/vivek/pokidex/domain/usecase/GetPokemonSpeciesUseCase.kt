package com.vivek.pokidex.domain.usecase

import com.vivek.pokidex.domain.model.SpeciesInfo
import com.vivek.pokidex.domain.model.toSpeciesInfo
import com.vivek.pokidex.domain.repository.PokemonRepository
import javax.inject.Inject

class GetPokemonSpeciesUseCase @Inject constructor(private val repository: PokemonRepository) {

    suspend operator fun invoke(speciesId: Int): SpeciesInfo =
        repository.getPokemonSpecies(speciesId).toSpeciesInfo()
}
