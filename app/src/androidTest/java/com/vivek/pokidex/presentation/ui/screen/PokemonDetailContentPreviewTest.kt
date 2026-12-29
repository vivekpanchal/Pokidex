package com.vivek.pokidex.presentation.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vivek.pokidex.data.remote.models.NamedResource
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.StatSlot
import com.vivek.pokidex.data.remote.models.TypeSlot
import com.vivek.pokidex.domain.model.EvolutionNode
import com.vivek.pokidex.domain.model.SpeciesInfo
import com.vivek.pokidex.domain.model.TypeMatchups
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.viewModel.DetailUiState
import com.vivek.pokidex.presentation.viewModel.SectionState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Long enough for the scan, intro and every evolution stage pop-in to finish.
private const val SETTLE_MS = 5_000L

@RunWith(AndroidJUnit4::class)
class PokemonDetailContentPreviewTest {

    @get:Rule
    val rule = createComposeRule()

    // Pinned contract: the stateless preview is named PokemonDetailContentPreview, uses sample
    // PokemonDetailResponse data and is wrapped in SharedTransitionLayout + AnimatedVisibility(true).
    @Test
    fun preview_renders_withBackButton() {
        rule.setContent { PokemonDetailContentPreview() }

        rule.onNodeWithContentDescription("Back")
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    @Test
    fun detailError_showsFullRetry_andKeepsNavArgName() {
        var retries = 0
        setContent(
            DetailUiState(SectionState.Error, SectionState.Loading, SectionState.Loading, SectionState.Loading),
            onRetry = { retries++ },
        )

        rule.onNodeWithText("Pikachu", substring = true, ignoreCase = true).assertExists()
        rule.onNodeWithContentDescription("Back").assertHasClickAction()
        rule.onNodeWithText("Retry").performScrollTo().performClick()
        assertEquals(1, retries)
    }

    @Test
    fun speciesError_showsCompactRetry_thatOnlyRetriesSpecies() {
        var retries = 0
        var speciesRetries = 0
        var matchupRetries = 0
        var evolutionRetries = 0
        setContent(
            DetailUiState(
                detail = SectionState.Success(sampleDetail()),
                species = SectionState.Error,
                matchups = SectionState.Success(TypeMatchups(emptyList(), emptyList(), emptyList())),
                // Loading keeps a single Retry on screen, so the species button is unambiguous.
                evolution = SectionState.Loading,
            ),
            onRetry = { retries++ },
            onRetrySpecies = { speciesRetries++ },
            onRetryMatchups = { matchupRetries++ },
            onRetryEvolution = { evolutionRetries++ },
        )

        rule.onNodeWithText("Retry").performScrollTo().performClick()
        assertEquals(1, speciesRetries)
        assertEquals(0, retries)
        assertEquals(0, matchupRetries)
        assertEquals(0, evolutionRetries)
    }

    @Test
    fun evolutionError_showsCompactRetry_thatOnlyRetriesEvolution() {
        var retries = 0
        var speciesRetries = 0
        var matchupRetries = 0
        var evolutionRetries = 0
        setContent(
            DetailUiState(
                detail = SectionState.Success(sampleDetail()),
                species = SectionState.Success(sampleSpecies()),
                matchups = SectionState.Success(TypeMatchups(emptyList(), emptyList(), emptyList())),
                evolution = SectionState.Error,
            ),
            onRetry = { retries++ },
            onRetrySpecies = { speciesRetries++ },
            onRetryMatchups = { matchupRetries++ },
            onRetryEvolution = { evolutionRetries++ },
        )

        rule.onNodeWithText("Retry").performScrollTo().performClick()
        assertEquals(1, evolutionRetries)
        assertEquals(0, retries)
        assertEquals(0, speciesRetries)
        assertEquals(0, matchupRetries)
    }

    @Test
    fun evolutionSuccess_tappingAStage_callsOnPokemonClick() {
        var clicked: Pair<String, String>? = null
        val chain = EvolutionNode(
            id = 172,
            name = "pichu",
            methods = emptyList(),
            children = listOf(
                EvolutionNode(
                    id = 25,
                    name = "pikachu",
                    methods = emptyList(),
                    children = listOf(EvolutionNode(26, "raichu", emptyList(), emptyList())),
                ),
            ),
        )
        setContent(
            DetailUiState(
                detail = SectionState.Success(sampleDetail()),
                species = SectionState.Success(sampleSpecies()),
                matchups = SectionState.Success(TypeMatchups(emptyList(), emptyList(), emptyList())),
                evolution = SectionState.Success(chain),
            ),
            onPokemonClick = { id, name -> clicked = id to name },
        )
        rule.mainClock.advanceTimeBy(SETTLE_MS)
        rule.waitForIdle()

        // Pikachu (id 25) is the Pokemon on screen, so only Pichu and Raichu are tappable.
        val raichu = hasClickAction() and hasContentDescription("Raichu", substring = true)
        // performScrollTo on a stage scrolls only the inner row; bring the row itself into view on the screen first.
        rule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange) and hasAnyDescendant(raichu),
        ).performScrollTo()
        rule.onNode(raichu)
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals("26" to "raichu", clicked)
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    private fun setContent(
        state: DetailUiState,
        onRetry: () -> Unit = {},
        onRetrySpecies: () -> Unit = {},
        onRetryMatchups: () -> Unit = {},
        onRetryEvolution: () -> Unit = {},
        onPokemonClick: (String, String) -> Unit = { _, _ -> },
    ) {
        rule.setContent {
            PokidexTheme {
                SharedTransitionLayout {
                    AnimatedVisibility(visible = true) {
                        PokemonDetailContent(
                            id = "25",
                            name = "pikachu",
                            state = state,
                            onRetry = onRetry,
                            onRetrySpecies = onRetrySpecies,
                            onRetryMatchups = onRetryMatchups,
                            onRetryEvolution = onRetryEvolution,
                            onBack = {},
                            onPokemonClick = onPokemonClick,
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this,
                        )
                    }
                }
            }
        }
    }

    private fun sampleDetail() = PokemonDetailResponse(
        id = 25,
        name = "pikachu",
        height = 4,
        weight = 60,
        types = listOf(TypeSlot(1, NamedResource("electric", "https://pokeapi.co/api/v2/type/13/"))),
        stats = listOf(StatSlot(35, NamedResource("hp", ""))),
    )

    private fun sampleSpecies() = SpeciesInfo(flavorText = "", genus = "", evolutionChainId = 10)
}
