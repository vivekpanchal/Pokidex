package com.vivek.pokidex.presentation.viewModel

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import com.vivek.pokidex.data.remote.models.ApiResource
import com.vivek.pokidex.data.remote.models.ChainLink
import com.vivek.pokidex.data.remote.models.DamageRelations
import com.vivek.pokidex.data.remote.models.EvolutionChainResponse
import com.vivek.pokidex.data.remote.models.FlavorTextEntry
import com.vivek.pokidex.data.remote.models.Genus
import com.vivek.pokidex.data.remote.models.NamedResource
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.data.remote.models.SpeciesResponse
import com.vivek.pokidex.data.remote.models.StatSlot
import com.vivek.pokidex.data.remote.models.TypeResponse
import com.vivek.pokidex.data.remote.models.TypeSlot
import com.vivek.pokidex.domain.repository.PokemonRepository
import com.vivek.pokidex.domain.usecase.GetEvolutionChainUseCase
import com.vivek.pokidex.domain.usecase.GetPokemonDetailUseCase
import com.vivek.pokidex.domain.usecase.GetPokemonSpeciesUseCase
import com.vivek.pokidex.domain.usecase.GetTypeMatchupsUseCase
import com.vivek.pokidex.presentation.ui.screen.Screen
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PokemonDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private class FakeRepository(
        var detailFailures: Int = 0,
        var speciesFailures: Int = 0,
        var typeFailures: Int = 0,
        var evolutionFailures: Int = 0,
        val detail: PokemonDetailResponse = sampleDetail(),
        val evolutionChainUrl: String? = "https://pokeapi.co/api/v2/evolution-chain/10/",
        // When set, species requests suspend until it completes.
        val speciesGate: CompletableDeferred<Unit>? = null,
    ) : PokemonRepository {
        val detailCalls = mutableListOf<String>()
        val speciesCalls = mutableListOf<Int>()
        val typeCalls = mutableListOf<String>()
        val evolutionCalls = mutableListOf<Int>()

        override fun fetchPokemonList(pageSize: Int): Flow<PagingData<PokemonItem>> = emptyFlow()

        override suspend fun getPokemonDetail(id: String): PokemonDetailResponse {
            detailCalls += id
            if (detailFailures-- > 0) throw IOException("detail down")
            return detail
        }

        override suspend fun getPokemonSpecies(id: Int): SpeciesResponse {
            speciesCalls += id
            speciesGate?.await()
            if (speciesFailures-- > 0) throw IOException("species down")
            return SpeciesResponse(
                id = id,
                name = "pikachu",
                flavorTextEntries = listOf(FlavorTextEntry("Electric mouse.", NamedResource("en", ""))),
                genera = listOf(Genus("Mouse Pokémon", NamedResource("en", ""))),
                evolutionChain = evolutionChainUrl?.let(::ApiResource),
            )
        }

        override suspend fun getEvolutionChain(id: Int): EvolutionChainResponse {
            evolutionCalls += id
            if (evolutionFailures-- > 0) throw IOException("evolution down")
            return EvolutionChainResponse(
                id = id,
                chain = ChainLink(
                    species = NamedResource("pichu", "https://pokeapi.co/api/v2/pokemon-species/172/"),
                    evolvesTo = listOf(
                        ChainLink(species = NamedResource("pikachu", "https://pokeapi.co/api/v2/pokemon-species/25/")),
                    ),
                ),
            )
        }

        override suspend fun getType(name: String): TypeResponse {
            typeCalls += name
            if (typeFailures-- > 0) throw IOException("type down")
            return TypeResponse(
                id = 1,
                name = name,
                damageRelations = DamageRelations(doubleDamageFrom = listOf(NamedResource("ground", ""))),
            )
        }

        override suspend fun getAllPokemon(): List<PokemonItem> = emptyList()
    }

    private fun viewModel(repo: PokemonRepository, id: String? = "25") =
        PokemonDetailViewModel(
            SavedStateHandle(if (id == null) emptyMap() else mapOf("pokemonId" to id)),
            GetPokemonDetailUseCase(repo),
            GetPokemonSpeciesUseCase(repo),
            GetTypeMatchupsUseCase(repo),
            GetEvolutionChainUseCase(repo),
        )

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `savedState key matches the route argument name`() {
        assertTrue(Screen.PokemonDetail.route.contains("{pokemonId}"))
    }

    @Test(expected = IllegalStateException::class)
    fun `missing pokemonId fails fast via checkNotNull`() {
        viewModel(FakeRepository(), id = null)
    }

    @Test
    fun `detail starts as Loading`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository())
        assertEquals(SectionState.Loading, vm.state.value.detail)
        assertEquals(SectionState.Loading, vm.state.value.evolution)
    }

    @Test
    fun `all succeed gives Success sections`() = runTest(dispatcher) {
        val repo = FakeRepository()
        val vm = viewModel(repo)
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(repo.detail, (state.detail as SectionState.Success).data)
        assertEquals("Mouse Pokémon", (state.species as SectionState.Success).data.genus)
        val matchups = (state.matchups as SectionState.Success).data
        assertEquals(listOf("ground" to 4f), matchups.weak)
        assertTrue(state.evolution is SectionState.Success)
        assertEquals(listOf("25"), repo.detailCalls)
    }

    @Test
    fun `species id comes from detail species url`() = runTest(dispatcher) {
        val repo = FakeRepository()
        viewModel(repo)
        advanceUntilIdle()

        assertEquals(listOf(7), repo.speciesCalls)
    }

    @Test
    fun `species id falls back to pokemonId when detail has no species`() = runTest(dispatcher) {
        val repo = FakeRepository(detail = sampleDetail().copy(species = null))
        viewModel(repo)
        advanceUntilIdle()

        assertEquals(listOf(25), repo.speciesCalls)
    }

    @Test
    fun `matchups are requested with slot sorted type names`() = runTest(dispatcher) {
        val repo = FakeRepository()
        viewModel(repo)
        advanceUntilIdle()

        assertEquals(setOf("electric", "flying"), repo.typeCalls.toSet())
        assertEquals(2, repo.typeCalls.size)
    }

    @Test
    fun `detail failure gives Error and species and matchups are not requested`() = runTest(dispatcher) {
        val repo = FakeRepository(detailFailures = 1)
        val vm = viewModel(repo)
        advanceUntilIdle()

        assertTrue(vm.state.value.detail is SectionState.Error)
        assertTrue(repo.speciesCalls.isEmpty())
        assertTrue(repo.typeCalls.isEmpty())
        assertTrue(repo.evolutionCalls.isEmpty())
    }

    @Test
    fun `retry after detail failure gives Success for every section`() = runTest(dispatcher) {
        val repo = FakeRepository(detailFailures = 1)
        val vm = viewModel(repo)
        advanceUntilIdle()

        vm.retry()
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.detail is SectionState.Success)
        assertTrue(state.species is SectionState.Success)
        assertTrue(state.matchups is SectionState.Success)
        assertTrue(state.evolution is SectionState.Success)
        assertEquals(2, repo.detailCalls.size)
    }

    @Test
    fun `species failure leaves detail and matchups Success`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository(speciesFailures = 1))
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.detail is SectionState.Success)
        assertTrue(state.species is SectionState.Error)
        assertTrue(state.matchups is SectionState.Success)
    }

    @Test
    fun `retrySpecies reloads only species`() = runTest(dispatcher) {
        val repo = FakeRepository(speciesFailures = 1)
        val vm = viewModel(repo)
        advanceUntilIdle()

        vm.retrySpecies()
        advanceUntilIdle()

        assertTrue(vm.state.value.species is SectionState.Success)
        assertEquals(2, repo.speciesCalls.size)
        assertEquals(1, repo.detailCalls.size)
        assertEquals(2, repo.typeCalls.size)
    }

    @Test
    fun `matchups failure leaves detail and species Success`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository(typeFailures = 1))
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.detail is SectionState.Success)
        assertTrue(state.species is SectionState.Success)
        assertTrue(state.matchups is SectionState.Error)
    }

    @Test
    fun `retryMatchups reloads only matchups`() = runTest(dispatcher) {
        val repo = FakeRepository(typeFailures = 1)
        val vm = viewModel(repo)
        advanceUntilIdle()

        vm.retryMatchups()
        advanceUntilIdle()

        assertTrue(vm.state.value.matchups is SectionState.Success)
        assertEquals(1, repo.detailCalls.size)
        assertEquals(1, repo.speciesCalls.size)
    }

    @Test
    fun `evolution success requests the chain id from the species`() = runTest(dispatcher) {
        val repo = FakeRepository()
        val vm = viewModel(repo)
        advanceUntilIdle()

        assertEquals(listOf(10), repo.evolutionCalls)
        val root = (vm.state.value.evolution as SectionState.Success).data
        assertEquals(172, root.id)
        assertEquals(listOf(25), root.children.map { it.id })
    }

    @Test
    fun `evolution failure leaves the other sections Success`() = runTest(dispatcher) {
        val vm = viewModel(FakeRepository(evolutionFailures = 1))
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.evolution is SectionState.Error)
        assertTrue(state.detail is SectionState.Success)
        assertTrue(state.species is SectionState.Success)
        assertTrue(state.matchups is SectionState.Success)
    }

    @Test
    fun `retryEvolution reloads only the chain`() = runTest(dispatcher) {
        val repo = FakeRepository(evolutionFailures = 1)
        val vm = viewModel(repo)
        advanceUntilIdle()

        vm.retryEvolution()
        advanceUntilIdle()

        assertTrue(vm.state.value.evolution is SectionState.Success)
        assertEquals(listOf(10, 10), repo.evolutionCalls)
        assertEquals(1, repo.speciesCalls.size)
        assertEquals(1, repo.detailCalls.size)
        assertEquals(2, repo.typeCalls.size)
    }

    @Test
    fun `species failure sets evolution Error without requesting the chain`() = runTest(dispatcher) {
        val repo = FakeRepository(speciesFailures = 1)
        val vm = viewModel(repo)
        advanceUntilIdle()

        assertTrue(vm.state.value.evolution is SectionState.Error)
        assertTrue(repo.evolutionCalls.isEmpty())

        vm.retrySpecies()
        advanceUntilIdle()

        assertTrue(vm.state.value.evolution is SectionState.Success)
        assertEquals(listOf(10), repo.evolutionCalls)
    }

    @Test
    fun `retryEvolution after species failure retries the species first`() = runTest(dispatcher) {
        val repo = FakeRepository(speciesFailures = 1)
        val vm = viewModel(repo)
        advanceUntilIdle()

        vm.retryEvolution()
        advanceUntilIdle()

        assertTrue(vm.state.value.species is SectionState.Success)
        assertTrue(vm.state.value.evolution is SectionState.Success)
        assertEquals(2, repo.speciesCalls.size)
    }

    @Test
    fun `evolution stays Loading while species loads`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val repo = FakeRepository(speciesGate = gate)
        val vm = viewModel(repo)
        advanceUntilIdle()

        assertEquals(SectionState.Loading, vm.state.value.species)
        assertEquals(SectionState.Loading, vm.state.value.evolution)
        assertTrue(repo.evolutionCalls.isEmpty())

        gate.complete(Unit)
        advanceUntilIdle()

        assertTrue(vm.state.value.evolution is SectionState.Success)
    }

    @Test
    fun `species without a chain url gives evolution Error`() = runTest(dispatcher) {
        val repo = FakeRepository(evolutionChainUrl = null)
        val vm = viewModel(repo)
        advanceUntilIdle()

        assertTrue(vm.state.value.species is SectionState.Success)
        assertTrue(vm.state.value.evolution is SectionState.Error)
        assertTrue(repo.evolutionCalls.isEmpty())
    }

    private companion object {
        fun sampleDetail() = PokemonDetailResponse(
            id = 25,
            name = "pikachu",
            height = 4,
            weight = 60,
            // Slots out of order on purpose: the ViewModel must use sortedTypes().
            types = listOf(
                TypeSlot(slot = 2, type = NamedResource("flying", "https://pokeapi.co/api/v2/type/3/")),
                TypeSlot(slot = 1, type = NamedResource("electric", "https://pokeapi.co/api/v2/type/13/")),
            ),
            stats = listOf(StatSlot(baseStat = 35, stat = NamedResource("hp", ""))),
            species = NamedResource("pikachu", "https://pokeapi.co/api/v2/pokemon-species/7/"),
        )
    }
}
