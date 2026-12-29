package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vivek.pokidex.R
import com.vivek.pokidex.data.remote.models.artworkUrl
import com.vivek.pokidex.data.remote.models.displayName
import com.vivek.pokidex.data.remote.models.formatDexNumber
import com.vivek.pokidex.domain.model.EvolutionMethod
import com.vivek.pokidex.domain.model.EvolutionNode
import com.vivek.pokidex.presentation.ui.theme.Motion
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.rememberAnimationsEnabled
import com.vivek.pokidex.presentation.ui.theme.spacing
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val ARTWORK_SIZE = 56.dp

// Keeps the 3-stage chain + 2 arrows inside the 312dp the detail screen gives the section.
private val ARROW_METHOD_WIDTH = 44.dp

// Minimum tray leaf width; trayLeafWidth sizes leaves from it so the Eevee tray never ends on a leaf boundary.
private val LEAF_WIDTH = 80.dp

private val WHITESPACE = Regex("\\s+")

// Keeps the last of many branches (e.g. Eevee) within STAT_FILL_MS + 300ms of the section starting.
private const val MAX_STAGGER_MS = 300

/** [prefix] runs from the root to the first node with several children; [branches] are the paths below it. */
internal data class ChainLayout(
    val prefix: List<EvolutionNode>,
    val branches: List<List<EvolutionNode>>,
)

internal fun splitChain(root: EvolutionNode): ChainLayout {
    val prefix = mutableListOf(root)
    while (prefix.last().children.size == 1) prefix += prefix.last().children.first()
    return ChainLayout(prefix = prefix, branches = prefix.last().children.flatMap { paths(it) })
}

// shortcut: nested re-branching repeats the shared stage, upgrade if real data needs it
private fun paths(node: EvolutionNode): List<List<EvolutionNode>> =
    if (node.children.isEmpty()) {
        listOf(listOf(node))
    } else {
        node.children.flatMap { child -> paths(child).map { listOf(node) + it } }
    }

/**
 * Evolution chain rooted at [root], laid out start to end. A straight chain is one scrolling row;
 * single-stage branches (e.g. Eevee) sit in a swipeable tray; longer branches (e.g. Wurmple) get one row each.
 * [onPokemonClick] receives the id and api name of a tapped stage; the [currentId] stage is not clickable
 * and is scrolled into view inside its row.
 */
@Composable
fun EvolutionChainSection(
    root: EvolutionNode,
    currentId: Int,
    onPokemonClick: (id: String, name: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (root.children.isEmpty()) {
        Text(
            text = stringResource(R.string.evolution_none),
            style = MaterialTheme.typography.bodyLarge,
            modifier = modifier,
        )
        return
    }
    val chain = remember(root) { splitChain(root) }
    val spacing = MaterialTheme.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { isTraversalGroup = true },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (chain.branches.isEmpty()) {
            ScrollingRow { markCurrent ->
                ChainStages(chain.prefix, firstOrder = 0, currentId, onPokemonClick, markCurrent, leadingArrow = false)
            }
            return@Column
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { isTraversalGroup = true },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChainStages(chain.prefix, firstOrder = 0, currentId, onPokemonClick, Modifier, leadingArrow = false)
            if (chain.branches.all { it.size == 1 }) {
                ArrowWithMethod(methods = emptyList())
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val leafWidth = trayLeafWidth(trayWidth = maxWidth, padding = spacing.xs, gap = spacing.xs)
                    ScrollingRow(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            // SectionCard is surfaceVariant already, so the tray steps to surface.
                            .background(MaterialTheme.colorScheme.surface),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.Bottom,
                        contentPadding = spacing.xs,
                    ) { markCurrent ->
                        chain.branches.forEachIndexed { index, branch ->
                            val node = branch.first()
                            val isCurrent = node.id == currentId
                            TrayLeaf(
                                node = node,
                                isCurrent = isCurrent,
                                order = chain.prefix.size + index,
                                onClick = { onPokemonClick(node.id.toString(), node.name) },
                                leafWidth = leafWidth,
                                modifier = if (isCurrent) markCurrent else Modifier,
                            )
                        }
                    }
                }
            } else {
                val starts = chain.branches.runningFold(chain.prefix.size) { acc, branch -> acc + branch.size }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.s),
                ) {
                    chain.branches.forEachIndexed { index, branch ->
                        ScrollingRow { markCurrent ->
                            ChainStages(branch, starts[index], currentId, onPokemonClick, markCurrent, leadingArrow = true)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Horizontally scrolling traversal group. [content] receives a modifier to put on the current stage's
 * direct child of this row; the row then scrolls that child to its start edge once, without
 * bringIntoView, so the detail screen's vertical scroll stays put.
 */
@Composable
private fun ScrollingRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    contentPadding: Dp = 0.dp,
    content: @Composable (markCurrent: Modifier) -> Unit,
) {
    val scroll = rememberScrollState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var target by remember { mutableStateOf<Int?>(null) }
    val markCurrent = Modifier.onPlaced { coordinates ->
        val x = coordinates.positionInParent().x.roundToInt()
        val rowWidth = coordinates.parentLayoutCoordinates?.size?.width ?: 0
        // Scroll value 0 is the start edge, which is the right edge in RTL.
        target = if (rtl) rowWidth - x - coordinates.size.width else x
    }
    LaunchedEffect(target) {
        target?.let { scroll.scrollTo(it.coerceIn(0, scroll.maxValue)) }
    }
    Row(
        modifier = modifier
            .semantics { isTraversalGroup = true }
            .horizontalScroll(scroll)
            .padding(contentPadding),
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = verticalAlignment,
    ) {
        content(markCurrent)
    }
}

/** Emits stage, arrow, stage, ... into the enclosing row, in evolution order. */
@Composable
private fun ChainStages(
    nodes: List<EvolutionNode>,
    firstOrder: Int,
    currentId: Int,
    onPokemonClick: (String, String) -> Unit,
    markCurrent: Modifier,
    leadingArrow: Boolean,
) {
    nodes.forEachIndexed { index, node ->
        if (leadingArrow || index > 0) ArrowWithMethod(methods = node.methods)
        val isCurrent = node.id == currentId
        EvolutionStage(
            node = node,
            isCurrent = isCurrent,
            order = firstOrder + index,
            onClick = { onPokemonClick(node.id.toString(), node.name) },
            modifier = if (isCurrent) markCurrent else Modifier,
        )
    }
}

@Composable
private fun ArrowWithMethod(methods: List<EvolutionMethod>) {
    val summary = methodSummary(methods)
    // Arrow sits outside the stage highlight so it always draws primary on the card (contrast).
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        if (summary != null) MethodText(text = summary, maxWidth = ARROW_METHOD_WIDTH)
    }
}

/**
 * Leaf width that puts the centre of one leaf on the tray's end edge, so the next leaf is always partly visible.
 * [LEAF_WIDTH] is the minimum; leaves grow (up to about 1.67x) to absorb the remainder.
 */
private fun trayLeafWidth(trayWidth: Dp, padding: Dp, gap: Dp): Dp {
    val usable = trayWidth - padding
    val full = ((usable - LEAF_WIDTH / 2) / (LEAF_WIDTH + gap)).toInt().coerceAtLeast(1)
    return (usable - gap * full) / (full + 0.5f)
}

@Composable
private fun TrayLeaf(
    node: EvolutionNode,
    isCurrent: Boolean,
    order: Int,
    onClick: () -> Unit,
    leafWidth: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.widthIn(min = leafWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs),
    ) {
        methodSummary(node.methods)?.let { MethodText(text = it, maxWidth = LEAF_WIDTH) }
        EvolutionStage(node = node, isCurrent = isCurrent, order = order, onClick = onClick)
    }
}

/**
 * Wraps at [maxWidth] but is never narrower than its widest word, so lines break only between words
 * and large text widens the (scrolling) row instead.
 */
// The stage's contentDescription already reads every method, so TalkBack skips this text.
@Composable
private fun MethodText(text: String, maxWidth: Dp, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelSmall
    val measurer = rememberTextMeasurer()
    val widestWord = remember(text, style, measurer) {
        text.split(WHITESPACE).filter { it.isNotEmpty() }.maxOfOrNull { measurer.measure(it, style).size.width } ?: 0
    }
    Text(
        text = text,
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints(maxWidth = maxOf(maxWidth.roundToPx(), widestWord)))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .semantics { hideFromAccessibility() },
    )
}

@Composable
private fun EvolutionStage(
    node: EvolutionNode,
    isCurrent: Boolean,
    order: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val name = displayName(node.name)
    val number = formatDexNumber(node.id)
    val methods = node.methods.map { methodLabel(it) }
    // TalkBack: "Vaporeon, Number 134, Use Water Stone".
    val description = (listOf(name, stringResource(R.string.dex_number_description, node.id.toString())) + methods)
        .joinToString(", ")
    val openLabel = stringResource(R.string.evolution_open, name)
    val currentLabel = stringResource(R.string.evolution_current)

    val animate = rememberAnimationsEnabled() && !LocalInspectionMode.current
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (!animate) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        delay((Motion.STAT_FILL_MS + minOf(order * Motion.CHIP_STAGGER_MS, MAX_STAGGER_MS)).toLong())
        progress.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        )
    }

    val contentColor = if (isCurrent) colors.onPrimaryContainer else colors.onSurface
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = progress.value
                scaleY = progress.value
                alpha = progress.value.coerceIn(0f, 1f)
            }
            .widthIn(min = spacing.touchTarget)
            .clip(shape)
            .background(if (isCurrent) colors.primaryContainer else Color.Transparent, shape)
            .then(
                if (isCurrent) {
                    Modifier
                } else {
                    Modifier.clickable(onClickLabel = openLabel, role = Role.Button, onClick = onClick)
                },
            )
            .clearAndSetSemantics {
                contentDescription = description
                if (isCurrent) {
                    selected = true
                    stateDescription = currentLabel
                }
            }
            .padding(horizontal = spacing.xxs, vertical = spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            PokemonArtwork(
                url = artworkUrl(node.id.toString()),
                contentDescription = null,
                modifier = Modifier.size(ARTWORK_SIZE),
            )
            // One line, never broken mid-word: large text widens the row, which scrolls.
            Text(text = name, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                color = if (isCurrent) contentColor else colors.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** First method label, plus "+N more" when there are several. Null when there is no method. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun methodSummary(methods: List<EvolutionMethod>): String? {
    val first = methods.firstOrNull() ?: return null
    val label = methodLabel(first)
    val more = methods.size - 1
    return if (more == 0) label else "$label\n" + pluralStringResource(R.plurals.evolution_more_methods, more, more)
}

@Composable
private fun methodLabel(method: EvolutionMethod): String {
    val base = when (method) {
        is EvolutionMethod.Level -> stringResource(R.string.evo_level, method.min)
        is EvolutionMethod.UseItem -> stringResource(R.string.evo_use_item, displayName(method.item))
        is EvolutionMethod.Trade -> when {
            method.heldItem != null -> stringResource(R.string.evo_trade_holding, displayName(method.heldItem))
            method.forSpecies != null -> stringResource(R.string.evo_trade_for, displayName(method.forSpecies))
            else -> stringResource(R.string.evo_trade)
        }
        is EvolutionMethod.Friendship -> stringResource(R.string.evo_high_friendship)
        is EvolutionMethod.Affection -> stringResource(R.string.evo_high_affection)
        is EvolutionMethod.KnowsMove -> stringResource(R.string.evo_knows_move, displayName(method.move))
        is EvolutionMethod.KnowsMoveType -> stringResource(R.string.evo_knows_move_type, displayName(method.type))
        is EvolutionMethod.AtLocation -> stringResource(R.string.evo_location, displayName(method.location))
        is EvolutionMethod.LevelUp -> stringResource(R.string.evo_level_up)
        is EvolutionMethod.Other -> stringResource(R.string.evo_other, displayName(method.trigger))
    }
    val time = when (val t = method.timeOfDay) {
        null -> null
        "day" -> stringResource(R.string.evo_day)
        "night" -> stringResource(R.string.evo_night)
        else -> displayName(t)
    }
    return if (time == null) base else "$base, $time"
}

private fun previewNode(id: Int, name: String, vararg methods: EvolutionMethod, children: List<EvolutionNode> = emptyList()) =
    EvolutionNode(id = id, name = name, methods = methods.toList(), children = children)

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun EvolutionChainSectionPreview() {
    val charmander = previewNode(
        4,
        "charmander",
        children = listOf(
            previewNode(
                5,
                "charmeleon",
                EvolutionMethod.Level(16),
                children = listOf(previewNode(6, "charizard", EvolutionMethod.Level(36))),
            ),
        ),
    )
    val eevee = previewNode(
        133,
        "eevee",
        children = listOf(
            previewNode(134, "vaporeon", EvolutionMethod.UseItem("water-stone")),
            previewNode(135, "jolteon", EvolutionMethod.UseItem("thunder-stone")),
            previewNode(136, "flareon", EvolutionMethod.UseItem("fire-stone")),
            previewNode(196, "espeon", EvolutionMethod.Friendship(timeOfDay = "day")),
            previewNode(197, "umbreon", EvolutionMethod.Friendship(timeOfDay = "night")),
            previewNode(
                470,
                "leafeon",
                EvolutionMethod.AtLocation("eterna-forest"),
                EvolutionMethod.AtLocation("pinwheel-forest"),
                EvolutionMethod.AtLocation("kalos-route-20"),
                EvolutionMethod.UseItem("leaf-stone"),
            ),
            previewNode(471, "glaceon", EvolutionMethod.UseItem("ice-stone")),
            previewNode(700, "sylveon", EvolutionMethod.KnowsMoveType("fairy")),
        ),
    )
    val wurmple = previewNode(
        265,
        "wurmple",
        children = listOf(
            previewNode(
                266,
                "silcoon",
                EvolutionMethod.Level(7),
                children = listOf(previewNode(267, "beautifly", EvolutionMethod.Level(10))),
            ),
            previewNode(
                268,
                "cascoon",
                EvolutionMethod.Level(7),
                children = listOf(previewNode(269, "dustox", EvolutionMethod.Level(10))),
            ),
        ),
    )
    PokidexTheme {
        Surface {
            Column(
                modifier = Modifier.padding(MaterialTheme.spacing.m),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.l),
            ) {
                EvolutionChainSection(root = charmander, currentId = 5, onPokemonClick = { _, _ -> })
                EvolutionChainSection(root = eevee, currentId = 133, onPokemonClick = { _, _ -> })
                EvolutionChainSection(root = wurmple, currentId = 266, onPokemonClick = { _, _ -> })
                EvolutionChainSection(root = previewNode(128, "tauros"), currentId = 128, onPokemonClick = { _, _ -> })
            }
        }
    }
}
