package com.vivek.pokidex.presentation.viewModel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.domain.usecase.GetPokemonDetailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PokemonDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getPokemonDetailUseCase: GetPokemonDetailUseCase,
) : ViewModel() {

    // Key must match the "{pokemonId}" argument in Screen.PokemonDetail.route.
    private val pokemonId: String = checkNotNull(savedStateHandle["pokemonId"])

    private val _detail = MutableStateFlow<Result<PokemonDetailResponse>?>(null)
    val detail: StateFlow<Result<PokemonDetailResponse>?> = _detail.asStateFlow()

    init {
        // Loaded once per ViewModel instance, which survives recomposition and rotation.
        viewModelScope.launch {
            _detail.value = runCatching { getPokemonDetailUseCase(pokemonId) }
                .onFailure { if (it is CancellationException) throw it }
        }
    }
}
