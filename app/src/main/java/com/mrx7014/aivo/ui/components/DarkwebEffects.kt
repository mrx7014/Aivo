package com.mrx7014.aivo.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonDim
import com.mrx7014.aivo.ui.theme.DarkwebObsidian
import kotlinx.coroutines.delay
import kotlin.random.Random

private val MATRIX_GLYPHS = charArrayOf(
    '0', '1', '<', '>', '#', '$', '%', '&', 'X', '/', ':', ';', '+', '-', '*', '?', 'A', 'V', '0', '1'
)

/**
 * Animated crimson Matrix-rain canvas backdrop rendered behind screens when Uncensored Mode is active.
 * Kept intentionally low-contrast (~14-24% alpha) so chat and settings text remain crisp and readable.
 */
@Composable
fun DarkwebMatrixBackground(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val glyphSizePx = with(density) { 13.sp.toPx() }
    val colStepPx = with(density) { 20.dp.toPx() }

    var frameTick by remember { mutableLongStateOf(0L) }

    val state = remember { MatrixRainState() }
    val headPaint = remember(glyphSizePx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textSize = glyphSizePx
            color = DarkwebCrimsonBright.copy(alpha = 0.42f).toArgb()
        }
    }
    val trailPaint = remember(glyphSizePx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textSize = glyphSizePx
            color = DarkwebCrimsonDim.copy(alpha = 0.22f).toArgb()
        }
    }
    val faintPaint = remember(glyphSizePx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textSize = glyphSizePx
            color = DarkwebCrimsonDim.copy(alpha = 0.10f).toArgb()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(55L)
            frameTick++
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF160004),
                        DarkwebObsidian,
                        Color(0xFF0A0002)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick inside draw scope so only draw invalidates on each frame.
            val tick = frameTick
            val cols = (size.width / colStepPx).toInt().coerceAtLeast(1)
            val rows = (size.height / glyphSizePx).toInt().coerceAtLeast(1)
            state.ensureCapacity(cols, rows)

            // Subtle radial crimson vignette at top-center
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DarkwebCrimson.copy(alpha = 0.11f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.12f),
                    radius = size.width * 0.85f
                ),
                size = size
            )

            val nativeCanvas = drawContext.canvas.nativeCanvas
            if (tick != state.lastTick) {
                state.step(rows)
                state.lastTick = tick
            }

            for (c in 0 until cols) {
                val headRow = state.drops[c]
                val x = c * colStepPx + 4f
                val trailLen = state.trailLengths[c]
                for (offset in 0 until trailLen) {
                    val row = headRow - offset
                    if (row < 0 || row > rows) continue
                    val y = row * glyphSizePx
                    val glyphIndex = (c * 17 + row * 13 + (if (offset == 0) tick.toInt() else 0)) and 0x7FFFFFFF
                    val glyph = MATRIX_GLYPHS[glyphIndex % MATRIX_GLYPHS.size].toString()
                    val paint = when {
                        offset == 0 -> headPaint
                        offset <= 3 -> trailPaint
                        else -> faintPaint
                    }
                    nativeCanvas.drawText(glyph, x, y, paint)
                }
            }
        }
    }
}

private class MatrixRainState {
    var drops: IntArray = IntArray(0)
    var speeds: IntArray = IntArray(0)
    var trailLengths: IntArray = IntArray(0)
    var tickCounter: Int = 0
    var lastTick: Long = -1L
    private val rng = Random(0xA170D4)

    fun ensureCapacity(cols: Int, rows: Int) {
        if (drops.size == cols) return
        drops = IntArray(cols) { rng.nextInt(-rows, rows) }
        speeds = IntArray(cols) { rng.nextInt(1, 4) }
        trailLengths = IntArray(cols) { rng.nextInt(5, 11) }
    }

    fun step(rows: Int) {
        tickCounter++
        for (i in drops.indices) {
            if (tickCounter % speeds[i] == 0) {
                drops[i]++
                if (drops[i] - trailLengths[i] > rows && rng.nextFloat() > 0.88f) {
                    drops[i] = rng.nextInt(-8, 0)
                    speeds[i] = rng.nextInt(1, 4)
                    trailLengths[i] = rng.nextInt(5, 11)
                }
            }
        }
    }
}

/**
 * Non-interactive CRT horizontal scanline & subtle crimson frame vignette overlay for Uncensored Mode.
 */
@Composable
fun DarkwebScanlineOverlay(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val stepPx = with(density) { 4.dp.toPx() }
    val lineHeightPx = with(density) { 1.dp.toPx() }

    Canvas(modifier = modifier.fillMaxSize()) {
        var y = 0f
        while (y < size.height) {
            drawRect(
                color = Color.Black.copy(alpha = 0.16f),
                topLeft = Offset(0f, y),
                size = Size(size.width, lineHeightPx)
            )
            y += stepPx
        }
        // Subtle crimson top glow edge
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    DarkwebCrimson.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.08f
            ),
            size = Size(size.width, size.height * 0.08f)
        )
    }
}
