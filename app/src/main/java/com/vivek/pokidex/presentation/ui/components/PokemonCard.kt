package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vivek.pokidex.R
import com.vivek.pokidex.data.remote.models.PokemonItem
import com.vivek.pokidex.data.remote.models.displayName
import com.vivek.pokidex.data.remote.models.formatDexNumber
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.rememberAnimationsEnabled
import com.vivek.pokidex.presentation.ui.theme.spacing

private const val PRESSED_SCALE = 0.96f

/**
 * Screen-panel card: dex number, official artwork over a Pokeball watermark, and the display name.
 * Shared keys "image-\$id" and "name-\$id" pair with the detail screen.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PokemonCard(
    pokemon: PokemonItem,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) = with(sharedTransitionScope) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val animate = rememberAnimationsEnabled()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animate) PRESSED_SCALE else 1f,
        label = "cardPress",
    )
    val name = displayName(pokemon.name)
    val dexNumber = formatDexNumber(pokemon.id.toIntOrNull() ?: 0)
    val description = "$name, " + stringResource(R.string.dex_number_description, dexNumber.removePrefix("#"))
    val spacing = MaterialTheme.spacing
    val watermark = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.touchTarget)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 4.dp),
        interactionSource = interactionSource,
    ) {
        // One TalkBack node ("Bulbasaur, Number 001"); the Card supplies the click action.
        Box(
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = description },
        ) {
            Canvas(Modifier.matchParentSize()) {
                val radius = size.width * 0.42f
                val center = Offset(size.width - radius * 0.35f, radius * 0.35f)
                val stroke = radius * 0.14f
                drawCircle(watermark, radius, center, style = Stroke(stroke))
                drawLine(watermark, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), stroke)
                drawCircle(watermark, radius * 0.3f, center, style = Stroke(stroke))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.s),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = dexNumber,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.align(Alignment.Start),
                )
                PokemonArtwork(
                    url = pokemon.imageUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .sharedElement(
                            rememberSharedContentState(key = "image-${pokemon.id}"),
                            animatedVisibilityScope,
                        )
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .padding(spacing.xs),
                )
                // No maxLines: at large font scales the card grows instead of clipping the name.
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = spacing.xs)
                        .sharedBounds(
                            rememberSharedContentState(key = "name-${pokemon.id}"),
                            animatedVisibilityScope,
                        ),
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
fun PokemonCardPreview() {
    val pokemon = PokemonItem(
        name = "bulbasaur",
        url = "https://pokeapi.co/api/v2/pokemon/1/",
    )
    PokidexTheme {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                PokemonCard(
                    pokemon = pokemon,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this,
                    modifier = Modifier.width(180.dp),
                ) {}
            }
        }
    }
}
