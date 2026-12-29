package com.vivek.pokidex.data.repository

import com.squareup.moshi.Moshi
import com.vivek.pokidex.data.remote.ApiService
import com.vivek.pokidex.data.remote.models.EvolutionChainResponse
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.data.remote.models.PokemonResponse
import com.vivek.pokidex.data.remote.models.SpeciesResponse
import com.vivek.pokidex.data.remote.models.TypeResponse
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class PokemonRepositoryImlTest {

    private val moshi = Moshi.Builder().build()

    private val items = listOf(
        PokemonItem("bulbasaur", "https://pokeapi.co/api/v2/pokemon/1/"),
        PokemonItem("ivysaur", "https://pokeapi.co/api/v2/pokemon/2/"),
    )

    private val species = checkNotNull(
        moshi.adapter(SpeciesResponse::class.java).fromJson(
            """{"id":25,"name":"pikachu","flavor_text_entries":[],"genera":[],"evolution_chain":{"url":"https://pokeapi.co/api/v2/evolution-chain/10/"}}""",
        ),
    )

    private val chain = checkNotNull(
        moshi.adapter(EvolutionChainResponse::class.java).fromJson(
            """{"id":67,"chain":{"is_baby":false,"species":{"name":"eevee","url":"https://pokeapi.co/api/v2/pokemon-species/133/"},"evolution_details":[],"evolves_to":[]}}""",
        ),
    )

    private val type = checkNotNull(
        moshi.adapter(TypeResponse::class.java).fromJson(
            """{"id":12,"name":"grass","damage_relations":{"double_damage_from":[],"half_damage_from":[],"no_damage_from":[],"double_damage_to":[],"half_damage_to":[],"no_damage_to":[]}}""",
        ),
    )

    private inner class FakeApiService(
        private val list: suspend () -> PokemonResponse = { PokemonResponse(items.size, items) },
    ) : ApiService {
        val listRequests = mutableListOf<Pair<Int, Int>>()
        val speciesIds = mutableListOf<Int>()
        val chainIds = mutableListOf<Int>()
        val typeNames = mutableListOf<String>()

        override suspend fun getPokemonList(limit: Int, offset: Int): PokemonResponse {
            listRequests += limit to offset
            return list()
        }

        override suspend fun getPokemonDetail(id: String): PokemonDetailResponse = error("not used")

        override suspend fun getPokemonSpecies(id: Int): SpeciesResponse {
            speciesIds += id
            return species
        }

        override suspend fun getEvolutionChain(id: Int): EvolutionChainResponse {
            chainIds += id
            return chain
        }

        override suspend fun getType(name: String): TypeResponse {
            typeNames += name
            return type
        }
    }

    @Test
    fun `getAllPokemon fetches the full index once across two calls`() = runTest {
        val api = FakeApiService()
        val repository = PokemonRepositoryIml(api)

        assertEquals(items, repository.getAllPokemon())
        assertEquals(items, repository.getAllPokemon())
        assertEquals(listOf(100000 to 0), api.listRequests)
    }

    @Test
    fun `concurrent getAllPokemon calls share one fetch`() = runTest {
        val api = FakeApiService(
            list = {
                delay(100)
                PokemonResponse(items.size, items)
            },
        )
        val repository = PokemonRepositoryIml(api)

        val results = List(2) { async { repository.getAllPokemon() } }.awaitAll()

        assertEquals(listOf(items, items), results)
        assertEquals(1, api.listRequests.size)
    }

    @Test
    fun `a failed fetch is not cached and the next call retries`() = runTest {
        var calls = 0
        val api = FakeApiService(
            list = {
                if (calls++ == 0) throw IOException("offline")
                PokemonResponse(items.size, items)
            },
        )
        val repository = PokemonRepositoryIml(api)

        val error = runCatching { repository.getAllPokemon() }.exceptionOrNull()

        assertTrue(error is IOException)
        assertEquals(items, repository.getAllPokemon())
        assertEquals(2, api.listRequests.size)
    }

    @Test
    fun `species, evolution chain and type pass the requested ids to the api`() = runTest {
        val api = FakeApiService()
        val repository = PokemonRepositoryIml(api)

        assertSame(species, repository.getPokemonSpecies(25))
        assertSame(chain, repository.getEvolutionChain(67))
        assertSame(type, repository.getType("grass"))
        assertEquals(listOf(25), api.speciesIds)
        assertEquals(listOf(67), api.chainIds)
        assertEquals(listOf("grass"), api.typeNames)
        assertTrue(api.listRequests.isEmpty())
    }
}
