package com.vivek.pokidex.presentation.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vivek.pokidex.data.remote.models.formatDexNumber
import com.vivek.pokidex.presentation.ui.theme.PokemonType
import com.vivek.pokidex.presentation.ui.theme.PokidexTheme
import com.vivek.pokidex.presentation.ui.theme.rememberAnimationsEnabled
import com.vivek.pokidex.presentation.ui.theme.spacing
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** Loop phase drawn when animations are off: a frame where every effect, including a lit bolt, is visible. */
internal const val STILL_PHASE = 0.35f

/** Strongest effect alpha allowed over the name and number at the bottom of the header. */
internal const val ACCENT_TEXT_ALPHA = 0.25f

/** Cap for the white or black secondary ink. */
internal const val SAFE_INK_MAX_ALPHA = 0.8f

/** Extra FIRE flame layers; both keep >= 4.5:1 for the text at ACCENT_TEXT_ALPHA (TypeBackgroundTest). */
internal val FIRE_ORANGE = Color(0xFFFF6A1A)
internal val FIRE_RED = Color(0xFFD7261E)

private const val LOOP_MS = 6_000

// Each bolt is lit for 6% of the loop (360 ms) and then fades; the starts never overlap.
// 6 strikes per 6 s loop = 1 flash per second, under the 3 per second limit.
private const val FLASH_LENGTH = 0.06f
private val BOLT_STARTS = floatArrayOf(0f, 0.17f, 0.33f, 0.5f, 0.67f, 0.83f)

// Default soft area when the text position is unknown (previews, first frame): effects are full
// strength above BAND_START and fade linearly to ACCENT_TEXT_ALPHA at BAND_END.
private const val BAND_START = 0.45f
private const val BAND_END = 0.65f
private const val BAND_FADE = BAND_END - BAND_START

// Share of the width on each side of the artwork where effects stay visible on a phone.
private const val SIDE_SHARE = 0.28f

private const val TWO_PI = 6.2831855f
private const val PI_F = 3.1415927f
private const val HALF_PI = 1.5707964f
private const val DEG_TO_RAD = 0.017453292f
private const val SQRT3 = 1.7320508f

// Cubic control distance that approximates a quarter circle.
private const val ARC_K = 0.5523f
private const val PARTICLES = 18
private const val FLAMES = 9
private const val WAVE_STEPS = 32
private const val WISP_STEPS = 8
private const val SPIRAL_STEPS = 64
private const val PLATE_ROWS = 3
private const val PLATE_COLS = 3
private val STONE_RADII = floatArrayOf(1f, 0.78f, 0.95f, 0.7f, 0.92f, 0.82f)

private val LINE_WIDTH = 2.dp
private val PREVIEW_CELL_WIDTH = 120.dp
private val PREVIEW_ART_SPACE = 72.dp

/**
 * Decorative animated effect for [type], drawn behind content on top of the type colour.
 * [textTopPx] gives the y of the first text line inside this layer (NaN if unknown); the effect
 * softens from there down. No semantics. The animation and the text position are read only in
 * the draw phase, so neither ever recomposes.
 */
@Composable
fun TypeBackground(
    type: PokemonType,
    modifier: Modifier = Modifier,
    textTopPx: () -> Float = { Float.NaN },
) {
    if (type == PokemonType.UNKNOWN) return
    // Static previews and "animations off" both get the curated still frame.
    val animate = rememberAnimationsEnabled() && !LocalInspectionMode.current
    val phase: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "typeBackground").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(LOOP_MS, easing = LinearEasing)),
            label = "phase",
        )
    } else {
        remember { mutableFloatStateOf(STILL_PHASE) }
    }
    Spacer(
        modifier
            // Offscreen so the DstIn text-band mask only affects the effect, not the base colour.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                if (size.minDimension <= 0f) return@drawWithCache onDrawBehind {}
                // Read in the cache block: a new text position rebuilds the cache, not the composition.
                val top = textTopPx()
                val (start, end) = if (top.isNaN()) BAND_START to BAND_END else textBandFractions(top, size.height)
                val effect = TypeEffect(type, size, LINE_WIDTH.toPx(), start, end)
                onDrawBehind { with(effect) { drawEffect(phase.value) } }
            },
    )
}

/** Returns x wrapped into [0, 1). */
internal fun wrap01(x: Float): Float {
    val w = x - floor(x)
    return if (w >= 1f) 0f else w
}

/** 0 at both ends of a phase, 1 in the middle; hides spawn and despawn of looping particles. */
internal fun edgeFade(t: Float): Float = sin(PI * t.coerceIn(0f, 1f)).toFloat().coerceIn(0f, 1f)

/** Sine in [-1, 1] that repeats [cycles] times per loop, so t = 0 and t = 1 match. */
internal fun loopWave(t: Float, cycles: Int, offset: Float = 0f): Float = sin(TWO_PI * loopDrift(t, cycles, offset))

/** Phase in [0, 1) that wraps [cycles] times per loop. */
internal fun loopDrift(t: Float, cycles: Int, offset: Float = 0f): Float = wrap01(t * cycles + offset)

/** Radius of ring [index] of [count] evenly spaced rings expanding from 0 to [maxRadius] once per loop. */
internal fun ringRadius(t: Float, index: Int, count: Int, maxRadius: Float): Float =
    loopDrift(t, 1, index / count.toFloat()) * maxRadius

/** Only ELECTRIC flashes: one bolt per BOLT_STARTS entry per loop (1 per second). */
internal fun flashesPerSecond(type: PokemonType): Float =
    if (type == PokemonType.ELECTRIC) BOLT_STARTS.size * 1000f / LOOP_MS else 0f

/** Effect alpha multiplier at [yFraction] of the header height; matches the mask gradient. */
internal fun textBandAlpha(yFraction: Float, bandStart: Float = BAND_START, bandEnd: Float = BAND_END): Float {
    val k = if (bandEnd <= bandStart) {
        if (yFraction < bandEnd) 0f else 1f
    } else {
        ((yFraction - bandStart) / (bandEnd - bandStart)).coerceIn(0f, 1f)
    }
    return 1f + (ACCENT_TEXT_ALPHA - 1f) * k
}

/** Soft area (bandStart, bandEnd) as header fractions; it reaches ACCENT_TEXT_ALPHA exactly where the text starts. */
internal fun textBandFractions(textTopPx: Float, headerHeightPx: Float): Pair<Float, Float> {
    val end = if (headerHeightPx > 0f) (textTopPx / headerHeightPx).coerceIn(0f, 1f) else 0f
    return (end - BAND_FADE).coerceAtLeast(0f) to end
}

/** White under dark text, black under white text: at any alpha it only raises text contrast. */
internal fun safeInk(type: PokemonType): Color =
    if (type.onContainer.luminance() > 0.5f) Color.Black else Color.White

/**
 * Hue of each effect. Most are per-channel lighter (dark text) or darker (white text) than the
 * container, so they only raise contrast. ELECTRIC, GRASS, ICE, ROCK and FAIRY have wide margins
 * and stay >= 4.5:1 at ACCENT_TEXT_ALPHA (TypeBackgroundTest).
 */
internal fun accentInk(type: PokemonType): Color = when (type) {
    PokemonType.NORMAL -> Color(0xFFF4F1EA)
    PokemonType.FIRE -> Color(0xFFFFE27A)
    PokemonType.WATER -> Color(0xFFD2F0FF)
    PokemonType.ELECTRIC -> Color(0xFF5C3D00)
    PokemonType.GRASS -> Color(0xFF1E6B2A)
    PokemonType.ICE -> Color(0xFF1D6F7A)
    PokemonType.FIGHTING -> Color(0xFF5A0A22)
    PokemonType.POISON -> Color(0xFF3A0F55)
    PokemonType.GROUND -> Color(0xFFFFE9CC)
    PokemonType.FLYING -> Color(0xFFF4F8FF)
    PokemonType.PSYCHIC -> Color(0xFFFFE0F0)
    PokemonType.BUG -> Color(0xFFF4FFB0)
    PokemonType.ROCK -> Color(0xFF5E4B2A)
    PokemonType.GHOST -> Color(0xFF1E1A4A)
    PokemonType.DRAGON -> Color(0xFF05245E)
    PokemonType.DARK -> Color(0xFF1A1422)
    PokemonType.STEEL -> Color(0xFFE8F4FA)
    PokemonType.FAIRY -> Color(0xFFB0307F)
    PokemonType.UNKNOWN -> Color(0xFF2A2E33)
}

/** Regular polygon vertices, the first at angle [rotation] (radians). */
internal fun polygonPoints(cx: Float, cy: Float, radius: Float, sides: Int, rotation: Float): List<Offset> =
    List(sides) { i ->
        val a = rotation + TWO_PI * i / sides
        Offset(cx + radius * cos(a), cy + radius * sin(a))
    }

/** Star vertices alternating [outer] and [inner] radius, starting with an outer point at [rotation]. */
internal fun starPoints(cx: Float, cy: Float, outer: Float, inner: Float, points: Int, rotation: Float): List<Offset> =
    List(points * 2) { i ->
        val r = if (i % 2 == 0) outer else inner
        val a = rotation + PI_F * i / points
        Offset(cx + r * cos(a), cy + r * sin(a))
    }

/** Deterministic top-to-bottom zigzag of [segments] + 1 points inside [width] x [height]. */
internal fun lightningPoints(seed: Int, width: Float, height: Float, segments: Int): List<Offset> {
    val random = Random(seed)
    var x = width * (0.2f + 0.6f * random.nextFloat())
    return List(segments + 1) { i ->
        if (i > 0) x = (x + width * 0.3f * (random.nextFloat() - 0.5f)).coerceIn(0f, width)
        Offset(x, height * i / segments)
    }
}

private fun Path.addPolygon(points: List<Offset>) {
    addPolyline(points)
    close()
}

private fun Path.addPolyline(points: List<Offset>, dx: Float = 0f, dy: Float = 0f) {
    points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x + dx, p.y + dy) else lineTo(p.x + dx, p.y + dy) }
}

/** Unit flame pointing up, roughly within [-1, 1]. */
private fun Path.addFlame() {
    moveTo(0f, -1f)
    cubicTo(0.35f, -0.45f, 0.75f, 0.1f, 0.55f, 0.55f)
    quadraticTo(0.3f, 1f, 0f, 1f)
    quadraticTo(-0.3f, 1f, -0.55f, 0.55f)
    cubicTo(-0.75f, 0.1f, -0.35f, -0.45f, 0f, -1f)
    close()
}

private fun Path.addDrop() {
    moveTo(0f, -1f)
    cubicTo(0.4f, -0.4f, 0.75f, 0.05f, 0.75f, 0.4f)
    cubicTo(0.75f, 0.95f, -0.75f, 0.95f, -0.75f, 0.4f)
    cubicTo(-0.75f, 0.05f, -0.4f, -0.4f, 0f, -1f)
    close()
}

private fun Path.addLeaf() {
    moveTo(-1f, 0f)
    quadraticTo(0f, -0.6f, 1f, 0f)
    quadraticTo(0f, 0.6f, -1f, 0f)
    close()
}

// Same-direction ovals under NonZero fill draw as one union, so overlaps are not darker.
private fun Path.addCloud() {
    addOval(Rect(-1f, -0.1f, -0.1f, 0.5f))
    addOval(Rect(-0.55f, -0.55f, 0.45f, 0.45f))
    addOval(Rect(0f, -0.25f, 1f, 0.5f))
}

private fun Path.addSnowflake() {
    for (arm in 0 until 6) {
        val a = arm * TWO_PI / 6f
        moveTo(0f, 0f)
        lineTo(cos(a), sin(a))
        val bx = 0.55f * cos(a)
        val by = 0.55f * sin(a)
        moveTo(bx, by)
        lineTo(bx + 0.3f * cos(a + 0.8f), by + 0.3f * sin(a + 0.8f))
        moveTo(bx, by)
        lineTo(bx + 0.3f * cos(a - 0.8f), by + 0.3f * sin(a - 0.8f))
    }
}

private fun Path.setCrescent() {
    val outer = Path().apply { addOval(Rect(-1f, -1f, 1f, 1f)) }
    val inner = Path().apply { addOval(Rect(-0.45f, -1.15f, 1.35f, 0.65f)) }
    op(outer, inner, PathOperation.Difference)
}

/** Draws [block] with the unit shape scaled by ([kx], [ky]), rotated by [degrees] and centred at ([x], [y]). */
private inline fun DrawScope.stretched(
    x: Float,
    y: Float,
    kx: Float,
    ky: Float,
    degrees: Float,
    block: DrawScope.() -> Unit,
) {
    withTransform(
        {
            translate(x, y)
            rotate(degrees, Offset.Zero)
            scale(kx, ky, Offset.Zero)
        },
        block,
    )
}

/** Draws [block] with the unit shape scaled by [k], rotated by [degrees] and centred at ([x], [y]). */
private inline fun DrawScope.placed(x: Float, y: Float, k: Float, degrees: Float, block: DrawScope.() -> Unit) =
    stretched(x, y, k, k, degrees, block)

/** Size-bound resources for one type: every Path, Stroke, Brush and FloatArray is allocated here, once. */
private class TypeEffect(
    private val type: PokemonType,
    size: Size,
    private val linePx: Float,
    bandStart: Float,
    bandEnd: Float,
) {
    private val w = size.width
    private val h = size.height
    private val m = size.minDimension
    private val safe = safeInk(type)
    private val accent = accentInk(type)
    private val seeds = Random(type.ordinal * 31 + 7).let { r -> FloatArray(PARTICLES * 4) { r.nextFloat() } }
    private val shape = Path()
    private val detail = Path()
    private val backdrop = Path()
    private val scratch = Path()
    private val crest = Path()
    private val bolts = List(if (type == PokemonType.ELECTRIC) BOLT_STARTS.size else 0) { Path() }
    private val flares = FloatArray(bolts.size * 2)
    private val flareRadius = m * 0.4f
    private val flare = Brush.radialGradient(
        listOf(safe.copy(alpha = 0.55f), safe.copy(alpha = 0f)),
        center = Offset.Zero,
        radius = flareRadius,
    )
    private val rivets = FloatArray(if (type == PokemonType.STEEL) PLATE_ROWS * PLATE_COLS * 8 else 0)
    private val thin = Stroke(width = linePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val bold = Stroke(width = linePx * 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val heavy = Stroke(width = linePx * 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val boltGlow = Stroke(width = linePx * 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val boltEdge = Stroke(width = linePx * 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val boltCore = Stroke(width = linePx * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val unitStroke = Stroke(width = 0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val mask = Brush.verticalGradient(
        0f to Color.Black,
        bandStart to Color.Black,
        bandEnd to Color.Black.copy(alpha = ACCENT_TEXT_ALPHA),
        startY = 0f,
        endY = h,
    )
    private val focus = Offset(w / 2f, h * 0.4f)
    private val reach = max(w, h) * 0.65f
    private val sheenWidth = w * 0.22f * 1.35f
    private val sheenSlant = h * 0.6f

    init {
        build()
    }

    private fun seed(i: Int, k: Int) = seeds[(i % PARTICLES) * 4 + k]
    private fun sx(i: Int) = seed(i, 0)
    private fun sy(i: Int) = seed(i, 1)
    private fun sr(i: Int) = seed(i, 2)
    private fun so(i: Int) = seed(i, 3)

    // Maps s in [0, 1) into the strips beside the artwork: the left one for s < 0.5, else the right one.
    private fun sideX(s: Float) = if (s < 0.5f) w * SIDE_SHARE * s * 2f else w - w * SIDE_SHARE * (s - 0.5f) * 2f

    private fun build() {
        when (type) {
            PokemonType.FIRE -> shape.addFlame()
            PokemonType.ELECTRIC -> buildBolts()
            PokemonType.GRASS -> {
                shape.addLeaf()
                detail.moveTo(-0.85f, 0f)
                detail.lineTo(0.85f, 0f)
            }
            PokemonType.ICE -> {
                shape.addSnowflake()
                detail.addPolygon(listOf(Offset(0f, -1f), Offset(0.28f, 0f), Offset(0f, 1f), Offset(-0.28f, 0f)))
            }
            PokemonType.FIGHTING -> shape.addPolygon(starPoints(0f, 0f, 1f, 0.45f, 8, 0f))
            PokemonType.POISON -> shape.addDrop()
            PokemonType.GROUND -> buildCracks()
            PokemonType.FLYING -> shape.addCloud()
            PokemonType.BUG -> buildHoneycomb()
            PokemonType.ROCK -> buildStone()
            PokemonType.DRAGON -> buildSpiral()
            PokemonType.DARK -> shape.setCrescent()
            PokemonType.STEEL -> buildPlates()
            PokemonType.FAIRY -> {
                shape.addPolygon(starPoints(0f, 0f, 1f, 0.45f, 5, -HALF_PI))
                detail.addPolygon(starPoints(0f, 0f, 1f, 0.22f, 4, -HALF_PI))
            }
            PokemonType.NORMAL, PokemonType.WATER, PokemonType.PSYCHIC, PokemonType.GHOST, PokemonType.UNKNOWN -> Unit
        }
    }

    // Jagged bolts with two branches each, alternating between the strips beside the artwork.
    private fun buildBolts() {
        val boltWidth = w * 0.24f
        for (i in bolts.indices) {
            val seed = 11 + i * 7
            val row = i / 2
            val dx = if (i % 2 == 0) w * (0.01f + 0.03f * row) else w * (0.75f - 0.03f * row)
            val main = lightningPoints(seed, boltWidth, h * (0.5f + 0.08f * row), 10)
            bolts[i].addPolyline(main, dx, 0f)
            for (b in 0 until 2) {
                val anchor = main[3 + b * 3]
                val branch = lightningPoints(seed + 100 + b, boltWidth * 0.6f, h * 0.18f, 4)
                bolts[i].addPolyline(branch, dx + anchor.x - branch[0].x, anchor.y)
            }
            flares[i * 2] = dx + main[5].x
            flares[i * 2 + 1] = main[5].y
        }
    }

    private fun buildCracks() {
        for (i in 0 until 4) {
            val row = i / 2
            val dx = if (i % 2 == 0) w * 0.04f * row else w * (0.72f - 0.04f * row)
            val dy = h * (0.05f + 0.3f * row)
            val main = lightningPoints(41 + i * 5, w * 0.28f, h * 0.45f, 6)
            backdrop.addPolyline(main, dx, dy)
            val anchor = main[2]
            val branch = lightningPoints(141 + i * 5, w * 0.15f, h * 0.2f, 3)
            backdrop.addPolyline(branch, dx + anchor.x - branch[0].x, dy + anchor.y)
        }
    }

    private fun buildHoneycomb() {
        val r = m * 0.09f
        val colStep = r * 1.5f
        val rowStep = r * SQRT3
        val cols = (w / colStep).toInt() + 1
        val rows = (h / rowStep).toInt() + 1
        for (c in 0..cols) {
            for (row in 0..rows) {
                val cy = row * rowStep + if (c % 2 == 1) rowStep / 2f else 0f
                backdrop.addPolygon(polygonPoints(c * colStep, cy, r, 6, 0f))
            }
        }
    }

    private fun buildStone() {
        shape.addPolygon(polygonPoints(0f, 0f, 1f, 6, 0.3f).mapIndexed { i, p -> p * STONE_RADII[i] })
        detail.moveTo(-0.35f, -0.2f)
        detail.lineTo(0.2f, -0.4f)
        detail.lineTo(0.45f, 0.15f)
    }

    private fun buildSpiral() {
        for (arm in 0 until 3) {
            for (s in 0..SPIRAL_STEPS) {
                val f = s / SPIRAL_STEPS.toFloat()
                val a = f * TWO_PI * 1.25f + arm * TWO_PI / 3f
                val x = reach * f * cos(a)
                val y = reach * f * sin(a)
                if (s == 0) backdrop.moveTo(x, y) else backdrop.lineTo(x, y)
            }
        }
    }

    private fun buildPlates() {
        val gap = linePx * 4f
        val pw = w / PLATE_COLS
        val ph = h / PLATE_ROWS
        val inset = gap * 1.5f
        var k = 0
        for (row in 0 until PLATE_ROWS) {
            for (c in 0 until PLATE_COLS) {
                val l = c * pw + gap
                val top = row * ph + gap
                val r = (c + 1) * pw - gap
                val b = (row + 1) * ph - gap
                backdrop.addRoundRect(RoundRect(l, top, r, b, gap, gap))
                rivets[k++] = l + inset
                rivets[k++] = top + inset
                rivets[k++] = r - inset
                rivets[k++] = top + inset
                rivets[k++] = l + inset
                rivets[k++] = b - inset
                rivets[k++] = r - inset
                rivets[k++] = b - inset
            }
        }
        val band = w * 0.22f
        shape.moveTo(0f, 0f)
        shape.lineTo(band, 0f)
        shape.lineTo(band - sheenSlant, h)
        shape.lineTo(-sheenSlant, h)
        shape.close()
        detail.moveTo(band * 1.2f, 0f)
        detail.lineTo(band * 1.35f, 0f)
        detail.lineTo(band * 1.35f - sheenSlant, h)
        detail.lineTo(band * 1.2f - sheenSlant, h)
        detail.close()
    }

    fun DrawScope.drawEffect(t: Float) {
        when (type) {
            PokemonType.NORMAL -> drawNormal(t)
            PokemonType.FIRE -> drawFire(t)
            PokemonType.WATER -> drawWater(t)
            PokemonType.ELECTRIC -> drawElectric(t)
            PokemonType.GRASS -> drawGrass(t)
            PokemonType.ICE -> drawIce(t)
            PokemonType.FIGHTING -> drawFighting(t)
            PokemonType.POISON -> drawPoison(t)
            PokemonType.GROUND -> drawGround(t)
            PokemonType.FLYING -> drawFlying(t)
            PokemonType.PSYCHIC -> drawPsychic(t)
            PokemonType.BUG -> drawBug(t)
            PokemonType.ROCK -> drawRock(t)
            PokemonType.GHOST -> drawGhost(t)
            PokemonType.DRAGON -> drawDragon(t)
            PokemonType.DARK -> drawDark(t)
            PokemonType.STEEL -> drawSteel(t)
            PokemonType.FAIRY -> drawFairy(t)
            PokemonType.UNKNOWN -> return
        }
        // Softens everything over the name and number to textBandAlpha.
        drawRect(mask, blendMode = BlendMode.DstIn)
    }

    private fun DrawScope.drawNormal(t: Float) {
        for (i in 0 until 10) {
            val x = sideX(sx(i)) + w * 0.03f * loopWave(t, 1, so(i))
            val y = h * (0.05f + 0.65f * sy(i)) + h * 0.04f * loopWave(t, 1, so(i) + 0.25f)
            val r = m * (0.08f + 0.1f * sr(i)) * (1f + 0.1f * loopWave(t, 2, so(i)))
            drawCircle(accent, r, Offset(x, y), alpha = 0.6f)
            drawCircle(safe, r, Offset(x, y), alpha = 0.6f, style = bold)
        }
    }

    // A row of tall three-layer flames along the bottom, tallest beside the artwork, with rising embers.
    private fun DrawScope.drawFire(t: Float) {
        val kx = w / FLAMES * 0.85f
        for (i in 0 until FLAMES) {
            val f = (i + 0.5f) / FLAMES
            val edge = abs(f - 0.5f) * 2f
            val ky = h * (0.14f + 0.18f * edge + 0.05f * sr(i)) * (1f + 0.12f * loopWave(t, 3, so(i)))
            val sway = 6f * loopWave(t, 2, sy(i))
            val x = w * f
            // The unit flame spans y -1..1, so centring at h - ky * s puts every layer's base on the bottom edge.
            stretched(x, h - ky, kx, ky, sway) { drawPath(shape, FIRE_RED, alpha = 0.9f) }
            stretched(x, h - ky * 0.72f, kx * 0.72f, ky * 0.72f, sway * 1.4f) { drawPath(shape, FIRE_ORANGE, alpha = 0.95f) }
            stretched(x, h - ky * 0.45f, kx * 0.45f, ky * 0.45f, sway * 1.8f) { drawPath(shape, accent) }
        }
        for (i in 0 until PARTICLES) {
            val p = loopDrift(t, 2, sy(i))
            val fade = edgeFade(p)
            val c = Offset(sideX(sx(i)) + w * 0.03f * loopWave(t, 3, so(i)), h * (0.95f - p))
            val r = linePx * (1.5f + 1.5f * sr(i))
            drawCircle(if (i % 2 == 0) accent else FIRE_ORANGE, r * 1.8f, c, alpha = 0.9f * fade)
            drawCircle(safe, r * 0.8f, c, alpha = SAFE_INK_MAX_ALPHA * fade)
        }
    }

    private fun DrawScope.drawWater(t: Float) {
        for (layer in 0 until 3) {
            val base = h * (0.18f + 0.2f * layer)
            val amp = h * 0.05f
            val cycles = if (layer % 2 == 0) 1 else -1
            scratch.reset()
            crest.reset()
            scratch.moveTo(0f, h)
            for (s in 0..WAVE_STEPS) {
                val fx = s / WAVE_STEPS.toFloat()
                val y = base + amp * loopWave(t, cycles, fx * 1.5f + layer * 0.3f)
                scratch.lineTo(w * fx, y)
                if (s == 0) crest.moveTo(0f, y) else crest.lineTo(w * fx, y)
            }
            scratch.lineTo(w, h)
            scratch.close()
            drawPath(scratch, accent, alpha = 0.4f)
            drawPath(crest, safe, alpha = 0.7f, style = heavy)
        }
        for (i in 0 until 12) {
            val p = loopDrift(t, 1, so(i))
            val fade = edgeFade(p)
            val x = sideX(sx(i)) + w * 0.02f * loopWave(t, 4, sy(i))
            val y = h * (1.05f - 1.1f * p)
            val r = m * (0.02f + 0.035f * sr(i))
            drawCircle(safe, r, Offset(x, y), alpha = SAFE_INK_MAX_ALPHA * fade, style = bold)
            drawCircle(safe, r * 0.3f, Offset(x - r * 0.35f, y - r * 0.35f), alpha = SAFE_INK_MAX_ALPHA * fade)
        }
    }

    // Strikes only while lit: soft local brightening, white glow, dark edge and a bright white core.
    private fun DrawScope.drawElectric(t: Float) {
        for (i in 0 until PARTICLES / 2) {
            // Slow 0.5 Hz twinkle: a pulse, not a flash.
            val glow = edgeFade(loopDrift(t, 3, so(i)))
            val c = Offset(sideX(sx(i)), h * (0.05f + 0.6f * sy(i)))
            drawCircle(safe, linePx * (1.5f + sr(i)), c, alpha = SAFE_INK_MAX_ALPHA * glow)
        }
        for (i in bolts.indices) {
            val local = wrap01(t - BOLT_STARTS[i])
            if (local >= FLASH_LENGTH) continue
            val flash = 1f - local / FLASH_LENGTH
            withTransform({ translate(flares[i * 2], flares[i * 2 + 1]) }) {
                drawCircle(flare, flareRadius, Offset.Zero, alpha = flash)
            }
            drawPath(bolts[i], safe, alpha = 0.4f * flash, style = boltGlow)
            drawPath(bolts[i], accent, alpha = 0.6f * flash, style = boltEdge)
            drawPath(bolts[i], safe, alpha = SAFE_INK_MAX_ALPHA * (0.4f + 0.6f * flash), style = boltCore)
        }
    }

    private fun DrawScope.drawGrass(t: Float) {
        for (i in 0 until 12) {
            val p = loopDrift(t, if (i % 3 == 0) 2 else 1, so(i))
            val fade = edgeFade(p)
            val x = sideX(sx(i)) + w * 0.05f * loopWave(t, 2, sy(i))
            val y = h * (-0.1f + p)
            val k = m * (0.07f + 0.06f * sr(i))
            val deg = 360f * loopDrift(t, if (i % 2 == 0) 1 else -1, sx(i)) + 25f * loopWave(t, 3, so(i))
            placed(x, y, k, deg) {
                drawPath(shape, accent, alpha = 0.95f * fade)
                drawPath(detail, safe, alpha = 0.7f * fade, style = unitStroke)
            }
        }
    }

    private fun DrawScope.drawIce(t: Float) {
        for (c in 0 until 2) {
            val cornerX = if (c == 0) 0f else w
            for (j in 0 until 5) {
                val i = c * 5 + j
                val theta = if (c == 0) 15f + 15f * j else 105f + 15f * j
                val k = m * (0.14f + 0.08f * sr(i)) * (1f + 0.06f * loopWave(t, 1, so(i)))
                val rad = theta * DEG_TO_RAD
                val shimmer = 0.75f + 0.2f * loopWave(t, 2, so(i))
                placed(cornerX + cos(rad) * k * 0.9f, sin(rad) * k * 0.9f, k, theta - 90f) {
                    drawPath(detail, accent, alpha = shimmer)
                    drawPath(detail, safe, alpha = SAFE_INK_MAX_ALPHA, style = unitStroke)
                }
            }
        }
        for (i in 0 until 12) {
            val p = loopDrift(t, 1, sx(i))
            val x = sideX(sy(i)) + w * 0.04f * loopWave(t, 2, sr(i))
            val y = h * (-0.1f + 1.2f * p)
            val k = m * (0.05f + 0.05f * so(i))
            // Snowflakes are 6-fold symmetric, so 60 degrees per loop is seamless.
            placed(x, y, k, 60f * loopDrift(t, 1, sr(i))) {
                drawPath(shape, safe, alpha = SAFE_INK_MAX_ALPHA * edgeFade(p), style = unitStroke)
            }
        }
    }

    private fun DrawScope.drawFighting(t: Float) {
        for (i in 0 until 24) {
            val a = TWO_PI * (i + 0.5f * sx(i)) / 24f
            val p = loopDrift(t, 2, so(i))
            // Starts outside the artwork, so the rays show beside and above it.
            val r0 = reach * (0.35f + 0.65f * p)
            val r1 = r0 + reach * 0.22f
            val dx = cos(a)
            val dy = sin(a)
            drawLine(
                color = accent,
                start = Offset(focus.x + dx * r0, focus.y + dy * r0),
                end = Offset(focus.x + dx * r1, focus.y + dy * r1),
                strokeWidth = linePx * (2f + 2.5f * sr(i)),
                cap = StrokeCap.Round,
                alpha = 0.9f * edgeFade(p),
            )
        }
        for (j in 0 until 4) {
            val i = j + 3
            val p = loopDrift(t, 1, so(i))
            val a = 0.9f * edgeFade(p)
            val k = m * (0.1f + 0.08f * sr(i)) * (0.4f + 0.6f * p)
            // 8-point burst: 45 degrees per loop is seamless.
            placed(sideX(sx(i)), h * (0.06f + 0.5f * sy(i)), k, 45f * loopDrift(t, 1, sx(j))) {
                drawPath(shape, accent, alpha = a)
                drawPath(shape, safe, alpha = 0.6f * a, style = unitStroke)
            }
        }
    }

    private fun DrawScope.drawPoison(t: Float) {
        for (i in 0 until 12) {
            val p = loopDrift(t, 1, so(i))
            val fade = edgeFade(p)
            val x = sideX(sx(i)) + w * 0.02f * loopWave(t, 3, sy(i))
            val y = h * (1f - 0.9f * p)
            val r = m * (0.03f + 0.05f * sr(i)) * (0.5f + 0.5f * p)
            drawCircle(accent, r, Offset(x, y), alpha = 0.8f * fade)
            drawCircle(safe, r, Offset(x, y), alpha = 0.6f * fade, style = bold)
        }
        for (i in 12 until 16) {
            val p = loopDrift(t, 1, so(i))
            val k = m * (0.06f + 0.03f * sr(i)) * (0.6f + 0.4f * p)
            placed(sideX(sx(i)), h * (-0.1f + 0.55f * p), k, 0f) {
                drawPath(shape, accent, alpha = 0.9f * edgeFade(p))
            }
        }
    }

    private fun DrawScope.drawGround(t: Float) {
        drawPath(backdrop, accent, alpha = 0.7f + 0.2f * loopWave(t, 1, 0f), style = heavy)
        for (i in 0 until 6) {
            val p = loopDrift(t, 1, so(i))
            val a = 0.5f * edgeFade(p)
            val x = w * (-0.2f + 1.4f * p)
            val y = h * (0.05f + 0.45f * sy(i)) + h * 0.03f * loopWave(t, 2, sx(i))
            val r = m * (0.07f + 0.08f * sr(i))
            drawCircle(accent, r, Offset(x, y), alpha = a)
            drawCircle(accent, r * 0.7f, Offset(x + r * 0.8f, y + r * 0.2f), alpha = a)
        }
        for (i in 0 until PARTICLES) {
            val p = loopDrift(t, 2, sr(i))
            val center = Offset(w * (-0.1f + 1.2f * p), h * (0.05f + 0.7f * sy(i)))
            drawCircle(safe, linePx * (1.2f + 1.2f * sx(i)), center, alpha = 0.8f * edgeFade(p))
        }
    }

    private fun DrawScope.drawFlying(t: Float) {
        for (i in 0 until 12) {
            val p = loopDrift(t, 2, so(i))
            val y = h * (0.04f + 0.6f * sy(i))
            val x0 = w * (-0.5f + 1.6f * p)
            val len = w * (0.2f + 0.2f * sr(i))
            drawLine(
                color = accent,
                start = Offset(x0, y),
                end = Offset(x0 + len, y + h * 0.02f * loopWave(t, 2, sx(i))),
                strokeWidth = linePx * (1.5f + 1.5f * sr(i)),
                cap = StrokeCap.Round,
                alpha = 0.9f * edgeFade(p),
            )
        }
        for (i in 12 until 16) {
            val p = loopDrift(t, 1, so(i))
            val k = m * (0.13f + 0.08f * sr(i))
            placed(w * (-0.3f + 1.6f * p), h * (0.06f + 0.3f * sy(i)), k, 0f) {
                drawPath(shape, safe, alpha = 0.75f * edgeFade(p))
            }
        }
    }

    private fun DrawScope.drawPsychic(t: Float) {
        val p = loopDrift(t, 2)
        for (i in 0 until 6) {
            val r = ringRadius(p, i, 6, reach)
            val a = edgeFade(r / reach)
            if (i % 2 == 0) {
                drawCircle(accent, r, focus, alpha = 0.9f * a, style = heavy)
            } else {
                drawCircle(safe, r, focus, alpha = SAFE_INK_MAX_ALPHA * a, style = heavy)
            }
        }
    }

    private fun DrawScope.drawBug(t: Float) {
        drawPath(backdrop, safe, alpha = 0.3f + 0.1f * loopWave(t, 1, 0f), style = thin)
        for (i in 0 until 14) {
            val x = sideX(sx(i)) + w * 0.04f * loopWave(t, 1, so(i))
            val y = h * (0.05f + 0.6f * sy(i)) + h * 0.06f * loopWave(t, 2, sr(i))
            // Slow 0.5 Hz glow on small dots: a pulse, not a flash.
            val shine = 0.55f + 0.45f * loopWave(t, 3, so(i))
            val r = linePx * (2f + 1.5f * sr(i))
            drawCircle(accent, r * 4f, Offset(x, y), alpha = 0.35f * shine)
            drawCircle(accent, r * 2f, Offset(x, y), alpha = 0.6f * shine)
            drawCircle(safe, r, Offset(x, y), alpha = SAFE_INK_MAX_ALPHA * shine)
        }
    }

    private fun DrawScope.drawRock(t: Float) {
        for (i in 0 until 8) {
            val p = loopDrift(t, 1, so(i))
            val fade = edgeFade(p)
            val x = sideX(sx(i)) + w * 0.05f * (p - 0.5f)
            val y = h * (-0.15f + 1.3f * p)
            val k = m * (0.07f + 0.06f * sr(i))
            placed(x, y, k, 360f * loopDrift(t, if (i % 2 == 0) 1 else -1, sy(i))) {
                drawPath(shape, accent, alpha = 0.95f * fade)
                drawPath(detail, safe, alpha = 0.7f * fade, style = unitStroke)
            }
        }
    }

    private fun wispSway(t: Float, i: Int, j: Int, r: Float): Float {
        val f = j / WISP_STEPS.toFloat()
        return r * 1.5f * f * loopWave(t, 2, so(i) - f * 0.7f)
    }

    private fun DrawScope.drawGhost(t: Float) {
        for (i in 0 until 6) {
            val p = loopDrift(t, 1, so(i))
            val fade = edgeFade(p)
            val r = m * (0.06f + 0.04f * sr(i))
            val cx = sideX(sx(i)) + w * 0.03f * loopWave(t, 2, sy(i))
            val cy = h * (1.15f - 1.35f * p)
            val length = r * 5f
            scratch.reset()
            scratch.moveTo(cx - r, cy)
            scratch.cubicTo(cx - r, cy - ARC_K * r, cx - ARC_K * r, cy - r, cx, cy - r)
            scratch.cubicTo(cx + ARC_K * r, cy - r, cx + r, cy - ARC_K * r, cx + r, cy)
            for (j in 1..WISP_STEPS) {
                val half = r * (1f - j / WISP_STEPS.toFloat())
                scratch.lineTo(cx + wispSway(t, i, j, r) + half, cy + length * j / WISP_STEPS)
            }
            for (j in WISP_STEPS - 1 downTo 1) {
                val half = r * (1f - j / WISP_STEPS.toFloat())
                scratch.lineTo(cx + wispSway(t, i, j, r) - half, cy + length * j / WISP_STEPS)
            }
            scratch.close()
            drawPath(scratch, accent, alpha = 0.85f * fade)
            val trail = Offset(cx + wispSway(t, i, WISP_STEPS, r), cy + length * 1.2f)
            drawCircle(safe, r * 0.3f, trail, alpha = 0.5f * fade)
        }
    }

    private fun DrawScope.drawDragon(t: Float) {
        val deg = 360f * loopDrift(t, 1)
        withTransform({
            translate(focus.x, focus.y)
            rotate(deg, Offset.Zero)
        }) {
            drawPath(backdrop, accent, alpha = 0.8f, style = heavy)
        }
        withTransform({
            translate(focus.x, focus.y)
            rotate(-deg * 0.5f + 60f, Offset.Zero)
        }) {
            drawPath(backdrop, safe, alpha = 0.4f, style = thin)
        }
        for (i in 0 until 12) {
            val a = TWO_PI * loopDrift(t, if (i % 2 == 0) 1 else 2, so(i))
            val r = reach * (0.35f + 0.5f * sr(i))
            drawCircle(accent, linePx * 4f, Offset(focus.x + r * cos(a), focus.y + r * sin(a)), alpha = 0.9f)
        }
    }

    private fun DrawScope.drawDark(t: Float) {
        for (layer in 0 until 2) {
            val depth = if (layer == 0) 1.6f else 1f
            val alpha = if (layer == 0) 0.4f else 0.7f
            for (side in 0 until 2) {
                val edge = if (side == 0) 0f else w
                scratch.reset()
                scratch.moveTo(edge, 0f)
                for (s in 0..WAVE_STEPS) {
                    val fy = s / WAVE_STEPS.toFloat()
                    val d = w * depth * (
                        0.16f +
                            0.05f * loopWave(t, 1, side * 0.5f + layer * 0.2f) +
                            0.03f * loopWave(t, 2, fy * 1.3f + side * 0.3f)
                        )
                    scratch.lineTo(if (side == 0) d else w - d, h * fy)
                }
                scratch.lineTo(edge, h)
                scratch.close()
                drawPath(scratch, accent, alpha = alpha)
            }
        }
        val moon = Offset(w * 0.84f, h * 0.14f + h * 0.015f * loopWave(t, 1, 0f))
        val k = m * 0.12f
        drawCircle(safe, k * 1.7f, moon, alpha = 0.25f)
        placed(moon.x, moon.y, k, -20f + 8f * loopWave(t, 1, 0.25f)) {
            drawPath(shape, accent)
        }
    }

    private fun DrawScope.drawSteel(t: Float) {
        drawPath(backdrop, accent, alpha = 0.7f, style = bold)
        for (k in 0 until rivets.size / 2) {
            drawCircle(accent, linePx * 2f, Offset(rivets[k * 2], rivets[k * 2 + 1]), alpha = 0.85f)
        }
        // Starts and ends fully off-screen, so the wrap is invisible.
        val x = -sheenWidth + (w + sheenSlant + sheenWidth) * loopDrift(t, 1, 0.15f)
        withTransform({ translate(x, 0f) }) {
            drawPath(shape, safe, alpha = 0.45f)
            drawPath(detail, safe, alpha = SAFE_INK_MAX_ALPHA)
        }
    }

    private fun DrawScope.drawFairy(t: Float) {
        for (i in 0 until 10) {
            val p = loopDrift(t, 1, so(i))
            val x = sideX(sx(i)) + w * 0.03f * loopWave(t, 2, sy(i))
            val k = m * (0.05f + 0.04f * sr(i))
            // 5-point star: 72 degrees per loop is seamless.
            placed(x, h * (1.05f - 1.1f * p), k, 72f * loopDrift(t, 1, sx(i))) {
                drawPath(shape, accent, alpha = 0.9f * edgeFade(p))
            }
        }
        for (i in 0 until PARTICLES) {
            val twinkle = edgeFade(loopDrift(t, 2, so(i)))
            if (twinkle > 0.01f) {
                val k = m * 0.055f * twinkle * (0.6f + 0.6f * sx(i))
                placed(sideX(sy(i)), h * (0.05f + 0.6f * sr(i)), k, 0f) {
                    drawPath(detail, safe, alpha = SAFE_INK_MAX_ALPHA * twinkle)
                }
            }
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Font 2x", showBackground = true, fontScale = 2f)
@Composable
internal fun TypeBackgroundGridPreview() {
    PokidexTheme {
        Surface {
            val spacing = MaterialTheme.spacing
            FlowRow(
                modifier = Modifier.padding(spacing.s),
                horizontalArrangement = Arrangement.spacedBy(spacing.s),
                verticalArrangement = Arrangement.spacedBy(spacing.s),
            ) {
                PokemonType.entries.forEach { type ->
                    Box(
                        Modifier
                            .width(PREVIEW_CELL_WIDTH)
                            .clip(MaterialTheme.shapes.medium)
                            .background(type.container),
                    ) {
                        TypeBackground(type, Modifier.matchParentSize())
                        Column(
                            Modifier.padding(start = spacing.s, end = spacing.s, top = PREVIEW_ART_SPACE, bottom = spacing.s),
                        ) {
                            Text(type.displayName, style = MaterialTheme.typography.titleMedium, color = type.onContainer)
                            Text(
                                formatDexNumber(type.ordinal + 1),
                                style = MaterialTheme.typography.labelLarge,
                                color = type.onContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}
