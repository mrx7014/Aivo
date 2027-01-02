package com.mrx7014.aivo.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R

object TourTargetId {
    const val NEW_CHAT = "tour_new_chat"
    const val PRIVATE_CHAT = "tour_private_chat"
    const val TAB_MODELS = "tour_tab_models"
    const val TAB_SETTINGS = "tour_tab_settings"
}

object ScreenHintId {
    const val CHAT_BASICS = "hint_chat_basics"
    const val MODELS_BASICS = "hint_models_basics"
}

data class TourStepSpec(
    val targetId: String,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int
)

val DEFAULT_GUIDED_TOUR_STEPS: List<TourStepSpec> = listOf(
    TourStepSpec(
        targetId = TourTargetId.NEW_CHAT,
        titleRes = R.string.tour_step_new_chat_title,
        bodyRes = R.string.tour_step_new_chat_body
    ),
    TourStepSpec(
        targetId = TourTargetId.PRIVATE_CHAT,
        titleRes = R.string.tour_step_private_title,
        bodyRes = R.string.tour_step_private_body
    ),
    TourStepSpec(
        targetId = TourTargetId.TAB_MODELS,
        titleRes = R.string.tour_step_models_title,
        bodyRes = R.string.tour_step_models_body
    ),
    TourStepSpec(
        targetId = TourTargetId.TAB_SETTINGS,
        titleRes = R.string.tour_step_settings_title,
        bodyRes = R.string.tour_step_settings_body
    )
)

class TourSpotlightRegistry {
    val targets = mutableStateMapOf<String, Rect>()

    fun register(id: String, rect: Rect) {
        if (!rect.isEmpty) {
            targets[id] = rect
        }
    }

    fun unregister(id: String) {
        targets.remove(id)
    }
}

val LocalTourSpotlightRegistry = compositionLocalOf<TourSpotlightRegistry?> { null }

/**
 * Registers a live control's bounds so [GuidedTourOverlay] can spotlight the real UI element.
 */
fun Modifier.tourSpotlightTarget(id: String): Modifier = composed {
    val registry = LocalTourSpotlightRegistry.current ?: return@composed this
    DisposableEffect(registry, id) {
        onDispose { registry.unregister(id) }
    }
    this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            registry.register(id, coords.boundsInRoot())
        }
    }
}

/**
 * Interactive first-launch spotlight tour highlighting live controls with gentle sound cues,
 * Mute toggle (respecting silent mode), Back/Next navigation, and an always-visible Skip button.
 */
@Composable
fun GuidedTourOverlay(
    steps: List<TourStepSpec>,
    registry: TourSpotlightRegistry,
    muted: Boolean,
    onToggleMute: () -> Unit,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) return
    val context = LocalContext.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current

    var currentIndex by remember { mutableIntStateOf(0) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val safeIndex = currentIndex.coerceIn(0, steps.lastIndex)
    val currentStep = steps[safeIndex]
    val rawTargetRect = registry.targets[currentStep.targetId]

    // Play a soft chime when advancing steps (strictly respects muted + system silent mode).
    LaunchedEffect(safeIndex) {
        TourSoundPlayer.playStepCue(
            context = context,
            muted = muted,
            isFinal = safeIndex == steps.lastIndex
        )
    }

    val paddingPx = with(density) { 8.dp.toPx() }
    val cornerPx = with(density) { 16.dp.toPx() }
    val strokePx = with(density) { 2.dp.toPx() }

    val expandedRect = if (rawTargetRect != null && !rawTargetRect.isEmpty) {
        Rect(
            left = (rawTargetRect.left - paddingPx).coerceAtLeast(0f),
            top = (rawTargetRect.top - paddingPx).coerceAtLeast(0f),
            right = (rawTargetRect.right + paddingPx).coerceAtMost(containerSize.width.toFloat().coerceAtLeast(rawTargetRect.right)),
            bottom = (rawTargetRect.bottom + paddingPx).coerceAtMost(containerSize.height.toFloat().coerceAtLeast(rawTargetRect.bottom))
        )
    } else {
        Rect.Zero
    }

    val animatedRect by animateRectAsState(
        targetValue = expandedRect,
        animationSpec = AivoMotion.mediumTween(reduceMotion),
        label = "tour_spotlight_rect"
    )

    val spotlightBorderColor = MaterialTheme.colorScheme.primary
    val targetInLowerHalf = if (containerSize.height > 0 && !expandedRect.isEmpty) {
        expandedRect.center.y > containerSize.height * 0.52f
    } else {
        false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { /* consume background taps during guided tour */ }
            )
    ) {
        // Dimmed scrim with transparent spotlight cutout over the live control
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.72f))
            if (!animatedRect.isEmpty) {
                val topLeft = Offset(animatedRect.left, animatedRect.top)
                val rectSize = Size(animatedRect.width, animatedRect.height)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )
                drawRoundRect(
                    color = spotlightBorderColor,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = strokePx)
                )
            }
        }

        // Card positioned safely away from the spotlighted element (top or bottom half)
        val cardAlignment = if (targetInLowerHalf) Alignment.TopCenter else Alignment.BottomCenter
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .align(cardAlignment)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header row: step counter, Mute toggle, and always-visible Skip button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.tour_step_counter, safeIndex + 1, steps.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(
                                if (muted) R.string.tour_unmute_cd else R.string.tour_mute_cd
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(text = stringResource(R.string.tour_skip))
                    }
                }

                Text(
                    text = stringResource(currentStep.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(currentStep.bodyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (safeIndex > 0) {
                        OutlinedButton(
                            onClick = { currentIndex = (safeIndex - 1).coerceAtLeast(0) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.tour_back))
                        }
                    }
                    Button(
                        onClick = {
                            if (safeIndex < steps.lastIndex) {
                                currentIndex = safeIndex + 1
                            } else {
                                onFinish()
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            stringResource(
                                if (safeIndex < steps.lastIndex) R.string.tour_next else R.string.tour_done
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact one-time contextual hint card shown once per screen and dismissed permanently until
 * the user replays the guided tour from Settings.
 */
@Composable
fun OneTimeScreenHintCard(
    visible: Boolean,
    title: String,
    body: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    AnimatedVisibility(
        visible = visible,
        enter = AivoMotion.expandEnter(reduceMotion),
        exit = AivoMotion.collapseExit(reduceMotion),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.hint_got_it))
                }
            }
        }
    }
}
