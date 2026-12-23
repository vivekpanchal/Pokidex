package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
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
import kotlinx.coroutines.delay

private val ARTWORK_SIZE = 72.dp
private val STAGE_MAX_WIDTH = 160.dp

// Keeps the last of many branches (e.g. Eevee) within STAT_FILL_MS + 300ms of the section starting.
private const val MAX_STAGGER_MS = 300

/**
 * Evolution tree rooted at [root]. Branches (e.g. Eevee) wrap in a [FlowRow] under their parent.
 * [onPokemonClick] receives the id and api name of a tapped stage; the [currentId] stage is not clickable.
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
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        EvolutionTree(node = root, currentId = currentId, onPokemonClick = onPokemonClick, order = 0)
    }
}

@Composable
private fun EvolutionTree(
    node: EvolutionNode,
    currentId: Int,
    onPokemonClick: (String, String) -> Unit,
    order: Int,
    showArrow: Boolean = false,
) {
    val spacing = MaterialTheme.spacing
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        EvolutionStage(
            node = node,
            isCurrent = node.id == currentId,
            showArrow = showArrow,
            order = order,
            onClick = { onPokemonClick(node.id.toString(), node.name) },
        )
        if (node.children.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.s, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(spacing.s),
            ) {
                node.children.forEachIndexed { index, child ->
                    EvolutionTree(
                        node = child,
                        currentId = currentId,
                        onPokemonClick = onPokemonClick,
                        order = order + 1 + index,
                        showArrow = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun EvolutionStage(
    node: EvolutionNode,
    isCurrent: Boolean,
    showArrow: Boolean,
    order: Int,
    onClick: () -> Unit,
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
        modifier = Modifier.graphicsLayer {
            scaleX = progress.value
            scaleY = progress.value
            alpha = progress.value.coerceIn(0f, 1f)
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Arrow sits outside the highlight so it always draws primary on the surface (contrast).
        if (showArrow) {
            Text(
                text = "↓",
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Column(
            modifier = Modifier
                .widthIn(min = spacing.touchTarget, max = STAGE_MAX_WIDTH)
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
                .padding(spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                if (methods.isNotEmpty()) {
                    Text(
                        text = methods.joinToString("\n"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCurrent) contentColor else colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                PokemonArtwork(
                    url = artworkUrl(node.id.toString()),
                    contentDescription = null,
                    modifier = Modifier.size(ARTWORK_SIZE),
                )
                Text(text = name, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCurrent) contentColor else colors.onSurfaceVariant,
                )
            }
        }
    }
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

private fun previewLeaf(id: Int, name: String, method: EvolutionMethod) =
    EvolutionNode(id = id, name = name, methods = listOf(method), children = emptyList())

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun EvolutionChainSectionPreview() {
    val charmander = EvolutionNode(
        id = 4,
        name = "charmander",
        methods = emptyList(),
        children = listOf(
            EvolutionNode(
                id = 5,
                name = "charmeleon",
                methods = listOf(EvolutionMethod.Level(16)),
                children = listOf(previewLeaf(6, "charizard", EvolutionMethod.Level(36))),
            ),
        ),
    )
    val eevee = EvolutionNode(
        id = 133,
        name = "eevee",
        methods = emptyList(),
        children = listOf(
            previewLeaf(134, "vaporeon", EvolutionMethod.UseItem("water-stone")),
            previewLeaf(196, "espeon", EvolutionMethod.Friendship(timeOfDay = "day")),
            previewLeaf(208, "steelix", EvolutionMethod.Trade(heldItem = "metal-coat")),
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
                EvolutionChainSection(
                    root = EvolutionNode(128, "tauros", emptyList(), emptyList()),
                    currentId = 128,
                    onPokemonClick = { _, _ -> },
                )
            }
        }
    }
}
