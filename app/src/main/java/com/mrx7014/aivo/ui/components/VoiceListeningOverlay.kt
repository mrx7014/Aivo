package com.mrx7014.aivo.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.voice.VoiceListeningPhase
import com.mrx7014.aivo.core.voice.VoiceState
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import kotlin.math.PI
import kotlin.math.sin

/**
 * Modern assistant-style bottom voice overlay with an original RMS-driven multi-color
 * flowing glow wave that adapts to Light, Dark, AMOLED, Dynamic Color, and Aivo Dark.
 *
 * Displays distinct Listening, Processing, and Error states, live partial transcript,
 * and clear Cancel & Done controls.
 */
@Composable
fun VoiceListeningOverlay(
    voiceState: VoiceState,
    errorMessage: String?,
    isUncensored: Boolean,
    onCancel: () -> Unit,
    onDone: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = voiceState.phase != VoiceListeningPhase.IDLE
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val animatedRms by animateFloatAsState(
        targetValue = if (voiceState.phase == VoiceListeningPhase.LISTENING) {
            voiceState.rmsLevel.coerceIn(0.08f, 1f)
        } else {
            0.05f
        },
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 95),
        label = "voice_rms_smooth"
    )

    val phaseShift = if (visible && !reduceMotion && voiceState.phase != VoiceListeningPhase.ERROR) {
        val infinite = rememberInfiniteTransition(label = "voice_wave_flow")
        val anim by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase_angle"
        )
        anim
    } else {
        0f
    }

    val waveColors = if (isUncensored) {
        listOf(DarkwebCrimson, DarkwebCrimsonBright, Color(0xFFFF6B35), DarkwebCrimson)
    } else {
        listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.primary
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(150)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = if (isUncensored) 10.dp else 26.dp,
                topEnd = if (isUncensored) 10.dp else 26.dp,
                bottomStart = if (isUncensored) 6.dp else 18.dp,
                bottomEnd = if (isUncensored) 6.dp else 18.dp
            ),
            color = if (isUncensored) DarkwebSurface else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    voiceState.phase == VoiceListeningPhase.ERROR -> MaterialTheme.colorScheme.error
                    isUncensored -> DarkwebCrimson.copy(alpha = 0.75f)
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                }
            ),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Status pill (Listening / Processing / Error)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (voiceState.phase) {
                        VoiceListeningPhase.LISTENING -> {
                            Surface(
                                shape = CircleShape,
                                color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.chat_listening),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
                            )
                        }
                        VoiceListeningPhase.PROCESSING -> {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.voice_listening_processing),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        VoiceListeningPhase.ERROR -> {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.voice_error_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        VoiceListeningPhase.IDLE -> Unit
                    }
                }

                // Live partial transcript or error text
                val displayCopy = when (voiceState.phase) {
                    VoiceListeningPhase.ERROR -> errorMessage.orEmpty().ifBlank {
                        stringResource(R.string.voice_error_unknown)
                    }
                    else -> voiceState.partialTranscript.ifBlank {
                        stringResource(R.string.voice_speak_now_hint)
                    }
                }
                Text(
                    text = displayCopy,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDirection = TextDirection.Content
                    ),
                    color = when {
                        voiceState.phase == VoiceListeningPhase.ERROR -> MaterialTheme.colorScheme.error
                        voiceState.partialTranscript.isBlank() -> MaterialTheme.colorScheme.onSurfaceVariant
                        isUncensored -> Color.White
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                // Original RMS-driven multi-color flowing glow wave (respects reduced motion)
                if (voiceState.phase != VoiceListeningPhase.ERROR) {
                    VoiceGlowWaveCanvas(
                        rms = animatedRms,
                        phaseShift = phaseShift,
                        colors = waveColors,
                        isProcessing = voiceState.phase == VoiceListeningPhase.PROCESSING,
                        reduceMotion = reduceMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    )
                }

                // Action controls: Cancel + Done (or Dismiss + Try again on Error)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_cancel))
                    }

                    if (voiceState.phase == VoiceListeningPhase.ERROR) {
                        Button(
                            onClick = onRetry,
                            colors = if (isUncensored) {
                                ButtonDefaults.buttonColors(
                                    containerColor = DarkwebCrimson,
                                    contentColor = Color.White
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.chat_retry))
                        }
                    } else {
                        Button(
                            onClick = onDone,
                            enabled = voiceState.phase == VoiceListeningPhase.LISTENING,
                            colors = if (isUncensored) {
                                ButtonDefaults.buttonColors(
                                    containerColor = DarkwebCrimson,
                                    contentColor = Color.White
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.voice_done))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceGlowWaveCanvas(
    rms: Float,
    phaseShift: Float,
    colors: List<Color>,
    isProcessing: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Soft ambient glow halo along the bottom wave band
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors[0].copy(alpha = (0.18f + rms * 0.24f).coerceAtMost(0.45f)),
                    colors[1].copy(alpha = (0.10f + rms * 0.14f).coerceAtMost(0.28f)),
                    Color.Transparent
                ),
                center = Offset(w / 2f, midY),
                radius = w * 0.55f
            )
        )

        if (reduceMotion) {
            // Calm non-animated level line for accessibility reduced-motion mode
            val barWidth = (w * (0.28f + rms * 0.62f)).coerceIn(w * 0.25f, w * 0.92f)
            val startX = (w - barWidth) / 2f
            drawLine(
                brush = Brush.horizontalGradient(colors),
                start = Offset(startX, midY),
                end = Offset(startX + barWidth, midY),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
            return@Canvas
        }

        // Three layered flowing sine waves modulated by voice RMS energy
        val layers = listOf(
            Triple(1.0f, 1.0f, 3.2.dp.toPx()),
            Triple(0.72f, 1.45f, 2.2.dp.toPx()),
            Triple(0.48f, 2.05f, 1.6.dp.toPx())
        )
        val steps = 56
        val baseAmp = if (isProcessing) h * 0.14f else (h * 0.11f + h * 0.34f * rms)

        layers.forEachIndexed { layerIdx, (ampMul, freqMul, strokeW) ->
            val path = Path()
            val amp = baseAmp * ampMul
            val layerPhase = phaseShift * (if (layerIdx % 2 == 0) 1f else -1.25f) + layerIdx * 1.1f
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val x = t * w
                // Smooth Hann-like envelope tapering to 0 at left and right edges
                val envelope = sin(t * PI).toFloat()
                val y = midY + sin((t * 2.0 * PI * freqMul).toFloat() + layerPhase) * amp * envelope
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val gradient = Brush.horizontalGradient(
                colors = colors.map { it.copy(alpha = (0.95f - layerIdx * 0.24f).coerceAtLeast(0.32f)) }
            )
            drawPath(
                path = path,
                brush = gradient,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
    }
}
