package com.vivek.pokidex.data.remote

import com.vivek.pokidex.data.remote.models.EvolutionChainResponse
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.PokemonResponse
import com.vivek.pokidex.data.remote.models.SpeciesResponse
import com.vivek.pokidex.data.remote.models.TypeResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query


interface ApiService {

    @GET(Endpoints.POKEMON)
    suspend fun getPokemonList(
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): PokemonResponse

    @GET("${Endpoints.POKEMON}/{id}")
    suspend fun getPokemonDetail(@Path("id") id: String): PokemonDetailResponse

    @GET("${Endpoints.POKEMON_SPECIES}/{id}")
    suspend fun getPokemonSpecies(@Path("id") id: Int): SpeciesResponse

    @GET("${Endpoints.EVOLUTION_CHAIN}/{id}")
    suspend fun getEvolutionChain(@Path("id") id: Int): EvolutionChainResponse

    @GET("${Endpoints.TYPE}/{name}")
    suspend fun getType(@Path("name") name: String): TypeResponse
}
