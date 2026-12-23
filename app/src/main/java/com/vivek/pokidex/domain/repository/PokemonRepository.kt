package com.vivek.pokidex.domain.repository

import androidx.paging.PagingData
import com.vivek.pokidex.data.remote.models.EvolutionChainResponse
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.data.remote.models.SpeciesResponse
import com.vivek.pokidex.data.remote.models.TypeResponse
import kotlinx.coroutines.flow.Flow


interface PokemonRepository {
    fun fetchPokemonList(pageSize: Int): Flow<PagingData<PokemonItem>>
    suspend fun getPokemonDetail(id: String): PokemonDetailResponse
    suspend fun getPokemonSpecies(id: Int): SpeciesResponse
    suspend fun getEvolutionChain(id: Int): EvolutionChainResponse
    suspend fun getType(name: String): TypeResponse

    /** Every Pokemon name and url in dex order, fetched once per process. */
    suspend fun getAllPokemon(): List<PokemonItem>
}
