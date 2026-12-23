package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.vivek.pokidex.R
import com.vivek.pokidex.data.remote.models.artworkUrl
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme

@Composable
fun PokemonArtwork(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    colorFilter: ColorFilter? = null,
    contentScale: ContentScale = ContentScale.Fit,
    onSuccess: () -> Unit = {},
) {
    val context = LocalContext.current
    val request = remember(context, url) {
        ImageRequest.Builder(context).data(url).crossfade(true).build()
    }
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    val placeholder = remember(tint) { PokeballPainter(tint.copy(alpha = 0.25f)) }
    val error = remember(tint) { PokeballPainter(tint.copy(alpha = 0.6f)) }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        placeholder = placeholder,
        error = error,
        onSuccess = { onSuccess() },
        contentScale = contentScale,
        colorFilter = colorFilter,
    )
}

// Vector placeholder so no bitmap asset is needed.
private class PokeballPainter(private val color: Color) : Painter() {
    override val intrinsicSize: Size get() = Size.Unspecified

    override fun DrawScope.onDraw() {
        val r = size.minDimension * 0.3f
        val stroke = r * 0.16f
        drawCircle(color, r, style = Stroke(stroke))
        drawLine(color, Offset(center.x - r, center.y), Offset(center.x + r, center.y), stroke)
        drawCircle(color, r * 0.28f)
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun PokemonArtworkPreview() {
    PokidexTheme {
        Surface {
            PokemonArtwork(
                url = artworkUrl("1"),
                contentDescription = stringResource(R.string.artwork_description, "Bulbasaur"),
                modifier = Modifier.size(160.dp),
            )
        }
    }
}
