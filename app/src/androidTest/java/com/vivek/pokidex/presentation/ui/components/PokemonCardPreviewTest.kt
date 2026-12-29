package com.vivek.pokidex.presentation.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PokemonCardPreviewTest {

    @get:Rule
    val rule = createComposeRule()

    private val card = hasClickAction()
    private val name = hasText("Bulbasaur", substring = true) or hasContentDescription("Bulbasaur", substring = true)
    private val number = hasText("001", substring = true) or hasContentDescription("001", substring = true)

    // The preview wraps the card in SharedTransitionLayout + AnimatedVisibility(true),
    // so rendering it also exercises the image-\$id / name-\$id sharedElement / sharedBounds modifiers.
    @Test
    fun preview_rendersNameAndDexNumber_insideSharedTransitionScope() {
        rule.setContent { PokemonCardPreview() }

        rule.onNode(card and name).assertIsDisplayed()
        rule.onNode(card and number).assertIsDisplayed()
    }

    // mergeDescendants: TalkBack reads one node ("Bulbasaur, number 001") with a click action.
    @Test
    fun preview_cardIsOneMergedClickableNode() {
        rule.setContent { PokemonCardPreview() }

        rule.onAllNodes(card).assertCountEquals(1)
        rule.onNode(card and name and number).assertExists()
    }

    @Test
    fun preview_touchTargetIsAtLeast48dp() {
        rule.setContent { PokemonCardPreview() }

        rule.onNode(card)
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun preview_atFontScale2_stillShowsName() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                PokemonCardPreview()
            }
        }

        rule.onNode(card and name).assertIsDisplayed()
    }
}
