package com.vivek.pokidex.presentation.ui.screen

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Instrumented because createRoute uses android.net.Uri.encode, which is a stub on the plain JVM.
@RunWith(AndroidJUnit4::class)
class ScreenRouteTest {

    @Test
    fun detailRoute_declaresIdAndNameArguments() {
        assertEquals("pokemon_detail/{pokemonId}/{name}", Screen.PokemonDetail.route)
    }

    @Test
    fun createRoute_buildsPathWithIdAndName() {
        assertEquals("pokemon_detail/25/pikachu", Screen.PokemonDetail.createRoute("25", "pikachu"))
    }

    @Test
    fun createRoute_encodesName() {
        val name = "mr. mime/♀"
        val route = Screen.PokemonDetail.createRoute("122", name)
        assertEquals("pokemon_detail/122/${Uri.encode(name)}", route)
        // the slash in the name must not add a path segment
        assertEquals(3, route.split('/').size)
    }

    @Test
    fun listRoute_unchanged() {
        assertEquals("pokemon_list", Screen.PokemonList.route)
    }
}
