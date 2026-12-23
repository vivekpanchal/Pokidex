package com.vivek.pokidex.presentation.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vivek.pokidex.domain.model.EvolutionMethod
import com.vivek.pokidex.domain.model.EvolutionNode
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Longer than the stat fill delay + 9 stage staggers + spring settle, so every stage is at full scale.
private const val STAGE_SETTLE_MS = 5_000L

// The last Eevee branch must start appearing within one second of the section starting.
private const val LAST_STAGE_DEADLINE_MS = 1_000L

// 360dp phone minus screen padding s (2 * 8) and SectionCard padding m (2 * 16).
private val SECTION_WIDTH = 312.dp

// Tray leaf spacing (spacing.xs).
private val TRAY_GAP = 4.dp

// The leaf that crosses the tray end must have its centre this close to it, as a fraction of the leaf width.
private const val PEEK_TOLERANCE = 0.25f

// Rounding slack for comparing float bounds.
private const val EPSILON_PX = 1f

@RunWith(AndroidJUnit4::class)
class EvolutionChainSectionTest {

    @get:Rule
    val rule = createComposeRule()

    private lateinit var screenScroll: ScrollState

    private val eeveelutions = listOf(
        "Vaporeon", "Jolteon", "Flareon", "Espeon", "Umbreon", "Leafeon", "Glaceon", "Sylveon",
    )

    private val eevee = eeveeWith(leaf(470, "leafeon", EvolutionMethod.UseItem("leaf-stone")))

    private val charmander = EvolutionNode(
        id = 4,
        name = "charmander",
        methods = emptyList(),
        children = listOf(
            EvolutionNode(
                id = 5,
                name = "charmeleon",
                methods = listOf(EvolutionMethod.Level(16)),
                children = listOf(leaf(6, "charizard", EvolutionMethod.Level(36))),
            ),
        ),
    )

    private val wurmple = EvolutionNode(
        id = 265,
        name = "wurmple",
        methods = emptyList(),
        children = listOf(
            EvolutionNode(266, "silcoon", listOf(EvolutionMethod.Level(7)), listOf(leaf(267, "beautifly", EvolutionMethod.Level(10)))),
            EvolutionNode(268, "cascoon", listOf(EvolutionMethod.Level(7)), listOf(leaf(269, "dustox", EvolutionMethod.Level(10)))),
        ),
    )

    private fun eeveeWith(leafeon: EvolutionNode) = EvolutionNode(
        id = 133,
        name = "eevee",
        methods = emptyList(),
        children = listOf(
            leaf(134, "vaporeon", EvolutionMethod.UseItem("water-stone")),
            leaf(135, "jolteon", EvolutionMethod.UseItem("thunder-stone")),
            leaf(136, "flareon", EvolutionMethod.UseItem("fire-stone")),
            leaf(196, "espeon", EvolutionMethod.Friendship(timeOfDay = "day")),
            leaf(197, "umbreon", EvolutionMethod.Friendship(timeOfDay = "night")),
            leafeon,
            leaf(471, "glaceon", EvolutionMethod.UseItem("ice-stone")),
            leaf(700, "sylveon", EvolutionMethod.KnowsMoveType("fairy")),
        ),
    )

    private fun leaf(id: Int, name: String, vararg methods: EvolutionMethod) =
        EvolutionNode(id = id, name = name, methods = methods.toList(), children = emptyList())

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

    // Unclipped bounds: a stage cut by its scrolling row still reports its full extent.
    private fun bounds(matcher: SemanticsMatcher): Rect {
        val node = rule.onNode(matcher).fetchSemanticsNode()
        return Rect(node.positionInRoot, node.size.toSize())
    }

    private fun px(dp: Dp) = with(rule.density) { dp.toPx() }

    private fun rootWidth() = rule.onRoot().fetchSemanticsNode().size.width.toFloat()

    private fun clickableNamesInTreeOrder() = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().map {
        it.config[SemanticsProperties.ContentDescription].first().substringBefore(",")
    }

    private fun setSection(
        root: EvolutionNode,
        currentId: Int = root.id,
        fontScale: Float = 1f,
        darkTheme: Boolean = false,
        width: Dp? = null,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        onPokemonClick: (String, String) -> Unit = { _, _ -> },
    ) {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = fontScale),
                LocalLayoutDirection provides layoutDirection,
            ) {
                PokidexTheme(darkTheme = darkTheme) {
                    screenScroll = rememberScrollState()
                    // The detail screen scrolls; mirror that so tall content stays reachable.
                    Column(Modifier.verticalScroll(screenScroll)) {
                        EvolutionChainSection(
                            root = root,
                            currentId = currentId,
                            onPokemonClick = onPokemonClick,
                            modifier = if (width == null) Modifier else Modifier.width(width),
                        )
                    }
                }
            }
        }
        // Stages pop in from scale 0; let them finish so bounds and clicks are real.
        rule.mainClock.advanceTimeBy(STAGE_SETTLE_MS)
        rule.waitForIdle()
    }

    private fun assertInside(name: String, rect: Rect, left: Float, right: Float) {
        assertTrue(
            "$name at [${rect.left}, ${rect.right}] is outside [$left, $right]",
            rect.left >= left - EPSILON_PX && rect.right <= right + EPSILON_PX,
        )
    }

    private fun assertEveryStageReachable(names: List<String>) {
        val width = rootWidth()
        names.forEach { name ->
            rule.onNode(label(name)).performScrollTo()
            rule.waitForIdle()
            assertInside(name, bounds(label(name)), 0f, width)
        }
    }

    // Eevee at the given section width: base first, leaves in order, and a leaf centred on the tray end.
    private fun assertTrayPeeksNextStage(sectionWidth: Dp) {
        val base = bounds(label("Eevee"))
        val leaves = eeveelutions.map { bounds(stage(it)) }
        assertTrue("Base is not at the start at $sectionWidth", leaves.all { base.right <= it.left })
        assertTrue("Tray out of order at $sectionWidth", leaves.zipWithNext().all { (a, b) -> a.right <= b.left })
        val trayEnd = px(sectionWidth)
        val crossing = leaves.firstOrNull { it.left < trayEnd && it.right > trayEnd }
        assertTrue("No tray stage crosses the tray end at $sectionWidth", crossing != null)
        // Stage bounds sit centred in their leaf, so the leaf width is the stage pitch minus the gap.
        val leafWidth = leaves[1].center.x - leaves[0].center.x - px(TRAY_GAP)
        val offset = abs(crossing?.center?.x?.minus(trayEnd) ?: Float.MAX_VALUE)
        assertTrue(
            "Leaf centre is $offset px from the tray end at $sectionWidth, leaf width $leafWidth",
            offset <= PEEK_TOLERANCE * leafWidth,
        )
    }

    @Test
    fun splitChain_givesPrefixAndBranches() {
        val straight = splitChain(charmander)
        assertEquals(listOf("charmander", "charmeleon", "charizard"), straight.prefix.map { it.name })
        assertTrue(straight.branches.isEmpty())

        val eeveeLayout = splitChain(eevee)
        assertEquals(listOf("eevee"), eeveeLayout.prefix.map { it.name })
        assertEquals(eeveelutions.map { listOf(it.lowercase()) }, eeveeLayout.branches.map { b -> b.map { it.name } })

        val wurmpleLayout = splitChain(wurmple)
        assertEquals(listOf("wurmple"), wurmpleLayout.prefix.map { it.name })
        assertEquals(
            listOf(listOf("silcoon", "beautifly"), listOf("cascoon", "dustox")),
            wurmpleLayout.branches.map { b -> b.map { it.name } },
        )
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
        val chain = EvolutionNode(
            id = 4,
            name = "charmander",
            methods = emptyList(),
            children = listOf(leaf(5, "charmeleon", EvolutionMethod.Level(16))),
        )
        setSection(chain)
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
    fun darkTheme_rendersStages() {
        setSection(eevee, darkTheme = true)

        rule.onNode(stage("Vaporeon") and label("Use Water Stone")).assertExists()
    }

    @Test
    fun charmanderChain_isOneRowWithMethodsUnderArrows() {
        setSection(charmander)

        val first = bounds(label("Charmander"))
        val second = bounds(label("Charmeleon"))
        val third = bounds(label("Charizard"))
        assertTrue("Stages out of order", first.right <= second.left && second.right <= third.left)
        assertEquals(first.center.y, second.center.y, EPSILON_PX)
        assertEquals(second.center.y, third.center.y, EPSILON_PX)

        val level16 = bounds(hasText("Level 16"))
        val level36 = bounds(hasText("Level 36"))
        assertTrue("Level 16 not between stages 1 and 2", level16.center.x in first.right..second.left)
        assertTrue("Level 36 not between stages 2 and 3", level36.center.x in second.right..third.left)
    }

    @Test
    fun charmanderChain_fitsIn312dpWithoutScrolling() {
        setSection(charmander, width = SECTION_WIDTH)

        val right = px(SECTION_WIDTH)
        listOf("Charmander", "Charmeleon", "Charizard").forEach { name ->
            assertInside(name, bounds(label(name)), 0f, right)
        }
    }

    @Test
    fun atFontScale2_everyCharmanderStageIsReachable() {
        setSection(charmander, fontScale = 2f)
        assertEveryStageReachable(listOf("Charmander", "Charmeleon", "Charizard"))
    }

    @Test
    fun atFontScale2_everyEeveeStageIsReachable() {
        setSection(eevee, fontScale = 2f)
        assertEveryStageReachable(listOf("Eevee") + eeveelutions)
    }

    @Test
    fun atFontScale2_everyWurmpleStageIsReachable() {
        setSection(wurmple, fontScale = 2f)
        assertEveryStageReachable(listOf("Wurmple", "Silcoon", "Beautifly", "Cascoon", "Dustox"))
    }

    // Only method labels expose GetTextLayoutResult: stage names sit under clearAndSetSemantics.
    @Test
    fun atFontScale2_methodLabelsBreakOnlyBetweenWords() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                PokidexTheme {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        listOf(charmander, eevee, wurmple).forEach {
                            EvolutionChainSection(root = it, currentId = it.id, onPokemonClick = { _, _ -> })
                        }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(STAGE_SETTLE_MS)
        rule.waitForIdle()

        val labels = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult))
            .fetchSemanticsNodes()
        assertTrue("No method labels found", labels.isNotEmpty())
        labels.forEach { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            val layout = results.single()
            val text = layout.layoutInput.text.text
            (0 until layout.lineCount - 1).forEach { line ->
                val last = text[layout.getLineEnd(line) - 1]
                assertTrue(
                    "\"$text\" breaks inside a word at line $line",
                    last == ' ' || last == '\n',
                )
            }
        }
    }

    @Test
    fun eevee_trayStartsAfterBaseAndPeeksNextStage() {
        var sectionWidth by mutableStateOf(SECTION_WIDTH)
        rule.setContent {
            PokidexTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    // The horizontal scroll lifts the window's width cap so wide sections keep their size.
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        EvolutionChainSection(
                            root = eevee,
                            currentId = eevee.id,
                            onPokemonClick = { _, _ -> },
                            modifier = Modifier.width(sectionWidth),
                        )
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(STAGE_SETTLE_MS)
        rule.waitForIdle()

        ((280..600 step 4).map { it.dp } + 363.dp).forEach { width ->
            sectionWidth = width
            rule.waitForIdle()
            assertTrayPeeksNextStage(width)
        }
    }

    @Test
    fun multiMethodStage_showsFirstMethodAndMoreCount_andFullTalkBackLabel() {
        val leafeon = leaf(
            470,
            "leafeon",
            EvolutionMethod.AtLocation("eterna-forest"),
            EvolutionMethod.AtLocation("pinwheel-forest"),
            EvolutionMethod.AtLocation("kalos-route-20"),
            EvolutionMethod.UseItem("leaf-stone"),
        )
        setSection(eeveeWith(leafeon))

        rule.onNode(hasText("At Eterna Forest", substring = true) and hasText("+3 more", substring = true))
            .assertExists()
        rule.onAllNodes(hasText("At Pinwheel Forest", substring = true)).assertCountEquals(0)
        rule.onNode(
            stage("Leafeon") and label("At Eterna Forest") and label("At Pinwheel Forest") and
                label("At Kalos Route 20") and label("Use Leaf Stone"),
        ).assertExists()
    }

    @Test
    fun wurmple_hasOneRowPerBranch() {
        setSection(wurmple)

        val base = bounds(label("Wurmple"))
        val silcoon = bounds(stage("Silcoon"))
        val beautifly = bounds(stage("Beautifly"))
        val cascoon = bounds(stage("Cascoon"))
        val dustox = bounds(stage("Dustox"))
        assertTrue("Wurmple is not at the start", base.right <= silcoon.left && base.right <= cascoon.left)
        assertTrue("Silcoon not before Beautifly", silcoon.right <= beautifly.left)
        assertTrue("Cascoon not before Dustox", cascoon.right <= dustox.left)
        assertEquals(silcoon.center.y, beautifly.center.y, EPSILON_PX)
        assertEquals(cascoon.center.y, dustox.center.y, EPSILON_PX)
        assertTrue("Branch rows overlap vertically", silcoon.bottom <= cascoon.top)
    }

    @Test
    fun currentStageInTray_isVisibleOnOpen_withoutScrollingTheScreen() {
        setSection(eevee, currentId = 700, width = SECTION_WIDTH)

        assertInside("Sylveon", bounds(label("Sylveon")), 0f, px(SECTION_WIDTH))
        assertEquals(0, screenScroll.value)
    }

    @Test
    fun currentStageAtFontScale2_isVisibleOnOpen_withoutScrollingTheScreen() {
        setSection(charmander, currentId = 6, fontScale = 2f)

        assertInside("Charizard", bounds(label("Charizard")), 0f, rootWidth())
        assertEquals(0, screenScroll.value)
    }

    @Test
    fun rtl_chainRunsRightToLeft_andCurrentStageIsVisible() {
        setSection(charmander, currentId = 6, fontScale = 2f, layoutDirection = LayoutDirection.Rtl)

        val first = bounds(label("Charmander"))
        val second = bounds(label("Charmeleon"))
        val third = bounds(label("Charizard"))
        assertTrue("RTL order wrong", first.left > second.left && second.left > third.left)
        assertInside("Charizard", third, 0f, rootWidth())
    }

    @Test
    fun eevee_clickableStagesFollowEvolutionOrderInSemanticsTree() {
        setSection(eevee)
        assertEquals(eeveelutions, clickableNamesInTreeOrder())
    }

    @Test
    fun wurmple_clickableStagesFollowEvolutionOrder_andRowsAreTraversalGroups() {
        setSection(wurmple)

        assertEquals(listOf("Silcoon", "Beautifly", "Cascoon", "Dustox"), clickableNamesInTreeOrder())
        // Section, outer row and the two branch rows.
        val groups = rule.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.IsTraversalGroup, true))
            .fetchSemanticsNodes().size
        assertTrue("Expected at least 4 traversal groups, got $groups", groups >= 4)
    }

    // Sylveon is stage order 8: uncapped it waits 600 + 8 * 60 = 1080ms, capped 600 + 300 = 900ms.
    // With animator duration scale off, stages snap to full scale and this passes trivially.
    @Test
    fun lastEeveeBranch_startsAppearingWithinOneSecond() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val density = LocalDensity.current
            // A third of the density makes the window wide enough for the tray to show all 8 leaves,
            // so Sylveon is not clipped by the tray edge.
            CompositionLocalProvider(LocalDensity provides Density(density.density / 3, density.fontScale)) {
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
