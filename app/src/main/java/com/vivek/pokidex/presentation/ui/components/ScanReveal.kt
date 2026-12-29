package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vivek.pokidex.presentation.ui.theme.LensGlow
import com.vivek.pokidex.presentation.ui.theme.Motion
import com.vivek.pokidex.presentation.ui.theme.PokemonType
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.rememberAnimationsEnabled

/**
 * When [play] turns true, a scan line sweeps top to bottom while [content] goes from a black
 * silhouette to full colour, then [onFinished] runs. With play false or animations off, the
 * content shows in full colour.
 */
@Composable
fun ScanReveal(
    play: Boolean,
    modifier: Modifier = Modifier,
    onFinished: () -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val progress = remember { Animatable(if (play && animationsEnabled) 0f else 1f) }
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(play, animationsEnabled) {
        if (!play) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (animationsEnabled) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(Motion.SCAN_MS, easing = LinearEasing))
        } else {
            progress.snapTo(1f)
        }
        currentOnFinished()
    }
    val paint = remember { Paint() }
    Box(
        modifier = modifier.drawWithContent {
            val p = progress.value
            if (p >= 1f) {
                drawContent()
                return@drawWithContent
            }
            paint.colorFilter = ColorFilter.colorMatrix(revealMatrix(p))
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(Offset.Zero, size), paint)
                drawContent()
                canvas.restore()
            }
            val y = size.height * p
            val band = size.height * 0.18f
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, LensGlow.copy(alpha = 0.45f)),
                    startY = y - band,
                    endY = y,
                ),
                topLeft = Offset(0f, y - band),
                size = Size(size.width, band),
            )
            drawLine(LensGlow, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

// Saturation and brightness both follow progress: 0 is a black silhouette, 1 is identity.
private fun revealMatrix(progress: Float): ColorMatrix {
    val matrix = ColorMatrix().apply { setToSaturation(progress) }
    matrix *= ColorMatrix().apply { setToScale(progress, progress, progress, 1f) }
    return matrix
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun ScanRevealPreview() {
    PokidexTheme {
        Surface {
            ScanReveal(play = false) {
                Box(
                    Modifier
                        .size(120.dp)
                        .background(PokemonType.GRASS.container, CircleShape),
                )
            }
        }
    }
}
