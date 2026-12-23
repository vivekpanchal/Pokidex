package com.vivek.pokidex.presentation.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.domain.usecase.GetPokemonUseCase
import com.vivek.pokidex.domain.usecase.SearchPokemonUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import javax.inject.Inject

sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Results(val items: List<PokemonItem>) : SearchState
    data object Error : SearchState
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class PokemonViewModel @Inject constructor(
    getPokemonUseCase: GetPokemonUseCase,
    private val searchPokemonUseCase: SearchPokemonUseCase,
) : ViewModel() {

    val pokemonList = getPokemonUseCase()
        .cachedIn(viewModelScope) // Cache to prevent re-fetching on rotation

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val retryTrigger = MutableStateFlow(0)

    // A blank query skips the debounce so clearing the field restores the grid at once.
    val searchState: StateFlow<SearchState> = _query
        .debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
        .map { it.trim() }
        .distinctUntilChanged()
        .combine(retryTrigger) { query, _ -> query }
        .transformLatest { query ->
            if (query.isEmpty()) {
                emit(SearchState.Idle)
            } else {
                emit(SearchState.Loading)
                emit(search(query))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchState.Idle)

    fun onQueryChange(query: String) {
        _query.value = query
    }

    fun retrySearch() {
        retryTrigger.update { it + 1 }
    }

    private suspend fun search(query: String): SearchState = try {
        SearchState.Results(searchPokemonUseCase(query))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        SearchState.Error
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}
