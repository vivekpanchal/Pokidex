package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vivek.pokidex.presentation.ui.theme.LensBlue
import com.vivek.pokidex.presentation.ui.theme.LensBlueDeep
import com.vivek.pokidex.presentation.ui.theme.LensGlow
import com.vivek.pokidex.presentation.ui.theme.LensRim
import com.vivek.pokidex.presentation.ui.theme.Motion
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.rememberAnimationsEnabled

/** Decorative blue lens (no semantics). The glow pulses only when [active] and animations are on. */
@Composable
fun PokedexLens(
    modifier: Modifier = Modifier,
    active: Boolean = true,
    diameter: Dp = 56.dp,
) {
    val pulse = rememberAnimationsEnabled() && active
    val glow = if (pulse) {
        rememberInfiniteTransition(label = "lens").animateFloat(
            initialValue = 0.6f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(Motion.LENS_PULSE_MS / 2), RepeatMode.Reverse),
            label = "glow",
        ).value
    } else {
        1f
    }
    Canvas(modifier.size(diameter)) {
        val r = size.minDimension / 2f
        drawCircle(Color.Black.copy(alpha = 0.3f), r)
        drawCircle(LensRim, r * 0.92f)
        val lensR = r * 0.74f
        drawCircle(
            brush = Brush.radialGradient(listOf(LensGlow, LensBlue, LensBlueDeep), center = center, radius = lensR),
            radius = lensR,
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(LensGlow.copy(alpha = 0.7f * glow), Color.Transparent),
                center = center,
                radius = lensR * glow,
            ),
            radius = lensR * glow,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = lensR * 0.22f,
            center = Offset(center.x - lensR * 0.38f, center.y - lensR * 0.38f),
        )
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun PokedexLensPreview() {
    PokidexTheme {
        Surface {
            Row {
                PokedexLens(active = true, diameter = 96.dp)
                PokedexLens(active = false, diameter = 48.dp)
            }
        }
    }
}
