package com.vivek.pokidex.presentation.ui.screen

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.vivek.pokidex.R
import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.presentation.ui.components.LoadingIndicator
import com.vivek.pokidex.presentation.ui.components.PokedexShell
import com.vivek.pokidex.presentation.ui.components.PokemonCard
import com.vivek.pokidex.presentation.ui.components.SearchBarPokeDex
import com.vivek.pokidex.presentation.ui.components.StatusMessage
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.spacing
import com.vivek.pokidex.presentation.viewModel.PokemonViewModel
import com.vivek.pokidex.presentation.viewModel.SearchState
import kotlinx.coroutines.flow.flowOf

// Status states replace the loading indicator while focus stays in the search field, so TalkBack must announce them.
private val PoliteLiveRegion = Modifier.semantics { liveRegion = LiveRegionMode.Polite }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PokemonListScreen(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: PokemonViewModel = hiltViewModel(),
    onCardClick: (PokemonItem) -> Unit,
) {
    val items = viewModel.pokemonList.collectAsLazyPagingItems()
    val query by viewModel.query.collectAsState()
    val searchState by viewModel.searchState.collectAsState()

    PokemonListContent(
        items = items,
        query = query,
        searchState = searchState,
        onQueryChange = viewModel::onQueryChange,
        onRetrySearch = viewModel::retrySearch,
        onItemClick = onCardClick,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PokemonListContent(
    items: LazyPagingItems<PokemonItem>,
    query: String,
    searchState: SearchState,
    onQueryChange: (String) -> Unit,
    onRetrySearch: () -> Unit,
    onItemClick: (PokemonItem) -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier,
) {
    // Hoisted so the browse grid keeps its scroll position while search results replace it.
    val browseState = rememberLazyGridState()
    val card: @Composable (PokemonItem) -> Unit = { pokemon ->
        PokemonCard(
            pokemon = pokemon,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
        ) { onItemClick(pokemon) }
    }
    val searchHint = stringResource(R.string.search_hint)

    PokedexShell(
        title = stringResource(R.string.app_title),
        modifier = modifier,
        lensActive = items.loadState.refresh is LoadState.Loading || searchState is SearchState.Loading,
    ) {
        Column(Modifier.fillMaxSize()) {
            SearchBarPokeDex(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = {},
                // The placeholder vanishes once text is typed; keep the instruction as the accessible name.
                modifier = Modifier
                    .padding(MaterialTheme.spacing.s)
                    .semantics { contentDescription = searchHint },
            )
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (searchState) {
                    SearchState.Idle -> BrowseGrid(items, browseState, card)
                    SearchState.Loading -> CenteredState { LoadingIndicator() }
                    SearchState.Error -> CenteredState {
                        StatusMessage(
                            title = stringResource(R.string.list_error_title),
                            body = stringResource(R.string.list_error_body),
                            modifier = PoliteLiveRegion,
                            onRetry = onRetrySearch,
                        )
                    }
                    is SearchState.Results -> if (searchState.items.isEmpty()) {
                        CenteredState {
                            StatusMessage(
                                title = stringResource(R.string.list_no_match_title),
                                body = stringResource(R.string.list_no_match, query.trim()),
                                modifier = PoliteLiveRegion,
                            )
                        }
                    } else {
                        ResultsGrid(searchState.items, card)
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseGrid(
    pagingItems: LazyPagingItems<PokemonItem>,
    state: LazyGridState,
    card: @Composable (PokemonItem) -> Unit,
) {
    val refresh = pagingItems.loadState.refresh
    when {
        pagingItems.itemCount > 0 -> PokemonGrid(state) {
            items(
                count = pagingItems.itemCount,
                key = pagingItems.itemKey { it.name },
                contentType = pagingItems.itemContentType { "pokemon" },
            ) { index ->
                pagingItems[index]?.let { card(it) }
            }
            when (pagingItems.loadState.append) {
                is LoadState.Loading -> item(
                    key = "append_loading",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "append_loading",
                ) {
                    LoadingIndicator(Modifier.fillMaxWidth())
                }

                is LoadState.Error -> item(
                    key = "append_error",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "append_error",
                ) {
                    StatusMessage(
                        title = stringResource(R.string.list_append_error),
                        body = stringResource(R.string.list_error_body),
                        modifier = PoliteLiveRegion,
                        onRetry = pagingItems::retry,
                        compact = true,
                    )
                }

                is LoadState.NotLoading -> Unit
            }
        }

        refresh is LoadState.Loading -> CenteredState { LoadingIndicator() }
        refresh is LoadState.Error -> CenteredState {
            StatusMessage(
                title = stringResource(R.string.list_error_title),
                body = stringResource(R.string.list_error_body),
                modifier = PoliteLiveRegion,
                onRetry = pagingItems::retry,
            )
        }

        else -> CenteredState {
            StatusMessage(
                title = stringResource(R.string.list_empty_title),
                body = stringResource(R.string.list_empty_body),
                modifier = PoliteLiveRegion,
            )
        }
    }
}

@Composable
private fun ResultsGrid(results: List<PokemonItem>, card: @Composable (PokemonItem) -> Unit) {
    PokemonGrid(rememberLazyGridState()) {
        items(results, key = { it.name }, contentType = { "pokemon" }) { card(it) }
    }
}

@Composable
private fun PokemonGrid(state: LazyGridState, content: LazyGridScope.() -> Unit) {
    val spacing = MaterialTheme.spacing
    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(spacing.s),
        verticalArrangement = Arrangement.spacedBy(spacing.s),
        horizontalArrangement = Arrangement.spacedBy(spacing.s),
        content = content,
    )
}

// Centred, but scrolls when a large font scale makes the state taller than the panel.
@Composable
private fun CenteredState(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

private val previewPokemon = listOf("bulbasaur", "ivysaur", "venusaur", "charmander", "mr-mime", "pecharunt")
    .mapIndexed { index, name -> PokemonItem(name, "https://pokeapi.co/api/v2/pokemon/${index + 1}/") }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ListPreviewHost(query: String, searchState: SearchState) {
    val items = remember { flowOf(PagingData.from(previewPokemon)) }.collectAsLazyPagingItems()
    PokidexTheme {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                PokemonListContent(
                    items = items,
                    query = query,
                    searchState = searchState,
                    onQueryChange = {},
                    onRetrySearch = {},
                    onItemClick = {},
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this,
                )
            }
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun PokemonListBrowsePreview() {
    ListPreviewHost(query = "", searchState = SearchState.Idle)
}

@Preview(name = "Results", showBackground = true)
@Composable
private fun PokemonListResultsPreview() {
    ListPreviewHost(query = "saur", searchState = SearchState.Results(previewPokemon.take(3)))
}

@Preview(name = "No match", showBackground = true)
@Preview(name = "No match dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PokemonListNoMatchPreview() {
    ListPreviewHost(query = "zzz", searchState = SearchState.Results(emptyList()))
}

@Preview(name = "Search error", showBackground = true)
@Composable
private fun PokemonListSearchErrorPreview() {
    ListPreviewHost(query = "pika", searchState = SearchState.Error)
}
