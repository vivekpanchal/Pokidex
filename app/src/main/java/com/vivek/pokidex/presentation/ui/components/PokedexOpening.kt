package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vivek.pokidex.presentation.ui.theme.LensRim
import com.vivek.pokidex.presentation.ui.theme.Motion
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.rememberAnimationsEnabled

private val LensOff = Color(0xFF2B3440)

/**
 * One-shot opening overlay: shell halves slide apart while the lens lights up. It has no pointer
 * input, so touches reach the content below. It removes itself after [Motion.OPENING_MS] and is
 * skipped when animations are off.
 */
@Composable
fun PokedexOpening(modifier: Modifier = Modifier) {
    val animationsEnabled = rememberAnimationsEnabled()
    var done by rememberSaveable { mutableStateOf(false) }
    if (done || !animationsEnabled) return

    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(Motion.OPENING_MS, easing = FastOutSlowInEasing))
        done = true
    }
    val shell = MaterialTheme.colorScheme.primaryContainer
    val seam = lerp(shell, Color.Black, 0.28f)
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .graphicsLayer { translationY = -size.height * progress.value }
                .background(shell)
                .drawBehind {
                    val h = 6.dp.toPx()
                    drawRect(seam, topLeft = Offset(0f, size.height - h), size = Size(size.width, h))
                },
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .graphicsLayer { translationY = size.height * progress.value }
                .background(shell)
                .drawBehind {
                    drawRect(seam, size = Size(size.width, 6.dp.toPx()))
                },
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .size(96.dp)
                .graphicsLayer { alpha = 1f - ((progress.value - 0.6f) / 0.4f).coerceIn(0f, 1f) },
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(LensRim, size.minDimension * 0.46f)
                drawCircle(LensOff, size.minDimension * 0.37f)
            }
            PokedexLens(
                modifier = Modifier.graphicsLayer { alpha = (progress.value / 0.4f).coerceIn(0f, 1f) },
                active = false,
                diameter = 96.dp,
            )
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun PokedexOpeningPreview() {
    PokidexTheme { PokedexOpening() }
}
