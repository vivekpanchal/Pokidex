package com.vivek.pokidex.presentation.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vivek.pokidex.domain.model.EvolutionMethod
import com.vivek.pokidex.domain.model.EvolutionNode
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Longer than the stat fill delay + 9 stage staggers + spring settle, so every stage is at full scale.
private const val STAGE_SETTLE_MS = 5_000L

// The last Eevee branch must start appearing within one second of the section starting.
private const val LAST_STAGE_DEADLINE_MS = 1_000L

@RunWith(AndroidJUnit4::class)
class EvolutionChainSectionTest {

    @get:Rule
    val rule = createComposeRule()

    private val eeveelutions = listOf(
        "Vaporeon", "Jolteon", "Flareon", "Espeon", "Umbreon", "Leafeon", "Glaceon", "Sylveon",
    )

    private val eevee = EvolutionNode(
        id = 133,
        name = "eevee",
        methods = emptyList(),
        children = listOf(
            leaf(134, "vaporeon", EvolutionMethod.UseItem("water-stone")),
            leaf(135, "jolteon", EvolutionMethod.UseItem("thunder-stone")),
            leaf(136, "flareon", EvolutionMethod.UseItem("fire-stone")),
            leaf(196, "espeon", EvolutionMethod.Friendship(timeOfDay = "day")),
            leaf(197, "umbreon", EvolutionMethod.Friendship(timeOfDay = "night")),
            leaf(470, "leafeon", EvolutionMethod.UseItem("leaf-stone")),
            leaf(471, "glaceon", EvolutionMethod.UseItem("ice-stone")),
            leaf(700, "sylveon", EvolutionMethod.KnowsMoveType("fairy")),
        ),
    )

    private fun leaf(id: Int, name: String, method: EvolutionMethod) =
        EvolutionNode(id = id, name = name, methods = listOf(method), children = emptyList())

    // Merged stage nodes may expose the label as Text or contentDescription.
    private fun label(text: String): SemanticsMatcher =
        hasText(text, substring = true, ignoreCase = true) or
            hasContentDescription(text, substring = true, ignoreCase = true)

    private fun stage(name: String) = hasClickAction() and label(name)

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun hasClickLabel(text: String) = SemanticsMatcher("onClick label = $text") {
        it.config.getOrNull(SemanticsActions.OnClick)?.label == text
    }

    private fun hasStateDescription(text: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    private fun setSection(
        root: EvolutionNode,
        currentId: Int = root.id,
        fontScale: Float = 1f,
        darkTheme: Boolean = false,
        onPokemonClick: (String, String) -> Unit = { _, _ -> },
    ) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = fontScale)) {
                PokidexTheme(darkTheme = darkTheme) {
                    // The detail screen scrolls; mirror that so tall branch lists stay reachable.
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        EvolutionChainSection(
                            root = root,
                            currentId = currentId,
                            onPokemonClick = onPokemonClick,
                        )
                    }
                }
            }
        }
        // Stages pop in from scale 0; let them finish so bounds and clicks are real.
        rule.mainClock.advanceTimeBy(STAGE_SETTLE_MS)
        rule.waitForIdle()
    }

    @Test
    fun eevee_showsAllEightBranchesAsClickableStages() {
        setSection(eevee)

        eeveelutions.forEach { name -> rule.onNode(stage(name)).assertExists() }
        rule.onAllNodes(hasClickAction()).assertCountEquals(eeveelutions.size)
    }

    @Test
    fun tappingVaporeon_callsOnPokemonClickWithIdAndName() {
        var clicked: Pair<String, String>? = null
        setSection(eevee, onPokemonClick = { id, name -> clicked = id to name })

        rule.onNode(stage("Vaporeon")).performScrollTo().performClick()

        assertEquals("134" to "vaporeon", clicked)
    }

    @Test
    fun clickableStages_areButtonsWithOpenDetailsLabel() {
        setSection(eevee)

        eeveelutions.forEach { name ->
            rule.onNode(stage(name) and hasRole(Role.Button) and hasClickLabel("Open $name details")).assertExists()
        }
    }

    @Test
    fun currentPokemon_isShownButNotClickable() {
        setSection(eevee, currentId = 133)

        rule.onAllNodes(label("Eevee")).onFirst().assertExists()
        rule.onAllNodes(stage("Eevee")).assertCountEquals(0)
    }

    @Test
    fun currentPokemon_isAnnouncedAsSelected() {
        setSection(eevee, currentId = 134)

        rule.onNode(label("Vaporeon") and isSelected()).assertExists()
        rule.onAllNodes(label("Eevee") and isSelected()).assertCountEquals(0)
    }

    @Test
    fun currentPokemon_isAnnouncedAsPokemonOnScreen() {
        setSection(eevee, currentId = 134)

        rule.onNode(label("Vaporeon") and hasStateDescription("Pokémon on screen")).assertExists()
        rule.onAllNodes(hasStateDescription("Pokémon on screen")).assertCountEquals(1)
    }

    @Test
    fun currentPokemonInMiddleOfChain_otherStagesStayClickable() {
        setSection(eevee, currentId = 134)

        rule.onAllNodes(stage("Vaporeon")).assertCountEquals(0)
        rule.onNode(stage("Eevee")).assertExists()
    }

    @Test
    fun singleNodeChain_showsDoesNotEvolve() {
        setSection(EvolutionNode(id = 128, name = "tauros", methods = emptyList(), children = emptyList()))

        rule.onNode(label("Does not evolve")).assertExists()
        rule.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun stage_mergedLabelIncludesNameNumberAndMethod() {
        setSection(eevee)

        rule.onNode(stage("Vaporeon") and label("134") and label("Use Water Stone")).assertExists()
        rule.onNode(stage("Espeon") and label("High friendship") and label("During the day")).assertExists()
    }

    @Test
    fun methodLabels_level() {
        val charmander = EvolutionNode(
            id = 4,
            name = "charmander",
            methods = emptyList(),
            children = listOf(leaf(5, "charmeleon", EvolutionMethod.Level(16))),
        )
        setSection(charmander)
        rule.onNode(stage("Charmeleon") and label("Level 16")).assertExists()
    }

    @Test
    fun methodLabels_tradeHoldingItem() {
        val onix = EvolutionNode(
            id = 95,
            name = "onix",
            methods = emptyList(),
            children = listOf(leaf(208, "steelix", EvolutionMethod.Trade(heldItem = "metal-coat"))),
        )
        setSection(onix)
        rule.onNode(stage("Steelix") and label("Trade holding Metal Coat")).assertExists()
    }

    @Test
    fun methodLabels_unknownTriggerFallsBackToDisplayName() {
        val kubfu = EvolutionNode(
            id = 891,
            name = "kubfu",
            methods = emptyList(),
            children = listOf(leaf(892, "urshifu", EvolutionMethod.Other("tower-of-darkness"))),
        )
        setSection(kubfu)
        rule.onNode(stage("Urshifu") and label("Tower Of Darkness")).assertExists()
    }

    @Test
    fun stages_haveAtLeast48dpTouchTargets() {
        setSection(eevee)

        eeveelutions.forEach { name ->
            rule.onNode(stage(name))
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun atFontScale2_branchesWrapInsideScreenWidth() {
        setSection(eevee, fontScale = 2f)

        val rootWidth = rule.onRoot().fetchSemanticsNode().size.width
        eeveelutions.forEach { name -> rule.onNode(stage(name)).assertExists() }
        rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().forEach { node ->
            assertTrue(
                "Stage overflows screen width: ${node.boundsInRoot} > $rootWidth",
                node.boundsInRoot.left >= 0f && node.boundsInRoot.right <= rootWidth + 1f,
            )
        }
    }

    @Test
    fun darkTheme_rendersStages() {
        setSection(eevee, darkTheme = true)

        rule.onNode(stage("Vaporeon") and label("Use Water Stone")).assertExists()
    }

    // Sylveon is stage order 8: uncapped it waits 600 + 8 * 60 = 1080ms, capped 600 + 300 = 900ms.
    // With animator duration scale off, stages snap to full scale and this passes trivially.
    @Test
    fun lastEeveeBranch_startsAppearingWithinOneSecond() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val density = LocalDensity.current
            // Half density fits all nine stages in the window, so bounds are not clipped by the screen edge.
            CompositionLocalProvider(LocalDensity provides Density(density.density / 2, density.fontScale)) {
                PokidexTheme {
                    EvolutionChainSection(root = eevee, currentId = eevee.id, onPokemonClick = { _, _ -> })
                }
            }
        }

        rule.mainClock.advanceTimeBy(LAST_STAGE_DEADLINE_MS)

        // graphicsLayer scale is applied to boundsInRoot, so width 0 means the stage has not started.
        val width = rule.onNode(stage("Sylveon")).fetchSemanticsNode().boundsInRoot.width
        assertTrue("Sylveon still at scale 0 after ${LAST_STAGE_DEADLINE_MS}ms", width > 0f)
    }
}
