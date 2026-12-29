package com.vivek.pokidex.presentation.viewModel

import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.domain.model.EvolutionNode
import com.vivek.pokidex.domain.model.SpeciesInfo
import com.vivek.pokidex.domain.model.TypeMatchups

/** Load state of one independently retried part of the detail screen. Errors carry no message. */
sealed interface SectionState<out T> {
    data object Loading : SectionState<Nothing>
    data class Success<T>(val data: T) : SectionState<T>
    data object Error : SectionState<Nothing>
}

data class DetailUiState(
    val detail: SectionState<PokemonDetailResponse> = SectionState.Loading,
    val species: SectionState<SpeciesInfo> = SectionState.Loading,
    val matchups: SectionState<TypeMatchups> = SectionState.Loading,
    val evolution: SectionState<EvolutionNode> = SectionState.Loading,
)
