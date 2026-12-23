package com.vivek.pokidex.presentation.viewModel

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import com.vivek.pokidex.data.remote.models.EvolutionChainResponse
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.data.remote.models.SpeciesResponse
import com.vivek.pokidex.data.remote.models.TypeResponse
import com.vivek.pokidex.domain.repository.PokemonRepository
import com.vivek.pokidex.domain.usecase.GetPokemonDetailUseCase
import com.vivek.pokidex.presentation.ui.screen.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PokemonDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private class FakeRepository(private val detail: suspend (String) -> PokemonDetailResponse) : PokemonRepository {
        val requestedIds = mutableListOf<String>()
        override fun fetchPokemonList(pageSize: Int): Flow<PagingData<PokemonItem>> = emptyFlow()
        override suspend fun getPokemonDetail(pokemonId: String): PokemonDetailResponse {
            requestedIds += pokemonId
            return detail(pokemonId)
        }
        override suspend fun getPokemonSpecies(id: Int): SpeciesResponse = TODO()
        override suspend fun getEvolutionChain(id: Int): EvolutionChainResponse = TODO()
        override suspend fun getType(name: String): TypeResponse = TODO()
        override suspend fun getAllPokemon(): List<PokemonItem> = TODO()
    }

    // shortcut: builds a PokemonDetailResponse without depending on WP1's field list; switch to a real constructor/fixture once the model is stable.
    private fun anyDetail(): PokemonDetailResponse {
        val f = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }
        val unsafe = f.get(null)
        return unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
            .invoke(unsafe, PokemonDetailResponse::class.java) as PokemonDetailResponse
    }

    private fun viewModel(repo: PokemonRepository, id: String? = "25") =
        PokemonDetailViewModel(
            SavedStateHandle(if (id == null) emptyMap() else mapOf("pokemonId" to id)),
            GetPokemonDetailUseCase(repo),
        )

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `savedState key matches the route argument name`() {
        assertTrue(Screen.PokemonDetail.route.contains("{pokemonId}"))
    }

    @Test(expected = IllegalStateException::class)
    fun `missing pokemonId fails fast via checkNotNull`() {
        viewModel(FakeRepository { anyDetail() }, id = null)
    }

    @Test
    fun `detail starts as null before the load completes`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository { anyDetail() })
        assertNull(vm.detail.value)
    }

    @Test
    fun `successful load emits success with the response for the saved id`() = runTest(dispatcher) {
        val response = anyDetail()
        val repo = FakeRepository { response }
        val vm = viewModel(repo)
        advanceUntilIdle()

        val result = vm.detail.value!!
        assertTrue(result.isSuccess)
        assertSame(response, result.getOrNull())
        assertEquals(listOf("25"), repo.requestedIds)
    }

    @Test
    fun `network error becomes failure instead of crashing`() = runTest(dispatcher) {
        val error = IOException("no network")
        val vm = viewModel(FakeRepository { throw error })
        advanceUntilIdle()

        val result = vm.detail.value!!
        assertTrue(result.isFailure)
        assertSame(error, result.exceptionOrNull())
    }

    @Test
    fun `load runs once in init and is not re-triggered by repeated reads`() = runTest(dispatcher) {
        val repo = FakeRepository { anyDetail() }
        val vm = viewModel(repo)
        advanceUntilIdle()

        // Simulates recomposition / rotation: same ViewModel instance, state read many times.
        repeat(5) { vm.detail.value }
        advanceUntilIdle()

        assertEquals(1, repo.requestedIds.size)
    }
}
