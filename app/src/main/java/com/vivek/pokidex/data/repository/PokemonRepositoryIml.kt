package com.vivek.pokidex.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.vivek.pokidex.data.remote.ApiService
import com.vivek.pokidex.data.remote.PokemonPagingSource
import com.vivek.pokidex.data.remote.models.EvolutionChainResponse
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.data.remote.models.SpeciesResponse
import com.vivek.pokidex.data.remote.models.TypeResponse
import com.vivek.pokidex.domain.repository.PokemonRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

// Larger than the PokeAPI count, so one request returns the whole name index.
private const val ALL_POKEMON_LIMIT = 100000

@Singleton
class PokemonRepositoryIml @Inject constructor(
    private val apiService: ApiService,
) : PokemonRepository {

    private val allPokemonMutex = Mutex()

    @Volatile
    private var allPokemon: List<PokemonItem>? = null

    override fun fetchPokemonList(pageSize: Int): Flow<PagingData<PokemonItem>> {
        return Pager(
            config = PagingConfig(
                pageSize = pageSize,
                enablePlaceholders = false
            ),
            pagingSourceFactory = { PokemonPagingSource(apiService) }
        ).flow
    }

    override suspend fun getPokemonDetail(id: String): PokemonDetailResponse =
        apiService.getPokemonDetail(id)

    override suspend fun getPokemonSpecies(id: Int): SpeciesResponse = apiService.getPokemonSpecies(id)

    override suspend fun getEvolutionChain(id: Int): EvolutionChainResponse = apiService.getEvolutionChain(id)

    override suspend fun getType(name: String): TypeResponse = apiService.getType(name)

    // A failure throws out of withLock without caching, so the next call retries.
    override suspend fun getAllPokemon(): List<PokemonItem> =
        allPokemon ?: allPokemonMutex.withLock {
            allPokemon ?: apiService.getPokemonList(ALL_POKEMON_LIMIT, 0).results.also { allPokemon = it }
        }
}
