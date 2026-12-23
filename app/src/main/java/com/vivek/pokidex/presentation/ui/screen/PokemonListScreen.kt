package com.vivek.pokidex.presentation.ui.screen

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.vivek.pokidex.R
import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.presentation.ui.components.PokemonCard
import com.vivek.pokidex.presentation.viewModel.PokemonViewModel


@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PokemonListScreen(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: PokemonViewModel = hiltViewModel(),
    onCardClick: (PokemonItem) -> Unit
) {
    val pokemonList = viewModel.pokemonList.collectAsLazyPagingItems()
    val colorScheme = MaterialTheme.colorScheme
    val cardGradient = remember(colorScheme.onBackground, colorScheme.secondary) {
        Brush.linearGradient(colors = listOf(colorScheme.onBackground, colorScheme.secondary))
    }
    val nameBackground = colorScheme.primaryContainer

    Surface(modifier = Modifier.fillMaxSize(), color = colorScheme.background) {

        Column {
            Spacer(modifier = Modifier.size(20.dp))

            Image(
                painter = painterResource(id = R.drawable.pokemon_logo),
                contentDescription = "App Logo",
                modifier = Modifier
                    .size(100.dp)
                    .align(Alignment.CenterHorizontally)
            )

            // Handling states
            when {
                pokemonList.loadState.refresh is LoadState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                pokemonList.itemCount == 0 -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No Pokémon found",
                            textAlign = TextAlign.Center,
                            color = colorScheme.onBackground
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),  // 2-column grid
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            count = pokemonList.itemCount,
                            key = pokemonList.itemKey { it.name },
                            contentType = pokemonList.itemContentType { "pokemon" }
                        ) { idx ->
                            pokemonList[idx]?.let { pokemon ->
                                PokemonCard(
                                    pokemon = pokemon,
                                    gradient = cardGradient,
                                    nameBackground = nameBackground,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope
                                ) {
                                    onCardClick(pokemon)
                                }
                            }
                        }

                        when (pokemonList.loadState.append) {
                            is LoadState.Loading -> {
                                item(
                                    key = "append_loading",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = "append_loading"
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }

                            is LoadState.Error -> {
                                item(
                                    key = "append_error",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = "append_error"
                                ) {
                                    Text(
                                        text = "Error loading more Pokémon. Try again.",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        textAlign = TextAlign.Center,
                                        color = colorScheme.error
                                    )
                                }
                            }

                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}
