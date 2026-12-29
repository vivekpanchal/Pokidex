package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import com.vivek.pokidex.R
import com.vivek.pokidex.presentation.ui.theme.Motion
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.rememberAnimationsEnabled

/** Number of characters visible after [elapsedMs]. The whole text is typed by [maxDurationMs]. */
fun typedLength(textLength: Int, elapsedMs: Long, maxDurationMs: Long): Int = when {
    textLength <= 0 || elapsedMs <= 0L -> 0
    maxDurationMs <= 0L || elapsedMs >= maxDurationMs -> textLength
    else -> (textLength.toLong() * elapsedMs / maxDurationMs).toInt().coerceIn(0, textLength)
}

/**
 * Types [text] out when [play] is true and animations are on; otherwise it shows the full text.
 * Semantics always hold the full text, so TalkBack reads it immediately.
 */
@Composable
fun TypewriterText(
    text: String,
    play: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxDurationMs: Long = Motion.TYPEWRITER_CAP_MS,
) {
    val animationsEnabled = rememberAnimationsEnabled()
    var shown by remember(text) { mutableIntStateOf(if (play && animationsEnabled) 0 else text.length) }
    LaunchedEffect(text, play, animationsEnabled) {
        if (!play || !animationsEnabled) {
            shown = text.length
            return@LaunchedEffect
        }
        shown = 0
        val start = withFrameMillis { it }
        while (shown < text.length) {
            shown = typedLength(text.length, withFrameMillis { it } - start, maxDurationMs)
        }
    }
    // The untyped tail stays in layout but transparent, so the text never reflows while typing.
    val visible = buildAnnotatedString {
        append(text.take(shown))
        withStyle(SpanStyle(color = Color.Transparent)) { append(text.drop(shown)) }
    }
    Text(
        text = visible,
        modifier = modifier.clearAndSetSemantics { this.text = AnnotatedString(text) },
        style = style,
        color = color,
    )
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
private fun TypewriterTextPreview() {
    PokidexTheme {
        Surface {
            TypewriterText(text = stringResource(R.string.list_error_body), play = false)
        }
    }
}
