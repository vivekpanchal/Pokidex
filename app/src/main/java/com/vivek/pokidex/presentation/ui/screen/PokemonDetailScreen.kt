package com.vivek.pokidex.presentation.ui.screen

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vivek.pokidex.R
import com.vivek.pokidex.data.remote.models.AbilitySlot
import com.vivek.pokidex.data.remote.models.NamedResource
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.StatSlot
import com.vivek.pokidex.data.remote.models.TypeSlot
import com.vivek.pokidex.data.remote.models.artworkUrl
import com.vivek.pokidex.data.remote.models.displayName
import com.vivek.pokidex.data.remote.models.formatDexNumber
import com.vivek.pokidex.data.remote.models.heightMetres
import com.vivek.pokidex.data.remote.models.idFromUrl
import com.vivek.pokidex.data.remote.models.sortedTypes
import com.vivek.pokidex.data.remote.models.statLabelRes
import com.vivek.pokidex.data.remote.models.weightKg
import com.vivek.pokidex.domain.model.EvolutionMethod
import com.vivek.pokidex.domain.model.EvolutionNode
import com.vivek.pokidex.domain.model.SpeciesInfo
import com.vivek.pokidex.domain.model.TypeMatchups
import com.vivek.pokidex.presentation.ui.components.EvolutionChainSection
import com.vivek.pokidex.presentation.ui.components.LoadingIndicator
import com.vivek.pokidex.presentation.ui.components.PokedexShell
import com.vivek.pokidex.presentation.ui.components.PokemonArtwork
import com.vivek.pokidex.presentation.ui.components.ScanReveal
import com.vivek.pokidex.presentation.ui.components.StatBar
import com.vivek.pokidex.presentation.ui.components.StatusMessage
import com.vivek.pokidex.presentation.ui.components.TypeBackground
import com.vivek.pokidex.presentation.ui.components.TypeChip
import com.vivek.pokidex.presentation.ui.components.TypeMatchupSection
import com.vivek.pokidex.presentation.ui.components.TypewriterText
import com.vivek.pokidex.presentation.ui.theme.Motion
import com.vivek.pokidex.presentation.ui.theme.PokemonType
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.ShellRedDark
import com.vivek.pokidex.presentation.ui.theme.spacing
import com.vivek.pokidex.presentation.viewModel.DetailUiState
import com.vivek.pokidex.presentation.viewModel.PokemonDetailViewModel
import com.vivek.pokidex.presentation.viewModel.SectionState

private val ARTWORK_SIZE = 240.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PokemonDetailScreen(
    id: String,
    name: String,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onPokemonClick: (id: String, name: String) -> Unit,
    viewModel: PokemonDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    PokemonDetailContent(
        id = id,
        name = name,
        state = state,
        onRetry = viewModel::retry,
        onRetrySpecies = viewModel::retrySpecies,
        onRetryMatchups = viewModel::retryMatchups,
        onRetryEvolution = viewModel::retryEvolution,
        onBack = onBack,
        onPokemonClick = onPokemonClick,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
}

/**
 * Stateless detail. [id] and [name] come from the nav args, so the artwork and name render (and the
 * shared transition lands) before the detail loads or when it fails.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PokemonDetailContent(
    id: String,
    name: String,
    state: DetailUiState,
    onRetry: () -> Unit,
    onRetrySpecies: () -> Unit,
    onRetryMatchups: () -> Unit,
    onRetryEvolution: () -> Unit,
    onBack: () -> Unit,
    onPokemonClick: (id: String, name: String) -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    val detail = (state.detail as? SectionState.Success)?.data
    // Saved, so the scan plays once and not again after rotation. Previews start revealed.
    var revealed by rememberSaveable { mutableStateOf(false) }
    val inspection = LocalInspectionMode.current
    val showBody = revealed || inspection
    // Not saved: after rotation the end state shows without replaying the intro animations.
    var playIntro by remember { mutableStateOf(false) }
    val loading = state.detail is SectionState.Loading ||
        detail != null && (
            state.species is SectionState.Loading ||
                state.matchups is SectionState.Loading ||
                state.evolution is SectionState.Loading
            )

    PokedexShell(
        title = stringResource(R.string.app_title),
        modifier = modifier,
        lensActive = loading,
        navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.size(spacing.touchTarget)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.m),
        ) {
            ArtworkStage(
                id = id,
                name = name,
                type = detail?.types?.sortedTypes()?.firstOrNull()?.let { PokemonType.fromApiName(it.type.name) },
                scan = detail != null && !showBody,
                onScanFinished = {
                    revealed = true
                    playIntro = true
                },
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
            )
            when (val section = state.detail) {
                SectionState.Loading -> LoadingIndicator()
                SectionState.Error -> StatusMessage(
                    title = stringResource(R.string.detail_error_title),
                    body = stringResource(R.string.detail_error_body),
                    onRetry = onRetry,
                )
                is SectionState.Success -> if (showBody) {
                    DetailBody(
                        detail = section.data,
                        species = state.species,
                        matchups = state.matchups,
                        evolution = state.evolution,
                        playIntro = playIntro,
                        onRetrySpecies = onRetrySpecies,
                        onRetryMatchups = onRetryMatchups,
                        onRetryEvolution = onRetryEvolution,
                        onPokemonClick = onPokemonClick,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ArtworkStage(
    id: String,
    name: String,
    type: PokemonType?,
    scan: Boolean,
    onScanFinished: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
) {
    val stage by animateColorAsState(type?.container ?: MaterialTheme.colorScheme.surfaceVariant, label = "stage")
    val onStage by animateColorAsState(type?.onContainer ?: MaterialTheme.colorScheme.onSurfaceVariant, label = "onStage")
    val title = displayName(name)
    val dexNumber = id.toIntOrNull()?.let(::formatDexNumber) ?: "#$id"
    val dexDescription = stringResource(R.string.dex_number_description, id)
    val contentPadding = MaterialTheme.spacing.m
    val contentPaddingPx = with(LocalDensity.current) { contentPadding.toPx() }
    // Top of the name inside the stage; the effect softens from here down. Read only when drawing.
    var textTopPx by remember { mutableFloatStateOf(Float.NaN) }
    with(sharedTransitionScope) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(stage),
        ) {
            if (type != null) {
                TypeBackground(type, Modifier.matchParentSize(), textTopPx = { textTopPx })
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ScanReveal(play = scan, onFinished = onScanFinished) {
                    PokemonArtwork(
                        url = artworkUrl(id),
                        contentDescription = stringResource(R.string.artwork_description, title),
                        modifier = Modifier
                            .sharedElement(rememberSharedContentState(key = "image-$id"), animatedVisibilityScope)
                            .widthIn(max = ARTWORK_SIZE)
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = onStage,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        // First in the chain: the laid-out position, not the shared-transition offset.
                        // positionInParent is inside the Column's padding, so add it to get stage coordinates.
                        .onPlaced { textTopPx = contentPaddingPx + it.positionInParent().y }
                        .sharedBounds(rememberSharedContentState(key = "name-$id"), animatedVisibilityScope)
                        .semantics { heading() },
                )
                Text(
                    text = dexNumber,
                    style = MaterialTheme.typography.titleMedium,
                    color = onStage,
                    modifier = Modifier.semantics { contentDescription = dexDescription },
                )
            }
        }
    }
}

@Composable
private fun DetailBody(
    detail: PokemonDetailResponse,
    species: SectionState<SpeciesInfo>,
    matchups: SectionState<TypeMatchups>,
    evolution: SectionState<EvolutionNode>,
    playIntro: Boolean,
    onRetrySpecies: () -> Unit,
    onRetryMatchups: () -> Unit,
    onRetryEvolution: () -> Unit,
    onPokemonClick: (id: String, name: String) -> Unit,
) {
    val spacing = MaterialTheme.spacing
    val types = detail.types.sortedTypes().map { PokemonType.fromApiName(it.type.name) }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.s, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(spacing.s),
    ) {
        types.forEachIndexed { index, type ->
            TypeChip(type = type, delayMillis = index * Motion.CHIP_STAGGER_MS)
        }
    }
    EntryCard(species, playIntro, onRetrySpecies)
    Measurements(detail)
    if (detail.abilities.isNotEmpty()) {
        AbilitiesCard(detail.abilities)
    }
    SectionCard {
        when (matchups) {
            SectionState.Loading -> SectionLoading()
            SectionState.Error -> SectionError(stringResource(R.string.matchups_error), onRetryMatchups)
            is SectionState.Success -> TypeMatchupSection(matchups.data)
        }
    }
    StatsCard(detail.stats, accent = types.firstOrNull() ?: PokemonType.UNKNOWN, playIntro = playIntro)
    SectionCard(heading = stringResource(R.string.evolution_heading)) {
        when (evolution) {
            SectionState.Loading -> SectionLoading()
            SectionState.Error -> SectionError(stringResource(R.string.evolution_error), onRetryEvolution)
            is SectionState.Success -> EvolutionChainSection(
                root = evolution.data,
                // Chain nodes carry species ids; forms (e.g. megas) map back to their species.
                currentId = detail.species?.url?.let { idFromUrl(it).toIntOrNull() } ?: detail.id,
                onPokemonClick = onPokemonClick,
            )
        }
    }
}

@Composable
private fun EntryCard(species: SectionState<SpeciesInfo>, playIntro: Boolean, onRetry: () -> Unit) {
    SectionCard(heading = stringResource(R.string.entry_heading)) {
        when (species) {
            SectionState.Loading -> SectionLoading()
            SectionState.Error -> SectionError(stringResource(R.string.entry_error), onRetry)
            is SectionState.Success -> {
                val info = species.data
                if (info.genus.isNotEmpty()) {
                    Column(Modifier.semantics(mergeDescendants = true) {}) {
                        Text(stringResource(R.string.category_heading), style = MaterialTheme.typography.labelMedium)
                        Text(info.genus, style = MaterialTheme.typography.titleLarge)
                    }
                }
                if (info.flavorText.isNotEmpty()) {
                    TypewriterText(
                        text = info.flavorText,
                        play = playIntro,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun Measurements(detail: PokemonDetailResponse) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.s),
    ) {
        MeasureTile(
            label = stringResource(R.string.height_label),
            value = stringResource(R.string.height_format, heightMetres(detail.height)),
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        MeasureTile(
            label = stringResource(R.string.weight_label),
            value = stringResource(R.string.weight_format, weightKg(detail.weight)),
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun MeasureTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            Modifier
                .padding(MaterialTheme.spacing.m)
                .semantics(mergeDescendants = true) {},
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun AbilitiesCard(abilities: List<AbilitySlot>) {
    val spacing = MaterialTheme.spacing
    SectionCard(heading = stringResource(R.string.abilities_heading)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.s),
            verticalArrangement = Arrangement.spacedBy(spacing.s),
        ) {
            abilities.forEach { slot ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    border = if (slot.isHidden) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                ) {
                    Column(
                        Modifier
                            .padding(horizontal = spacing.m, vertical = spacing.s)
                            .semantics(mergeDescendants = true) {},
                    ) {
                        Text(displayName(slot.ability.name), style = MaterialTheme.typography.labelLarge)
                        if (slot.isHidden) {
                            Text(
                                text = stringResource(R.string.ability_hidden),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsCard(stats: List<StatSlot>, accent: PokemonType, playIntro: Boolean) {
    SectionCard(heading = stringResource(R.string.base_stats_heading)) {
        stats.forEachIndexed { index, slot ->
            StatBar(
                label = statLabelRes(slot.stat.name)?.let { stringResource(it) } ?: displayName(slot.stat.name),
                value = slot.baseStat,
                color = accent.container,
                play = playIntro,
                delayMillis = index * Motion.CHIP_STAGGER_MS,
            )
        }
    }
}

@Composable
private fun SectionCard(heading: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(MaterialTheme.spacing.m),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.s),
        ) {
            if (heading != null) {
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            content()
        }
    }
}

@Composable
private fun SectionLoading() {
    Text(stringResource(R.string.scanning), style = MaterialTheme.typography.bodyMedium)
}

/** Compact section error inside a [SectionCard]; announced once and its Retry keeps AA contrast. */
@Composable
private fun SectionError(title: String, onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Light primary (ShellRed) on light surfaceVariant is ~4.1:1; ShellRedDark is ~6.8:1. Dark theme already passes.
    val retryColors = if (colors.surfaceVariant.luminance() > 0.5f) colors.copy(primary = ShellRedDark) else colors
    MaterialTheme(colorScheme = retryColors) {
        StatusMessage(
            title = title,
            body = stringResource(R.string.detail_error_body),
            onRetry = onRetry,
            compact = true,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private val previewDetail = PokemonDetailResponse(
    id = 1,
    name = "bulbasaur",
    height = 7,
    weight = 69,
    types = listOf(
        TypeSlot(slot = 1, type = NamedResource(name = "grass", url = "")),
        TypeSlot(slot = 2, type = NamedResource(name = "poison", url = "")),
    ),
    stats = listOf(
        StatSlot(baseStat = 45, stat = NamedResource(name = "hp", url = "")),
        StatSlot(baseStat = 49, stat = NamedResource(name = "attack", url = "")),
        StatSlot(baseStat = 49, stat = NamedResource(name = "defense", url = "")),
        StatSlot(baseStat = 65, stat = NamedResource(name = "special-attack", url = "")),
        StatSlot(baseStat = 65, stat = NamedResource(name = "special-defense", url = "")),
        StatSlot(baseStat = 45, stat = NamedResource(name = "speed", url = "")),
    ),
    abilities = listOf(
        AbilitySlot(ability = NamedResource(name = "overgrow", url = ""), isHidden = false),
        AbilitySlot(ability = NamedResource(name = "chlorophyll", url = ""), isHidden = true),
    ),
)

private val previewEvolution = EvolutionNode(
    id = 1,
    name = "bulbasaur",
    methods = emptyList(),
    children = listOf(
        EvolutionNode(
            id = 2,
            name = "ivysaur",
            methods = listOf(EvolutionMethod.Level(16)),
            children = listOf(
                EvolutionNode(id = 3, name = "venusaur", methods = listOf(EvolutionMethod.Level(32)), children = emptyList()),
            ),
        ),
    ),
)

private val previewState = DetailUiState(
    detail = SectionState.Success(previewDetail),
    species = SectionState.Success(
        SpeciesInfo(
            flavorText = "A strange seed was planted on its back at birth. The plant sprouts and grows with this Pokémon.",
            genus = "Seed Pokémon",
            evolutionChainId = 1,
        ),
    ),
    matchups = SectionState.Success(
        TypeMatchups(
            weak = listOf("fire" to 2f, "ice" to 2f, "flying" to 2f, "psychic" to 2f),
            resist = listOf("grass" to 0.25f, "water" to 0.5f, "electric" to 0.5f, "fighting" to 0.5f, "fairy" to 0.5f),
            immune = emptyList(),
        ),
    ),
    evolution = SectionState.Success(previewEvolution),
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
fun PokemonDetailContentPreview() {
    PokidexTheme {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                PokemonDetailContent(
                    id = "1",
                    name = "bulbasaur",
                    state = previewState,
                    onRetry = {},
                    onRetrySpecies = {},
                    onRetryMatchups = {},
                    onRetryEvolution = {},
                    onBack = {},
                    onPokemonClick = { _, _ -> },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this,
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(name = "Section errors", showBackground = true)
@Composable
private fun PokemonDetailSectionErrorPreview() {
    PokidexTheme {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                PokemonDetailContent(
                    id = "1",
                    name = "bulbasaur",
                    state = previewState.copy(
                        species = SectionState.Error,
                        matchups = SectionState.Error,
                        evolution = SectionState.Error,
                    ),
                    onRetry = {},
                    onRetrySpecies = {},
                    onRetryMatchups = {},
                    onRetryEvolution = {},
                    onBack = {},
                    onPokemonClick = { _, _ -> },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this,
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(name = "Detail error", showBackground = true)
@Composable
private fun PokemonDetailErrorPreview() {
    PokidexTheme {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                PokemonDetailContent(
                    id = "1",
                    name = "bulbasaur",
                    state = DetailUiState(detail = SectionState.Error),
                    onRetry = {},
                    onRetrySpecies = {},
                    onRetryMatchups = {},
                    onRetryEvolution = {},
                    onBack = {},
                    onPokemonClick = { _, _ -> },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this,
                )
            }
        }
    }
}
