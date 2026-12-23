package com.vivek.pokidex.presentation.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PokemonCardPreviewTest {

    @get:Rule
    val rule = createComposeRule()

    // The preview wraps the card in SharedTransitionLayout + AnimatedVisibility(true),
    // so rendering it also exercises the sharedElement / sharedBounds modifiers.
    @Test
    fun preview_rendersNameAndSprite_insideSharedTransitionScope() {
        rule.setContent { PokemonCardPreview() }

        rule.onNodeWithText("Bulbasaur").assertIsDisplayed()
        rule.onNodeWithContentDescription("Bulbasaur", ignoreCase = true).assertIsDisplayed()
    }

    @Test
    fun preview_cardIsClickable() {
        rule.setContent { PokemonCardPreview() }

        rule.onNode(hasClickAction()).assertExists()
    }
}
