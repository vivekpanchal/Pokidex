package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.vivek.pokidex.R
import com.vivek.pokidex.domain.model.TypeMatchups
import com.vivek.pokidex.presentation.ui.theme.Motion
import com.vivek.pokidex.presentation.ui.theme.PokemonType
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.spacing

/** Weak, Resists and Immune rows of type chips with multiplier labels. */
@Composable
fun TypeMatchupSection(matchups: TypeMatchups, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.m),
    ) {
        if (matchups.weak.isEmpty()) {
            Text(stringResource(R.string.matchup_no_weaknesses), style = MaterialTheme.typography.bodyLarge)
        } else {
            MatchupRow(stringResource(R.string.matchup_weak_heading), matchups.weak)
        }
        if (matchups.resist.isNotEmpty()) {
            MatchupRow(stringResource(R.string.matchup_resist_heading), matchups.resist)
        }
        if (matchups.immune.isNotEmpty()) {
            MatchupRow(stringResource(R.string.matchup_immune_heading), matchups.immune)
        }
    }
}

@Composable
private fun MatchupRow(title: String, entries: List<Pair<String, Float>>) {
    val spacing = MaterialTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.s)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.s),
            verticalArrangement = Arrangement.spacedBy(spacing.s),
        ) {
            entries.forEachIndexed { index, (typeName, multiplier) ->
                // One TalkBack stop per entry, e.g. "Fire 2×".
                Row(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    TypeChip(
                        type = PokemonType.fromApiName(typeName),
                        delayMillis = index * Motion.CHIP_STAGGER_MS,
                    )
                    Text(
                        text = stringResource(multiplierLabelRes(multiplier)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@StringRes
internal fun multiplierLabelRes(multiplier: Float): Int = when {
    multiplier == 0f -> R.string.multiplier_zero
    multiplier <= 0.25f -> R.string.multiplier_quarter
    multiplier < 1f -> R.string.multiplier_half
    multiplier >= 4f -> R.string.multiplier_quadruple
    else -> R.string.multiplier_double
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun TypeMatchupSectionPreview() {
    PokidexTheme {
        Surface {
            Column(Modifier.padding(MaterialTheme.spacing.m)) {
                TypeMatchupSection(
                    TypeMatchups(
                        weak = listOf("rock" to 4f, "electric" to 2f),
                        resist = listOf("bug" to 0.25f, "grass" to 0.5f),
                        immune = listOf("ground" to 0f),
                    ),
                )
                TypeMatchupSection(TypeMatchups(emptyList(), emptyList(), emptyList()))
            }
        }
    }
}
