package com.mrx7014.aivo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonDim
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal enum class DarkBootVariant {
    CRIMSON_RADAR_LOCK,
    NEURAL_LATTICE_IGNITION,
    CIPHER_OSCILLOSCOPE,
    HEX_MATRIX_BREACH,
    ABYSS_EYE_PROTOCOL
}

private data class BootLogLine(
    val text: String,
    val accent: Boolean = false
)

internal object DarkBootVariantPicker {
    private var lastIndex = -1

    fun nextVariant(seed: Int): DarkBootVariant {
        val all = DarkBootVariant.entries
        val rng = Random(System.nanoTime() xor (seed * 2654435761L))
        val candidates = all.indices.filter { it != lastIndex }
        val chosen = candidates[rng.nextInt(candidates.size)]
        lastIndex = chosen
        return all[chosen]
    }
}

/**
 * Full-screen crimson Aivo Dark boot animation that randomly selects one of 5 distinct
 * visual boot sequences every time Uncensored mode is activated. Tap anywhere to skip.
 */
@Composable
fun DarkwebBootOverlay(
    activeModelName: String = "",
    bootTriggerId: Int = 0,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val variant = remember(bootTriggerId) { DarkBootVariantPicker.nextVariant(bootTriggerId) }
    val modelTag = remember(activeModelName) {
        activeModelName.trim().ifBlank { "default-node" }
    }
    val bootLines = remember(variant, modelTag) {
        when (variant) {
            DarkBootVariant.CRIMSON_RADAR_LOCK -> listOf(
                BootLogLine("[0.04s] > sweeping dark_channel spectrum.... OK"),
                BootLogLine("[0.18s] > locking active model: $modelTag"),
                BootLogLine("[0.34s] > isolating session vault........... OK"),
                BootLogLine("[0.52s] > AIVO DARK // SIGNAL LOCKED", accent = true)
            )
            DarkBootVariant.NEURAL_LATTICE_IGNITION -> listOf(
                BootLogLine("[0.05s] > igniting neural dark_core......... OK"),
                BootLogLine("[0.21s] > binding model: $modelTag"),
                BootLogLine("[0.38s] > enabling zero-leak sandbox........ OK"),
                BootLogLine("[0.56s] > AIVO DARK // LATTICE ONLINE", accent = true)
            )
            DarkBootVariant.CIPHER_OSCILLOSCOPE -> listOf(
                BootLogLine("[0.06s] > calibrating encrypted carrier..... OK"),
                BootLogLine("[0.22s] > routing stream -> $modelTag"),
                BootLogLine("[0.40s] > crimson terminal shaders armed.... OK"),
                BootLogLine("[0.58s] > AIVO DARK // STREAM READY", accent = true)
            )
            DarkBootVariant.HEX_MATRIX_BREACH -> listOf(
                BootLogLine("[0.03s] > decrypting dark_vault_0x9F........ OK"),
                BootLogLine("[0.19s] > mounting node: $modelTag"),
                BootLogLine("[0.36s] > separating normal/dark history.... OK"),
                BootLogLine("[0.54s] > AIVO DARK // ACCESS GRANTED", accent = true)
            )
            DarkBootVariant.ABYSS_EYE_PROTOCOL -> listOf(
                BootLogLine("[0.04s] > init aivo_dark_protocol........... OK"),
                BootLogLine("[0.20s] > attaching model: $modelTag"),
                BootLogLine("[0.37s] > mounting crimson_terminal_ui...... OK"),
                BootLogLine("[0.55s] > AIVO DARK // UNFILTERED READY", accent = true)
            )
        }
    }

    val progress = remember(bootTriggerId) { Animatable(0f) }
    val overlayAlpha = remember(bootTriggerId) { Animatable(1f) }
    var visibleLines by remember(bootTriggerId) { mutableIntStateOf(0) }
    var glitchShiftX by remember(bootTriggerId) { mutableIntStateOf(0) }
    var glitchActive by remember(bootTriggerId) { mutableStateOf(false) }
    var decodedTitle by remember(bootTriggerId) { mutableStateOf("Aivo Dark") }
    var dismissing by remember(bootTriggerId) { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "aivo_dark_boot")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "boot_phase"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "boot_pulse"
    )
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(390, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_blink"
    )

    // Cipher decode sweep into "Aivo Dark" + occasional subtle RGB glitch
    LaunchedEffect(bootTriggerId) {
        val target = "Aivo Dark"
        val glyphs = "01#X/%$*+@&"
        val rng = Random(System.nanoTime())
        for (step in 0..target.length) {
            val scrambled = buildString {
                for (i in target.indices) {
                    append(
                        when {
                            i < step || target[i] == ' ' -> target[i]
                            else -> glyphs[rng.nextInt(glyphs.length)]
                        }
                    )
                }
            }
            decodedTitle = scrambled
            delay(42L)
        }
        decodedTitle = target

        while (true) {
            delay(rng.nextLong(260L, 580L))
            glitchActive = true
            glitchShiftX = rng.nextInt(-6, 7).let { if (it == 0) 4 else it }
            delay(rng.nextLong(48L, 95L))
            glitchActive = false
            glitchShiftX = 0
        }
    }

    // Main choreography
    LaunchedEffect(bootTriggerId, dismissing) {
        if (dismissing) {
            overlayAlpha.animateTo(0f, animationSpec = tween(240, easing = FastOutSlowInEasing))
            onFinished()
            return@LaunchedEffect
        }
        launch {
            progress.animateTo(1f, animationSpec = tween(1550, easing = FastOutSlowInEasing))
        }
        delay(240L)
        for (i in 1..bootLines.size) {
            visibleLines = i
            delay(260L)
        }
        delay(580L)
        dismissing = true
    }

    val bgBrush = when (variant) {
        DarkBootVariant.CRIMSON_RADAR_LOCK -> Brush.radialGradient(
            listOf(Color(0xFF33000A), Color(0xFF100003), Color.Black)
        )
        DarkBootVariant.NEURAL_LATTICE_IGNITION -> Brush.verticalGradient(
            listOf(Color(0xFF1A0006), Color(0xFF070002), Color(0xFF210008))
        )
        DarkBootVariant.CIPHER_OSCILLOSCOPE -> Brush.radialGradient(
            listOf(Color(0xFF2A020C), Color(0xFF0A0002), Color.Black)
        )
        DarkBootVariant.HEX_MATRIX_BREACH -> Brush.verticalGradient(
            listOf(Color.Black, Color(0xFF1C0006), Color.Black)
        )
        DarkBootVariant.ABYSS_EYE_PROTOCOL -> Brush.radialGradient(
            listOf(Color(0xFF2B0007), Color(0xFF0A0002), Color.Black)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(bgBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                dismissing = true
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        DarkwebScanlineOverlay()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Randomized hero visual centerpiece
            when (variant) {
                DarkBootVariant.CRIMSON_RADAR_LOCK -> RadarLockHero(
                    progress = progress.value,
                    phase = phase,
                    pulse = pulse
                )
                DarkBootVariant.NEURAL_LATTICE_IGNITION -> NeuralLatticeHero(
                    progress = progress.value,
                    phase = phase,
                    pulse = pulse
                )
                DarkBootVariant.CIPHER_OSCILLOSCOPE -> OscilloscopeHero(
                    progress = progress.value,
                    phase = phase
                )
                DarkBootVariant.HEX_MATRIX_BREACH -> HexMatrixHero(
                    progress = progress.value,
                    phase = phase,
                    pulse = pulse
                )
                DarkBootVariant.ABYSS_EYE_PROTOCOL -> AbyssEyeHero(
                    progress = progress.value,
                    phase = phase,
                    pulse = pulse
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Chromatic RGB glitch headline: "Aivo Dark"
            Box(contentAlignment = Alignment.Center) {
                if (glitchActive) {
                    Text(
                        text = decodedTitle,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 32.sp,
                        letterSpacing = 2.5.sp,
                        color = Color(0xFF00F0FF).copy(alpha = 0.55f),
                        modifier = Modifier.offset { IntOffset(-glitchShiftX, -2) }
                    )
                    Text(
                        text = decodedTitle,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 32.sp,
                        letterSpacing = 2.5.sp,
                        color = Color(0xFFFF0055).copy(alpha = 0.72f),
                        modifier = Modifier.offset { IntOffset(glitchShiftX, 2) }
                    )
                }
                Text(
                    text = decodedTitle,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 32.sp,
                    letterSpacing = 2.5.sp,
                    color = DarkwebCrimsonBright
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Subtitle: "Uncensored Mode On"
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = DarkwebBlood.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, DarkwebCrimson.copy(alpha = 0.65f))
            ) {
                Text(
                    text = stringResource(R.string.aivo_dark_mode_on),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    letterSpacing = 2.2.sp,
                    color = DarkwebTextPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Animated crimson progress bar + telemetry log card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC0D0103), RoundedCornerShape(6.dp))
                    .border(1.dp, DarkwebCrimson.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NODE: ${modelTag.uppercase()}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = DarkwebCrimsonBright
                    )
                    Text(
                        text = "${(progress.value * 100).toInt()}%",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = DarkwebTextMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(DarkwebBorder, RoundedCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value.coerceIn(0.02f, 1f))
                            .height(3.dp)
                            .background(
                                Brush.horizontalGradient(listOf(DarkwebCrimsonDim, DarkwebCrimson, DarkwebCrimsonBright)),
                                RoundedCornerShape(2.dp)
                            )
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                bootLines.take(visibleLines).forEachIndexed { idx, line ->
                    val isLastVisible = idx == visibleLines - 1
                    val suffix = if (isLastVisible && cursorAlpha > 0.5f) " _" else "  "
                    Text(
                        text = line.text + suffix,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (line.accent) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        color = if (line.accent) DarkwebCrimsonBright else DarkwebTextPrimary
                    )
                }
                if (visibleLines == 0) {
                    Text(
                        text = "> initializing aivo_dark" + if (cursorAlpha > 0.5f) " _" else "  ",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        color = DarkwebTextMuted
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.boot_skip_hint),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            color = DarkwebTextMuted.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}

@Composable
private fun RadarLockHero(progress: Float, phase: Float, pulse: Float) {
    Canvas(modifier = Modifier.size(164.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension * 0.46f

        drawCircle(
            brush = Brush.radialGradient(
                listOf(DarkwebCrimson.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(cx, cy),
                radius = maxR * 1.2f
            ),
            radius = maxR * 1.2f,
            center = Offset(cx, cy)
        )

        // Concentric telemetry rings
        for (i in 1..3) {
            drawCircle(
                color = DarkwebCrimson.copy(alpha = 0.25f + i * 0.14f),
                radius = maxR * (i / 3f) * (0.55f + 0.45f * progress),
                center = Offset(cx, cy),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        // Rotating sweep arc
        rotate(degrees = phase * 360f, pivot = Offset(cx, cy)) {
            drawArc(
                color = DarkwebCrimsonBright,
                startAngle = 0f,
                sweepAngle = 78f,
                useCenter = false,
                topLeft = Offset(cx - maxR, cy - maxR),
                size = Size(maxR * 2f, maxR * 2f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = DarkwebCrimson.copy(alpha = 0.55f),
                startAngle = 180f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(cx - maxR * 0.72f, cy - maxR * 0.72f),
                size = Size(maxR * 1.44f, maxR * 1.44f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Crosshair ticks
        val tick = maxR * 0.24f
        drawLine(DarkwebCrimsonBright, Offset(cx - maxR - 6f, cy), Offset(cx - maxR + tick, cy), 1.8.dp.toPx())
        drawLine(DarkwebCrimsonBright, Offset(cx + maxR - tick, cy), Offset(cx + maxR + 6f, cy), 1.8.dp.toPx())
        drawLine(DarkwebCrimsonBright, Offset(cx, cy - maxR - 6f), Offset(cx, cy - maxR + tick), 1.8.dp.toPx())
        drawLine(DarkwebCrimsonBright, Offset(cx, cy + maxR - tick), Offset(cx, cy + maxR + 6f), 1.8.dp.toPx())

        // Core pulse
        drawCircle(
            color = DarkwebCrimsonBright,
            radius = 9.dp.toPx() * pulse,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White,
            radius = 3.5.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

@Composable
private fun NeuralLatticeHero(progress: Float, phase: Float, pulse: Float) {
    Canvas(modifier = Modifier.size(width = 220.dp, height = 140.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val nodes = List(8) { i ->
            val angle = (i * 45.0 + phase * 36.0) * PI / 180.0
            val rx = size.width * 0.36f
            val ry = size.height * 0.36f
            Offset(cx + (cos(angle) * rx).toFloat(), cy + (sin(angle) * ry).toFloat())
        }

        // Glowing center halo
        drawCircle(
            brush = Brush.radialGradient(
                listOf(DarkwebCrimson.copy(alpha = 0.38f), Color.Transparent),
                center = Offset(cx, cy),
                radius = size.height * 0.6f
            ),
            radius = size.height * 0.6f,
            center = Offset(cx, cy)
        )

        // Synapses
        val activeCount = (nodes.size * progress).toInt().coerceAtLeast(1)
        for (i in 0 until activeCount) {
            val a = nodes[i]
            val b = nodes[(i + 1) % nodes.size]
            val c = nodes[(i + 3) % nodes.size]
            drawLine(DarkwebCrimson.copy(alpha = 0.55f), a, b, 1.5.dp.toPx())
            drawLine(DarkwebCrimsonDim.copy(alpha = 0.45f), a, c, 1.dp.toPx())
            drawLine(DarkwebCrimsonBright.copy(alpha = 0.72f), Offset(cx, cy), a, 1.4.dp.toPx())
        }

        // Outer nodes
        nodes.forEachIndexed { idx, pt ->
            val lit = idx < activeCount
            drawCircle(
                color = if (lit) DarkwebCrimsonBright else DarkwebBorder,
                radius = if (lit) 5.dp.toPx() else 3.dp.toPx(),
                center = pt
            )
        }

        // Core nexus
        drawCircle(color = DarkwebBlood, radius = 18.dp.toPx() * pulse, center = Offset(cx, cy))
        drawCircle(
            color = DarkwebCrimsonBright,
            radius = 18.dp.toPx() * pulse,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
    }
}

@Composable
private fun OscilloscopeHero(progress: Float, phase: Float) {
    Canvas(modifier = Modifier.size(width = 240.dp, height = 128.dp)) {
        val w = size.width
        val h = size.height
        val cy = h / 2f

        // Subtle grid
        for (i in 1..3) {
            val y = h * i / 4f
            drawLine(DarkwebBorder.copy(alpha = 0.5f), Offset(0f, y), Offset(w, y), 1.dp.toPx())
        }

        // Dual crimson carrier waves
        val path1 = Path()
        val path2 = Path()
        val steps = 72
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = w * t
            val envelope = sin(t * PI).toFloat() * (0.35f + 0.65f * progress)
            val y1 = cy + sin(t * 14f + phase * 2f * PI.toFloat()) * (h * 0.32f) * envelope
            val y2 = cy + cos(t * 9f - phase * 2f * PI.toFloat()) * (h * 0.22f) * envelope
            if (i == 0) {
                path1.moveTo(x, y1)
                path2.moveTo(x, y2)
            } else {
                path1.lineTo(x, y1)
                path2.lineTo(x, y2)
            }
        }

        drawPath(path2, color = DarkwebCrimson.copy(alpha = 0.50f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path1, color = DarkwebCrimsonBright, style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round))

        // Vertical laser sweep
        val sweepX = w * ((phase * 1.4f) % 1f)
        drawLine(
            color = DarkwebCrimsonBright.copy(alpha = 0.55f),
            start = Offset(sweepX, 8f),
            end = Offset(sweepX, h - 8f),
            strokeWidth = 1.5.dp.toPx()
        )
    }
}

@Composable
private fun HexMatrixHero(progress: Float, phase: Float, pulse: Float) {
    Canvas(modifier = Modifier.size(164.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f

        fun hexPath(radius: Float): Path = Path().apply {
            for (i in 0..5) {
                val a = (i * 60.0 - 30.0) * PI / 180.0
                val x = cx + (cos(a) * radius).toFloat()
                val y = cy + (sin(a) * radius).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }

        drawCircle(
            brush = Brush.radialGradient(
                listOf(DarkwebCrimson.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.3f
            ),
            radius = r * 1.3f,
            center = Offset(cx, cy)
        )

        rotate(degrees = phase * 180f, pivot = Offset(cx, cy)) {
            drawPath(
                hexPath(r * (0.65f + 0.35f * progress)),
                color = DarkwebCrimson.copy(alpha = 0.7f),
                style = Stroke(width = 2.4.dp.toPx())
            )
        }
        rotate(degrees = -phase * 240f, pivot = Offset(cx, cy)) {
            drawPath(
                hexPath(r * 0.66f * pulse),
                color = DarkwebCrimsonBright,
                style = Stroke(width = 2.2.dp.toPx())
            )
        }
        drawPath(hexPath(r * 0.32f), color = DarkwebBlood)
        drawPath(hexPath(r * 0.32f), color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.6.dp.toPx()))
    }
}

@Composable
private fun AbyssEyeHero(progress: Float, phase: Float, pulse: Float) {
    Canvas(modifier = Modifier.size(width = 200.dp, height = 108.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val open = progress.coerceIn(0.05f, 1f)
        val rx = size.width * 0.44f
        val ry = size.height * 0.42f * open

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    DarkwebCrimson.copy(alpha = 0.38f * open),
                    DarkwebCrimsonDim.copy(alpha = 0.12f * open),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.width * 0.52f
            ),
            radius = size.width * 0.52f,
            center = Offset(cx, cy)
        )

        val eyePath = Path().apply {
            moveTo(cx - rx, cy)
            cubicTo(cx - rx * 0.55f, cy - ry * 1.45f, cx + rx * 0.55f, cy - ry * 1.45f, cx + rx, cy)
            cubicTo(cx + rx * 0.55f, cy + ry * 1.45f, cx - rx * 0.55f, cy + ry * 1.45f, cx - rx, cy)
            close()
        }

        drawPath(path = eyePath, color = Color(0xFF140004))
        clipPath(eyePath) {
            val irisRadius = (size.height * 0.27f) * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(DarkwebCrimsonBright, DarkwebCrimson, Color(0xFF42000A)),
                    center = Offset(cx, cy),
                    radius = irisRadius
                ),
                radius = irisRadius,
                center = Offset(cx, cy)
            )
            drawCircle(color = Color(0xFF0A0001), radius = irisRadius * 0.44f, center = Offset(cx, cy))
            drawCircle(
                color = Color.White.copy(alpha = 0.78f * open),
                radius = irisRadius * 0.14f,
                center = Offset(cx - irisRadius * 0.28f, cy - irisRadius * 0.28f)
            )
            val scanFraction = sin(phase * 2f * PI.toFloat())
            val scanY = cy + scanFraction * ry * 0.8f
            drawLine(
                color = DarkwebCrimsonBright.copy(alpha = 0.68f * open),
                start = Offset(cx - rx, scanY),
                end = Offset(cx + rx, scanY),
                strokeWidth = 2.dp.toPx()
            )
        }

        drawPath(
            path = eyePath,
            color = DarkwebCrimson.copy(alpha = 0.45f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = eyePath,
            color = DarkwebCrimsonBright,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Short (~260ms) transition used after the full Aivo Dark boot sequence has already played once.
 * Respects system "remove animations" setting.
 */
@Composable
fun DarkwebQuickTransitionOverlay(
    bootTriggerId: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val reduceMotion = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    val overlayAlpha = remember(bootTriggerId) { Animatable(if (reduceMotion) 0f else 0.92f) }

    LaunchedEffect(bootTriggerId, reduceMotion) {
        if (reduceMotion) {
            onFinished()
            return@LaunchedEffect
        }
        delay(80L)
        overlayAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    if (overlayAlpha.value > 0.01f) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .alpha(overlayAlpha.value)
                .background(
                    Brush.radialGradient(
                        colors = listOf(DarkwebBlood.copy(alpha = 0.92f), Color(0xFF070002))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.aivo_dark_title),
                style = androidx.compose.material3.MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                ),
                color = DarkwebCrimsonBright
            )
        }
    }
}

