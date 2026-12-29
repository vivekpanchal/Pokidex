package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vivek.pokidex.R
import com.vivek.pokidex.presentation.ui.theme.IndicatorGreen
import com.vivek.pokidex.presentation.ui.theme.IndicatorRed
import com.vivek.pokidex.presentation.ui.theme.IndicatorYellow
import com.vivek.pokidex.presentation.ui.theme.Motion
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.ShellShape
import com.vivek.pokidex.presentation.ui.theme.rememberAnimationsEnabled
import com.vivek.pokidex.presentation.ui.theme.spacing

/**
 * Pokedex device frame: red shell header (lens, indicator lights, title), hinge and an inset
 * screen panel hosting [content]. Pads for status and navigation bars (edge-to-edge).
 */
@Composable
fun PokedexShell(
    title: String,
    modifier: Modifier = Modifier,
    lensActive: Boolean = false,
    navigationIcon: (@Composable () -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shell = MaterialTheme.colorScheme.primaryContainer
    val onShell = MaterialTheme.colorScheme.onPrimaryContainer
    val spacing = MaterialTheme.spacing
    Column(modifier.fillMaxSize().background(shell)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = spacing.m, vertical = spacing.s)
                .heightIn(min = 72.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navigationIcon != null) {
                CompositionLocalProvider(LocalContentColor provides onShell) { navigationIcon() }
                Spacer(Modifier.width(spacing.xs))
            }
            PokedexLens(active = lensActive, diameter = 56.dp)
            Spacer(Modifier.width(spacing.s))
            IndicatorLights(blink = lensActive)
            Spacer(Modifier.width(spacing.m))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = onShell,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
        }
        Hinge(
            color = shell,
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        )
        ScreenPanel(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(spacing.s),
            content = content,
        )
    }
}

@Composable
private fun IndicatorLights(blink: Boolean, modifier: Modifier = Modifier) {
    val animate = rememberAnimationsEnabled() && blink
    val alpha = if (animate) {
        rememberInfiniteTransition(label = "lights").animateFloat(
            initialValue = 1f,
            targetValue = 0.45f,
            animationSpec = infiniteRepeatable(tween(Motion.LENS_PULSE_MS / 2), RepeatMode.Reverse),
            label = "blink",
        ).value
    } else {
        1f
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IndicatorLight(IndicatorRed, alpha)
        IndicatorLight(IndicatorYellow, 1f)
        IndicatorLight(IndicatorGreen, 1f)
    }
}

@Composable
private fun IndicatorLight(color: Color, alpha: Float) {
    Canvas(Modifier.size(14.dp)) {
        drawCircle(Color.Black.copy(alpha = 0.35f))
        drawCircle(color.copy(alpha = alpha), radius = size.minDimension / 2f - 1.5.dp.toPx())
        drawCircle(
            color = Color.White.copy(alpha = 0.6f * alpha),
            radius = size.minDimension * 0.14f,
            center = Offset(size.width * 0.36f, size.height * 0.36f),
        )
    }
}

@Composable
private fun Hinge(color: Color, modifier: Modifier = Modifier) {
    val band = lerp(color, Color.Black, 0.28f)
    Canvas(modifier) {
        val stroke = 1.5.dp.toPx()
        drawRect(band)
        drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, stroke), Offset(size.width, stroke), stroke)
        drawLine(
            Color.Black.copy(alpha = 0.3f),
            Offset(0f, size.height - stroke),
            Offset(size.width, size.height - stroke),
            stroke,
        )
    }
}

@Composable
private fun ScreenPanel(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val bevel = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.White.copy(alpha = 0.3f)))
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Box(
            modifier = modifier
                .shadow(4.dp, ShellShape)
                .clip(ShellShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(3.dp, bevel, ShellShape)
                .padding(3.dp),
            content = content,
        )
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun PokedexShellPreview() {
    PokidexTheme {
        PokedexShell(
            title = stringResource(R.string.app_title),
            lensActive = true,
            navigationIcon = {
                IconButton(onClick = {}) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            },
        ) {
            Text(stringResource(R.string.scanning), Modifier.align(Alignment.Center))
        }
    }
}
