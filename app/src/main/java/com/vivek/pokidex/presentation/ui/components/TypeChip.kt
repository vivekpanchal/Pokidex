package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vivek.pokidex.presentation.ui.theme.Motion
import com.vivek.pokidex.presentation.ui.theme.PokemonType
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.rememberAnimationsEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Type pill that pops in (spring scale, fading alpha) after [delayMillis] when [visible]. */
@Composable
fun TypeChip(
    type: PokemonType,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    delayMillis: Int = 0,
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val target = if (visible) 1f else 0f
    val start = if (animationsEnabled && !LocalInspectionMode.current) 0f else target
    val scale = remember { Animatable(start) }
    val alpha = remember { Animatable(start) }
    LaunchedEffect(visible, animationsEnabled) {
        if (!animationsEnabled) {
            scale.snapTo(target)
            alpha.snapTo(target)
            return@LaunchedEffect
        }
        delay(delayMillis.toLong())
        launch { alpha.animateTo(target, tween(Motion.CHIP_POP_MS)) }
        scale.animateTo(
            target,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        )
    }
    Text(
        text = type.displayName,
        style = MaterialTheme.typography.labelLarge,
        color = type.onContainer,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value.coerceIn(0f, 1f)
            }
            .background(type.container, CircleShape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun TypeChipPreview() {
    PokidexTheme {
        Surface {
            FlowRow(
                modifier = Modifier.padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PokemonType.entries.forEachIndexed { index, type ->
                    TypeChip(type = type, delayMillis = index * Motion.CHIP_STAGGER_MS)
                }
            }
        }
    }
}
