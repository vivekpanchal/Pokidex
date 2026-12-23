package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vivek.pokidex.R
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.spacing

/** Empty or error state with a dim lens and an optional retry; [compact] is for per-section errors. */
@Composable
fun StatusMessage(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    compact: Boolean = false,
) {
    val spacing = MaterialTheme.spacing
    if (compact) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.s),
        ) {
            PokedexLens(active = false, diameter = 28.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onRetry != null) {
                TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = spacing.touchTarget)) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.s),
        ) {
            PokedexLens(active = false, diameter = 88.dp)
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onRetry != null) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .padding(top = spacing.s)
                        .heightIn(min = spacing.touchTarget),
                ) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun StatusMessagePreview() {
    PokidexTheme {
        Surface {
            Column {
                StatusMessage(
                    title = stringResource(R.string.list_error_title),
                    body = stringResource(R.string.list_error_body),
                    onRetry = {},
                )
                StatusMessage(
                    title = stringResource(R.string.evolution_heading),
                    body = stringResource(R.string.evolution_error),
                    onRetry = {},
                    compact = true,
                )
            }
        }
    }
}
