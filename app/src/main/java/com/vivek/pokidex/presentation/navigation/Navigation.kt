package com.vivek.pokidex.presentation.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.vivek.pokidex.presentation.ui.components.PokedexOpening
import com.vivek.pokidex.presentation.ui.screen.PokemonDetailScreen
import com.vivek.pokidex.presentation.ui.screen.PokemonListScreen
import com.vivek.pokidex.presentation.ui.screen.Screen
import com.vivek.pokidex.presentation.ui.theme.Motion


@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Navigation(navController: NavHostController, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Screen.PokemonList.route,
                enterTransition = {
                    fadeIn(tween(Motion.NAV_MS)) + scaleIn(tween(Motion.NAV_MS), initialScale = 0.96f)
                },
                exitTransition = {
                    fadeOut(tween(Motion.NAV_MS)) + scaleOut(tween(Motion.NAV_MS), targetScale = 1.04f)
                },
                popEnterTransition = {
                    fadeIn(tween(Motion.NAV_MS)) + scaleIn(tween(Motion.NAV_MS), initialScale = 1.04f)
                },
                popExitTransition = {
                    fadeOut(tween(Motion.NAV_MS)) + scaleOut(tween(Motion.NAV_MS), targetScale = 0.96f)
                },
            ) {
                composable(Screen.PokemonList.route) {
                    PokemonListScreen(
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this
                    ) { pokemon ->
                        navController.navigate(Screen.PokemonDetail.createRoute(pokemon.id, pokemon.name))
                    }
                }
                composable(
                    route = Screen.PokemonDetail.route,
                    arguments = listOf(
                        navArgument("pokemonId") { type = NavType.StringType },
                        navArgument("name") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    PokemonDetailScreen(
                        id = backStackEntry.arguments?.getString("pokemonId").orEmpty(),
                        name = backStackEntry.arguments?.getString("name").orEmpty(),
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this,
                        onBack = { navController.popBackStack() },
                        // Pushed on top (no popUpTo), so Back returns to the previous detail.
                        onPokemonClick = { id, name ->
                            navController.navigate(Screen.PokemonDetail.createRoute(id, name))
                        },
                    )
                }
            }
        }
        // Drawn above the NavHost; it has no pointer input and removes itself when done.
        PokedexOpening()
    }
}
