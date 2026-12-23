package com.vivek.pokidex.presentation.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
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
import com.vivek.pokidex.domain.model.TypeMatchups
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.viewModel.DetailUiState
import com.vivek.pokidex.presentation.viewModel.SectionState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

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
            DetailUiState(SectionState.Error, SectionState.Loading, SectionState.Loading),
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
        setContent(
            DetailUiState(
                detail = SectionState.Success(sampleDetail()),
                species = SectionState.Error,
                matchups = SectionState.Success(TypeMatchups(emptyList(), emptyList(), emptyList())),
            ),
            onRetry = { retries++ },
            onRetrySpecies = { speciesRetries++ },
            onRetryMatchups = { matchupRetries++ },
        )

        rule.onNodeWithText("Retry").performScrollTo().performClick()
        assertEquals(1, speciesRetries)
        assertEquals(0, retries)
        assertEquals(0, matchupRetries)
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    private fun setContent(
        state: DetailUiState,
        onRetry: () -> Unit = {},
        onRetrySpecies: () -> Unit = {},
        onRetryMatchups: () -> Unit = {},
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
                            onBack = {},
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
}
