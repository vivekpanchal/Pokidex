package com.vivek.pokidex.presentation.viewModel

import androidx.paging.PagingData
import com.vivek.pokidex.data.remote.models.EvolutionChainResponse
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.data.remote.models.SpeciesResponse
import com.vivek.pokidex.data.remote.models.TypeResponse
import com.vivek.pokidex.domain.repository.PokemonRepository
import com.vivek.pokidex.domain.usecase.GetPokemonUseCase
import com.vivek.pokidex.domain.usecase.SearchPokemonUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PokemonViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val bulbasaur = pokemon("bulbasaur", 1)
    private val pikachu = pokemon("pikachu", 25)
    private val raichu = pokemon("raichu", 26)
    private val pecharunt = pokemon("pecharunt", 1025)

    // The full index includes ids far beyond the first page, as the real getAllPokemon does.
    private val index = listOf(bulbasaur, pikachu, raichu, pecharunt)

    private class FakeRepository(private val all: suspend (call: Int) -> List<PokemonItem>) : PokemonRepository {
        var indexCalls = 0
        override fun fetchPokemonList(pageSize: Int): Flow<PagingData<PokemonItem>> = emptyFlow()
        override suspend fun getPokemonDetail(id: String): PokemonDetailResponse = TODO()
        override suspend fun getPokemonSpecies(id: Int): SpeciesResponse = TODO()
        override suspend fun getEvolutionChain(id: Int): EvolutionChainResponse = TODO()
        override suspend fun getType(name: String): TypeResponse = TODO()
        override suspend fun getAllPokemon(): List<PokemonItem> = all(++indexCalls)
    }

    private fun pokemon(name: String, id: Int) = PokemonItem(name, "https://pokeapi.co/api/v2/pokemon/$id/")

    private fun viewModel(repo: PokemonRepository) =
        PokemonViewModel(GetPokemonUseCase(repo), SearchPokemonUseCase(repo))

    // searchState uses WhileSubscribed, so a collector must be active, as the screen's collectAsState is.
    private fun TestScope.subscribe(vm: PokemonViewModel) {
        backgroundScope.launch { vm.searchState.collect() }
        runCurrent()
    }

    private fun TestScope.type(vm: PokemonViewModel, query: String) {
        vm.onQueryChange(query)
        advanceTimeBy(300)
        runCurrent()
    }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `blank query gives Idle and skips the index fetch`() = runTest(dispatcher) {
        val repo = FakeRepository { index }
        val vm = viewModel(repo)
        subscribe(vm)

        assertEquals(SearchState.Idle, vm.searchState.value)

        type(vm, "   ")

        assertEquals(SearchState.Idle, vm.searchState.value)
        assertEquals(0, repo.indexCalls)
    }

    @Test
    fun `onQueryChange updates query immediately`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository { index })

        vm.onQueryChange("pika")

        assertEquals("pika", vm.query.value)
    }

    @Test
    fun `search does not run before the 300ms debounce`() = runTest(dispatcher) {
        val repo = FakeRepository { index }
        val vm = viewModel(repo)
        subscribe(vm)

        vm.onQueryChange("pika")
        advanceTimeBy(299)
        runCurrent()

        assertEquals(0, repo.indexCalls)
        assertFalse(vm.searchState.value is SearchState.Results)
    }

    @Test
    fun `typing then 300ms gives Results`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository { index })
        subscribe(vm)

        type(vm, "pika")

        assertEquals(SearchState.Results(listOf(pikachu)), vm.searchState.value)
    }

    @Test
    fun `rapid typing makes one use case call with the final query`() = runTest(dispatcher) {
        val repo = FakeRepository { index }
        val vm = viewModel(repo)
        subscribe(vm)

        listOf("r", "ra", "rai").forEach {
            vm.onQueryChange(it)
            advanceTimeBy(100)
            runCurrent()
        }
        type(vm, "raic")

        assertEquals(1, repo.indexCalls)
        assertEquals(SearchState.Results(listOf(raichu)), vm.searchState.value)
    }

    @Test
    fun `clearing the query returns to Idle`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository { index })
        subscribe(vm)
        type(vm, "pika")

        type(vm, "")

        assertEquals(SearchState.Idle, vm.searchState.value)
    }

    @Test
    fun `failure gives Error`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository { throw IOException("no network") })
        subscribe(vm)

        type(vm, "pika")

        assertTrue(vm.searchState.value is SearchState.Error)
    }

    @Test
    fun `retrySearch after a failure gives Results`() = runTest(dispatcher) {
        val repo = FakeRepository { call -> if (call == 1) throw IOException("no network") else index }
        val vm = viewModel(repo)
        subscribe(vm)
        type(vm, "pika")
        assertTrue(vm.searchState.value is SearchState.Error)

        vm.retrySearch()
        advanceTimeBy(300)
        runCurrent()

        assertEquals(2, repo.indexCalls)
        assertEquals(SearchState.Results(listOf(pikachu)), vm.searchState.value)
    }

    @Test
    fun `number query is passed through and finds an unpaged Pokemon`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository { index })
        subscribe(vm)

        type(vm, "1025")
        assertEquals(SearchState.Results(listOf(pecharunt)), vm.searchState.value)

        type(vm, "#1025")
        assertEquals(SearchState.Results(listOf(pecharunt)), vm.searchState.value)
    }

    @Test
    fun `name query finds a Pokemon beyond the first page`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository { index })
        subscribe(vm)

        type(vm, "pecharunt")

        assertEquals(SearchState.Results(listOf(pecharunt)), vm.searchState.value)
    }

    @Test
    fun `no match gives empty Results`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository { index })
        subscribe(vm)

        type(vm, "zzz")

        assertEquals(SearchState.Results(emptyList()), vm.searchState.value)
    }
}
