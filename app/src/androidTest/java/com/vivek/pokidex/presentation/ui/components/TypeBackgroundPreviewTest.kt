package com.vivek.pokidex.presentation.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vivek.pokidex.presentation.ui.theme.PokemonType
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import org.junit.Assert.assertTrue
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

    // An empty layer node from graphicsLayer is harmless to TalkBack, so this checks what TalkBack
    // can use, not how many nodes exist: no text, description, role, state, focus or click action.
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
            descendants(node).forEach { child ->
                assertTrue("${type.name} exposes ${child.config}", !isAccessibleToTalkBack(child))
            }
        }
    }

    private fun descendants(node: SemanticsNode): List<SemanticsNode> =
        node.children.flatMap { listOf(it) + descendants(it) }

    private fun isAccessibleToTalkBack(node: SemanticsNode): Boolean = with(node.config) {
        contains(SemanticsProperties.Text) ||
            contains(SemanticsProperties.EditableText) ||
            contains(SemanticsProperties.ContentDescription) ||
            contains(SemanticsProperties.StateDescription) ||
            contains(SemanticsProperties.Role) ||
            contains(SemanticsProperties.Focused) ||
            contains(SemanticsProperties.ProgressBarRangeInfo) ||
            contains(SemanticsActions.OnClick) ||
            contains(SemanticsActions.OnLongClick)
    }

    private fun tagFor(type: PokemonType) = "type-background-${type.name}"
}
