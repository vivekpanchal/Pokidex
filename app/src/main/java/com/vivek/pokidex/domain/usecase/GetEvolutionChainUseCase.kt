package com.vivek.pokidex.domain.usecase

import com.vivek.pokidex.domain.model.EvolutionNode
import com.vivek.pokidex.domain.model.toEvolutionNode
import com.vivek.pokidex.domain.repository.PokemonRepository
import javax.inject.Inject

class GetEvolutionChainUseCase @Inject constructor(private val repository: PokemonRepository) {

    suspend operator fun invoke(chainId: Int): EvolutionNode =
        repository.getEvolutionChain(chainId).chain.toEvolutionNode()
}
