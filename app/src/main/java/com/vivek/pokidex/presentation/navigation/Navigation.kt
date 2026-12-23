package com.vivek.pokidex.presentation.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.vivek.pokidex.presentation.ui.screen.PokemonDetailScreen
import com.vivek.pokidex.presentation.ui.screen.PokemonListScreen
import com.vivek.pokidex.presentation.ui.screen.Screen


@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Navigation(navController: NavHostController, modifier: Modifier = Modifier) {
    SharedTransitionLayout(modifier = modifier) {
        NavHost(
            navController = navController,
            startDestination = Screen.PokemonList.route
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
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
