package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vivek.pokidex.R
import com.vivek.pokidex.presentation.ui.theme.Motion
import com.vivek.pokidex.presentation.ui.theme.PokemonType
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.rememberAnimationsEnabled
import com.vivek.pokidex.presentation.ui.theme.spacing

const val MAX_BASE_STAT = 255

/** Bar fill for [value] out of [max], clamped to 0..1. */
fun statFraction(value: Int, max: Int = MAX_BASE_STAT): Float =
    if (max <= 0) 0f else (value.toFloat() / max).coerceIn(0f, 1f)

/**
 * Labelled base stat bar. With [play] and animations on it fills from empty after [delayMillis];
 * otherwise it shows the final fill. TalkBack reads "HP 45 of 255".
 */
@Composable
fun StatBar(
    label: String,
    value: Int,
    color: Color,
    play: Boolean,
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val target = statFraction(value)
    val fraction = remember { Animatable(if (play && animationsEnabled) 0f else target) }
    LaunchedEffect(target, play, animationsEnabled) {
        if (play && animationsEnabled) {
            fraction.animateTo(target, tween(Motion.STAT_FILL_MS, delayMillis, FastOutSlowInEasing))
        } else {
            fraction.snapTo(target)
        }
    }
    val description = stringResource(R.string.stat_semantics, label, value, MAX_BASE_STAT)
    val track = MaterialTheme.colorScheme.surface
    val spacing = MaterialTheme.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.widthIn(min = 64.dp),
        )
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 36.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(CircleShape)
                .background(track)
                .drawBehind {
                    val width = size.width * fraction.value
                    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                    drawRect(color, topLeft = Offset(x, 0f), size = Size(width, size.height))
                },
        )
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun StatBarPreview() {
    PokidexTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(Modifier.padding(MaterialTheme.spacing.m)) {
                StatBar(stringResource(R.string.stat_hp), 45, PokemonType.GRASS.container, play = false)
                StatBar(stringResource(R.string.stat_special_attack), 65, PokemonType.GRASS.container, play = false)
                StatBar(stringResource(R.string.stat_speed), 255, PokemonType.GRASS.container, play = false)
            }
        }
    }
}
