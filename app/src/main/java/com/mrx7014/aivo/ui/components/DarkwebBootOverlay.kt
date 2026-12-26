package com.mrx7014.aivo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonDim
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class BootLogLine(
    val text: String,
    val accent: Boolean = false
)

private val BOOT_SEQUENCE = listOf(
    BootLogLine("[0.04s] > init dark_link_protocol........... OK"),
    BootLogLine("[0.19s] > routing -> darkc0de-chat.hf.space. OK"),
    BootLogLine("[0.37s] > mounting crimson_terminal_ui...... OK"),
    BootLogLine("[0.54s] > pii_scrub_guard armed............. OK"),
    BootLogLine("[0.72s] > ACCESS GRANTED // UNFILTERED", accent = true)
)

/**
 * Full-screen crimson darkweb boot animation shown when the user enables Uncensored Mode.
 * Features an opening glowing red eye, RGB chromatic-glitch headline, sequential terminal logs,
 * and tap-anywhere-to-skip.
 */
@Composable
fun DarkwebBootOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val eyeOpen = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    var visibleLines by remember { mutableIntStateOf(0) }
    var glitchShiftX by remember { mutableIntStateOf(0) }
    var glitchActive by remember { mutableStateOf(false) }
    var dismissing by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "darkweb_boot")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_blink"
    )
    val irisPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iris_pulse"
    )
    val scanLineFraction by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eye_scan"
    )

    // Chromatic glitch jitter loop
    LaunchedEffect(Unit) {
        val rng = Random(System.currentTimeMillis())
        while (true) {
            delay(rng.nextLong(220L, 520L))
            glitchActive = true
            glitchShiftX = rng.nextInt(-6, 7).let { if (it == 0) 4 else it }
            delay(rng.nextLong(55L, 110L))
            glitchActive = false
            glitchShiftX = 0
        }
    }

    // Main boot choreography
    LaunchedEffect(dismissing) {
        if (dismissing) {
            overlayAlpha.animateTo(0f, animationSpec = tween(260, easing = FastOutSlowInEasing))
            onFinished()
            return@LaunchedEffect
        }
        eyeOpen.animateTo(1f, animationSpec = tween(620, easing = FastOutSlowInEasing))
        for (i in 1..BOOT_SEQUENCE.size) {
            delay(270L)
            visibleLines = i
        }
        delay(680L)
        dismissing = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF280007),
                        Color(0xFF0A0002),
                        Color.Black
                    )
                )
            )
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
            // Opening glowing crimson almond eye
            Canvas(
                modifier = Modifier.size(width = 200.dp, height = 104.dp)
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val open = eyeOpen.value.coerceIn(0.03f, 1f)
                val rx = size.width * 0.44f
                val ry = size.height * 0.42f * open

                // Outer crimson bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            DarkwebCrimson.copy(alpha = 0.36f * open),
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

                // Fill inside eye & clip iris/scanline
                drawPath(path = eyePath, color = Color(0xFF140004))
                clipPath(eyePath) {
                    val irisRadius = (size.height * 0.27f) * irisPulse
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                DarkwebCrimsonBright,
                                DarkwebCrimson,
                                Color(0xFF42000A)
                            ),
                            center = Offset(cx, cy),
                            radius = irisRadius
                        ),
                        radius = irisRadius,
                        center = Offset(cx, cy)
                    )
                    // Dark slit pupil
                    drawCircle(
                        color = Color(0xFF0A0001),
                        radius = irisRadius * 0.44f,
                        center = Offset(cx, cy)
                    )
                    // Specular highlight
                    drawCircle(
                        color = Color.White.copy(alpha = 0.75f * open),
                        radius = irisRadius * 0.14f,
                        center = Offset(cx - irisRadius * 0.28f, cy - irisRadius * 0.28f)
                    )
                    // Horizontal crimson scanner beam
                    val scanY = cy + scanLineFraction * ry * 0.8f
                    drawLine(
                        color = DarkwebCrimsonBright.copy(alpha = 0.65f * open),
                        start = Offset(cx - rx, scanY),
                        end = Offset(cx + rx, scanY),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Glowing crimson almond outline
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

            Spacer(modifier = Modifier.height(22.dp))

            // Chromatic RGB glitch headline
            Box(contentAlignment = Alignment.Center) {
                if (glitchActive) {
                    Text(
                        text = "XORTRON://DARK",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 30.sp,
                        letterSpacing = 3.sp,
                        color = Color(0xFF00F0FF).copy(alpha = 0.55f),
                        modifier = Modifier.offset { IntOffset(-glitchShiftX, -2) }
                    )
                    Text(
                        text = "XORTRON://DARK",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 30.sp,
                        letterSpacing = 3.sp,
                        color = Color(0xFFFF0055).copy(alpha = 0.70f),
                        modifier = Modifier.offset { IntOffset(glitchShiftX, 2) }
                    )
                }
                Text(
                    text = "XORTRON://DARK",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 30.sp,
                    letterSpacing = 3.sp,
                    color = DarkwebCrimson
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "XORTRON // UNCENSORED OVERRIDE",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 2.4.sp,
                color = DarkwebTextMuted
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Terminal boot log card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC0D0103), RoundedCornerShape(4.dp))
                    .border(1.dp, DarkwebCrimson.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BOOT_SEQUENCE.take(visibleLines).forEachIndexed { idx, line ->
                    val isLastVisible = idx == visibleLines - 1
                    val suffix = if (isLastVisible && cursorAlpha > 0.5f) " _" else "  "
                    Text(
                        text = line.text + suffix,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (line.accent) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = if (line.accent) DarkwebCrimsonBright else DarkwebTextPrimary
                    )
                }
                if (visibleLines == 0) {
                    Text(
                        text = "> waking dark_core" + if (cursorAlpha > 0.5f) " _" else "  ",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = DarkwebTextMuted
                    )
                }
            }
        }

        // Bottom tap-to-skip hint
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
