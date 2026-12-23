package com.vivek.pokidex.domain.usecase

import com.vivek.pokidex.domain.model.TypeMatchups
import com.vivek.pokidex.domain.model.combineMatchups
import com.vivek.pokidex.domain.repository.PokemonRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

class GetTypeMatchupsUseCase @Inject constructor(private val repository: PokemonRepository) {

    suspend operator fun invoke(typeNames: List<String>): TypeMatchups = coroutineScope {
        val relations = typeNames.map { name -> async { repository.getType(name).damageRelations } }.awaitAll()
        combineMatchups(relations)
    }
}
