package com.vivek.pokidex.presentation.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vivek.pokidex.presentation.ui.theme.PokemonType
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Long enough for several loop periods; the test clock is manual so this costs no real time.
private const val SETTLE_MS = 3_000L

@RunWith(AndroidJUnit4::class)
class TypeBackgroundPreviewTest {

    @get:Rule
    val rule = createComposeRule()

    // Pinned contract: internal composable TypeBackgroundGridPreview() takes no arguments.
    @Test
    fun grid_rendersAndAnimatesWithoutHanging() {
        rule.mainClock.autoAdvance = false
        rule.setContent { PokidexTheme { TypeBackgroundGridPreview() } }

        rule.mainClock.advanceTimeBy(SETTLE_MS)
        rule.waitForIdle()
    }

    @Test
    fun typeBackground_addsNoSemanticsChildren_forEveryType() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            PokidexTheme {
                Column {
                    PokemonType.entries.forEach { type ->
                        Box(Modifier.size(120.dp).testTag(tagFor(type))) {
                            // matchParentSize is a BoxScope member, so it needs no import.
                            TypeBackground(type, Modifier.matchParentSize())
                        }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(SETTLE_MS)

        PokemonType.entries.forEach { type ->
            val node = rule.onNodeWithTag(tagFor(type), useUnmergedTree = true).fetchSemanticsNode()
            assertEquals(type.name, 0, node.children.size)
        }
    }

    private fun tagFor(type: PokemonType) = "type-background-${type.name}"
}
