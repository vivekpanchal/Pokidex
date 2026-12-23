package com.vivek.pokidex.presentation.viewModel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.idFromUrl
import com.vivek.pokidex.data.remote.models.sortedTypes
import com.vivek.pokidex.domain.usecase.GetEvolutionChainUseCase
import com.vivek.pokidex.domain.usecase.GetPokemonDetailUseCase
import com.vivek.pokidex.domain.usecase.GetPokemonSpeciesUseCase
import com.vivek.pokidex.domain.usecase.GetTypeMatchupsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PokemonDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getPokemonDetail: GetPokemonDetailUseCase,
    private val getPokemonSpecies: GetPokemonSpeciesUseCase,
    private val getTypeMatchups: GetTypeMatchupsUseCase,
    private val getEvolutionChain: GetEvolutionChainUseCase,
) : ViewModel() {

    // Key must match the "{pokemonId}" argument in Screen.PokemonDetail.route.
    private val pokemonId: String = checkNotNull(savedStateHandle["pokemonId"])

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    private var detailJob: Job? = null
    private var speciesJob: Job? = null
    private var matchupsJob: Job? = null
    private var evolutionJob: Job? = null

    init {
        // Loaded once per ViewModel instance, which survives recomposition and rotation.
        load()
    }

    fun retry() = load()

    fun retrySpecies() {
        loadedDetail()?.let(::loadSpecies)
    }

    fun retryMatchups() {
        loadedDetail()?.let(::loadMatchups)
    }

    fun retryEvolution() {
        when (val species = _state.value.species) {
            is SectionState.Success -> loadEvolution(species.data.evolutionChainId)
            // The chain id comes from the species, so a failed species is retried first.
            else -> retrySpecies()
        }
    }

    private fun loadedDetail(): PokemonDetailResponse? =
        (_state.value.detail as? SectionState.Success)?.data

    private fun load() {
        listOfNotNull(detailJob, speciesJob, matchupsJob, evolutionJob).forEach { it.cancel() }
        _state.value = DetailUiState()
        detailJob = viewModelScope.launch {
            val detail = section { getPokemonDetail(pokemonId) }
            _state.update { it.copy(detail = detail) }
            if (detail is SectionState.Success) {
                loadSpecies(detail.data)
                loadMatchups(detail.data)
            }
        }
    }

    private fun loadSpecies(detail: PokemonDetailResponse) {
        speciesJob?.cancel()
        evolutionJob?.cancel()
        _state.update { it.copy(species = SectionState.Loading, evolution = SectionState.Loading) }
        speciesJob = viewModelScope.launch {
            // Forms (e.g. megas) have their own pokemon id but share the species id.
            val speciesId = detail.species?.url?.let { idFromUrl(it).toIntOrNull() }
                ?: pokemonId.toIntOrNull()
                ?: detail.id
            val species = section { getPokemonSpecies(speciesId) }
            _state.update { it.copy(species = species) }
            if (species is SectionState.Success) {
                loadEvolution(species.data.evolutionChainId)
            } else {
                _state.update { it.copy(evolution = SectionState.Error) }
            }
        }
    }

    private fun loadMatchups(detail: PokemonDetailResponse) {
        matchupsJob?.cancel()
        _state.update { it.copy(matchups = SectionState.Loading) }
        matchupsJob = viewModelScope.launch {
            val typeNames = detail.types.sortedTypes().map { it.type.name }
            val matchups = section { getTypeMatchups(typeNames) }
            _state.update { it.copy(matchups = matchups) }
        }
    }

    private fun loadEvolution(chainId: Int?) {
        evolutionJob?.cancel()
        if (chainId == null) {
            _state.update { it.copy(evolution = SectionState.Error) }
            return
        }
        _state.update { it.copy(evolution = SectionState.Loading) }
        evolutionJob = viewModelScope.launch {
            val evolution = section { getEvolutionChain(chainId) }
            _state.update { it.copy(evolution = evolution) }
        }
    }
}

// Exceptions become a message-free Error; cancellation must keep propagating.
private suspend fun <T> section(block: suspend () -> T): SectionState<T> = try {
    SectionState.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    SectionState.Error
}
