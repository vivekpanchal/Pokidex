package com.vivek.pokidex.presentation.ui.screen

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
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
}
