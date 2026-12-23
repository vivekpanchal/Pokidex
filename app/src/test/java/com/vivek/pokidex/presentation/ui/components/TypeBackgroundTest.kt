package com.vivek.pokidex.presentation.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.compositeOver
import com.vivek.pokidex.presentation.ui.theme.PokemonType
import com.vivek.pokidex.presentation.ui.theme.contrastRatio
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val EPS = 1e-4f
private const val GEOMETRY_EPS = 1e-3f
private const val MIN_CONTRAST = 4.5f
private const val MAX_FLASHES_PER_SECOND = 3f
private const val STEPS = 100
private const val HEADER_HEIGHT_PX = 800f

// Distance between two phases on the unit circle, so 0.999 and 0.001 are close.
private fun circularGap(a: Float, b: Float): Float {
    val d = abs(a - b)
    return min(d, 1f - d)
}

/**
 * Pinned contract for TypeBackground.kt (package components, all internal):
 *   const STILL_PHASE, ACCENT_TEXT_ALPHA, SAFE_INK_MAX_ALPHA: Float
 *   FIRE_ORANGE, FIRE_RED: opaque Color (extra FIRE flame layers)
 *   wrap01(x), edgeFade(t), loopWave(t, cycles, offset), loopDrift(t, cycles, offset): Float
 *   ringRadius(t, index, count, maxRadius): Float
 *   flashesPerSecond(type): Float
 *   textBandAlpha(yFraction, bandStart, bandEnd): Float; bandStart and bandEnd default to the old fixed band
 *   textBandFractions(textTopPx, headerHeightPx): Pair<Float, Float> = (bandStart, bandEnd) as header fractions
 *       bandEnd = textTopPx / headerHeightPx clamped to 0..1; 0 <= bandStart <= bandEnd
 *   safeInk(type), accentInk(type): opaque Color
 *   polygonPoints(cx, cy, radius, sides, rotation), starPoints(cx, cy, outer, inner, points, rotation): List<Offset>
 *   lightningPoints(seed, width, height, segments): List<Offset> with segments + 1 points
 */
class TypeBackgroundTest {

    @Test
    fun `stillPhase is a valid phase`() {
        assertTrue(STILL_PHASE >= 0f && STILL_PHASE < 1f)
    }

    @Test
    fun `wrap01 stays in zero to one for any input`() {
        for (i in -400..400) {
            val x = i / 37f
            val w = wrap01(x)
            assertTrue("wrap01($x)=$w", w >= 0f && w < 1f)
        }
        assertEquals(0.75f, wrap01(-0.25f), EPS)
        assertEquals(0.25f, wrap01(2.25f), EPS)
        assertEquals(0f, wrap01(1f), EPS)
    }

    @Test
    fun `edgeFade is bounded and zero at loop edges`() {
        for (i in 0..STEPS) {
            val f = edgeFade(i / STEPS.toFloat())
            assertTrue("edgeFade=$f", f >= 0f && f <= 1f)
        }
        assertEquals(0f, edgeFade(0f), EPS)
        assertEquals(0f, edgeFade(1f), EPS)
        assertEquals(1f, edgeFade(0.5f), EPS)
    }

    @Test
    fun `loopWave gives the same value at t0 and t1`() {
        for (cycles in 1..4) {
            for (offset in listOf(0f, 0.13f, 0.5f, 0.87f)) {
                assertEquals(loopWave(0f, cycles, offset), loopWave(1f, cycles, offset), EPS)
            }
        }
    }

    @Test
    fun `loopDrift gives the same phase at t0 and t1`() {
        for (cycles in 1..4) {
            for (offset in listOf(0f, 0.13f, 0.5f, 0.87f)) {
                val gap = circularGap(loopDrift(0f, cycles, offset), loopDrift(1f, cycles, offset))
                assertEquals(0f, gap, EPS)
            }
        }
    }

    @Test
    fun `ringRadius returns to its start value`() {
        for (count in 1..4) {
            for (index in 0 until count) {
                val start = ringRadius(0f, index, count, 1f)
                val end = ringRadius(1f, index, count, 1f)
                assertEquals(0f, circularGap(start, end), EPS)
                for (i in 0..STEPS) {
                    val r = ringRadius(i / STEPS.toFloat(), index, count, 10f)
                    assertTrue("radius=$r", r >= 0f && r <= 10f)
                }
            }
        }
    }

    @Test
    fun `only electric flashes and never more than three times per second`() {
        for (type in PokemonType.entries) {
            val rate = flashesPerSecond(type)
            assertTrue("${type.name} rate=$rate", rate >= 0f && rate <= MAX_FLASHES_PER_SECOND)
            if (type != PokemonType.ELECTRIC) assertEquals(type.name, 0f, rate, 0f)
        }
        assertTrue(flashesPerSecond(PokemonType.ELECTRIC) > 0f)
    }

    @Test
    fun `text stays readable over every type at maximum effect strength`() {
        assertEquals(19, PokemonType.entries.size)
        for (type in PokemonType.entries) {
            val safe = safeInk(type).copy(alpha = SAFE_INK_MAX_ALPHA).compositeOver(type.container)
            val accent = accentInk(type).copy(alpha = ACCENT_TEXT_ALPHA).compositeOver(type.container)
            assertTrue("${type.name} safe", contrastRatio(safe, type.onContainer) >= MIN_CONTRAST)
            assertTrue("${type.name} accent", contrastRatio(accent, type.onContainer) >= MIN_CONTRAST)
        }
    }

    @Test
    fun `fire flame layers keep the text readable`() {
        val fire = PokemonType.FIRE
        for (ink in listOf(FIRE_ORANGE, FIRE_RED)) {
            val over = ink.copy(alpha = ACCENT_TEXT_ALPHA).compositeOver(fire.container)
            assertTrue("$ink", contrastRatio(over, fire.onContainer) >= MIN_CONTRAST)
        }
    }

    @Test
    fun `textBandAlpha decreases down the header and ends at accent alpha`() {
        var previous = textBandAlpha(0f)
        assertTrue(previous <= 1f)
        for (i in 1..STEPS) {
            val a = textBandAlpha(i / STEPS.toFloat())
            assertTrue("alpha rose from $previous to $a at step $i", a <= previous + EPS)
            previous = a
        }
        assertEquals(ACCENT_TEXT_ALPHA, textBandAlpha(1f), EPS)
        assertTrue(textBandAlpha(0f) > textBandAlpha(1f))
        assertTrue(textBandAlpha(1f) >= 0f)
    }

    @Test
    fun `textBandFractions ends exactly where the text starts`() {
        val (_, endAtScale1) = textBandFractions(textTopPx = 560f, headerHeightPx = HEADER_HEIGHT_PX)
        val (_, endAtScale2) = textBandFractions(textTopPx = 420f, headerHeightPx = HEADER_HEIGHT_PX)
        assertEquals(0.7f, endAtScale1, EPS)
        // Larger text starts higher, so the soft area must start higher too.
        assertEquals(0.525f, endAtScale2, EPS)
        assertTrue(endAtScale2 < endAtScale1)
    }

    @Test
    fun `textBandFractions stays ordered and inside the header for any text position`() {
        for (top in -50..900 step 25) {
            val (start, end) = textBandFractions(textTopPx = top.toFloat(), headerHeightPx = HEADER_HEIGHT_PX)
            assertTrue("top=$top start=$start end=$end", start >= 0f && start <= end && end <= 1f)
        }
    }

    @Test
    fun `soft area covers the text at font scale 1 and 2`() {
        for (textTop in listOf(560f, 420f)) {
            val (start, end) = textBandFractions(textTopPx = textTop, headerHeightPx = HEADER_HEIGHT_PX)
            val topFraction = textTop / HEADER_HEIGHT_PX
            // Every row from the first text line to the bottom of the header is at or below accent alpha.
            for (i in 0..STEPS) {
                val y = topFraction + (1f - topFraction) * i / STEPS
                val a = textBandAlpha(y, start, end)
                assertTrue("textTop=$textTop y=$y alpha=$a", a <= ACCENT_TEXT_ALPHA + EPS)
            }
            // Above the soft area the effect keeps full strength.
            assertEquals(1f, textBandAlpha(0f, start, end), EPS)
        }
    }

    @Test
    fun `textBandAlpha handles an empty band when the text starts at the top`() {
        val (start, end) = textBandFractions(textTopPx = 0f, headerHeightPx = HEADER_HEIGHT_PX)
        assertEquals(0f, start, EPS)
        assertEquals(0f, end, EPS)
        assertEquals(ACCENT_TEXT_ALPHA, textBandAlpha(0f, start, end), EPS)
        assertEquals(ACCENT_TEXT_ALPHA, textBandAlpha(0.5f, start, end), EPS)
    }

    @Test
    fun `lightningPoints is deterministic per seed`() {
        for (seed in listOf(0, 1, 7, 42, -3, Int.MAX_VALUE)) {
            assertEquals(lightningPoints(seed, 200f, 300f, 8), lightningPoints(seed, 200f, 300f, 8))
        }
        assertNotEquals(lightningPoints(1, 200f, 300f, 8), lightningPoints(2, 200f, 300f, 8))
    }

    @Test
    fun `lightningPoints stays inside the bounds`() {
        for (seed in -20..60) {
            val points = lightningPoints(seed, 200f, 300f, 8)
            assertEquals(9, points.size)
            for (p in points) {
                assertTrue("seed=$seed x=${p.x}", p.x >= 0f && p.x <= 200f)
                assertTrue("seed=$seed y=${p.y}", p.y >= 0f && p.y <= 300f)
            }
        }
    }

    @Test
    fun `hexagon has equal radius and repeats after a full turn`() {
        val base = polygonPoints(50f, 60f, 20f, 6, 0f)
        assertEquals(6, base.size)
        base.forEach { assertEquals(20f, hypot(it.x - 50f, it.y - 60f), GEOMETRY_EPS) }
        assertSamePoints(base, polygonPoints(50f, 60f, 20f, 6, (2 * PI).toFloat()))
        // One sixth turn maps the hexagon onto itself.
        assertSamePointSet(base, polygonPoints(50f, 60f, 20f, 6, (PI / 3).toFloat()))
    }

    @Test
    fun `star alternates radii and repeats after a full turn`() {
        val base = starPoints(50f, 60f, 20f, 8f, 5, 0f)
        assertEquals(10, base.size)
        base.forEachIndexed { i, p ->
            val expected = if (i % 2 == 0) 20f else 8f
            assertEquals(expected, hypot(p.x - 50f, p.y - 60f), GEOMETRY_EPS)
        }
        assertSamePoints(base, starPoints(50f, 60f, 20f, 8f, 5, (2 * PI).toFloat()))
        assertSamePointSet(base, starPoints(50f, 60f, 20f, 8f, 5, (2 * PI / 5).toFloat()))
    }

    private fun assertSamePoints(expected: List<Offset>, actual: List<Offset>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (e, a) ->
            assertEquals(e.x, a.x, GEOMETRY_EPS)
            assertEquals(e.y, a.y, GEOMETRY_EPS)
        }
    }

    private fun assertSamePointSet(expected: List<Offset>, actual: List<Offset>) {
        assertEquals(expected.size, actual.size)
        expected.forEach { e ->
            assertTrue("missing $e", actual.any { abs(it.x - e.x) < GEOMETRY_EPS && abs(it.y - e.y) < GEOMETRY_EPS })
        }
    }
}
