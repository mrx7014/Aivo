package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.data.remote.UsageLimitEvaluation
import com.mrx7014.aivo.data.remote.UsageLimitSeverity
import com.mrx7014.aivo.data.repository.UsageSummarySnapshot
import com.mrx7014.aivo.data.repository.UsageTimeRange
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.ui.screens.settings.UsageSubScreen

/**
 * Compact circular Usage Ring button for the Chat Header (never shown on the Home screen).
 * - Fills proportionally when the active provider/model limit is known.
 * - Highlights in warning color at >= 80% and error color at 100%.
 * - Tapping slides open [ChatUsageTopOverlayCard] with the full Settings Usage data.
 */
@Composable
internal fun ChatHeaderUsageRingButton(
    evaluation: UsageLimitEvaluation?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cd = stringResource(R.string.chat_usage_ring_cd)
    val fraction = ((evaluation?.percentUsed ?: 0) / 100f).coerceIn(0f, 1f)
    val hasKnownLimit = evaluation != null && evaluation.severity != UsageLimitSeverity.NONE

    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val ringColor = when (evaluation?.severity) {
        UsageLimitSeverity.REACHED -> MaterialTheme.colorScheme.error
        UsageLimitSeverity.WARNING_80 -> MaterialTheme.colorScheme.tertiary
        UsageLimitSeverity.OK -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    }

    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .semantics {
                role = Role.Button
                contentDescription = cd
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(28.dp)
        ) {
            Canvas(modifier = Modifier.size(26.dp)) {
                val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                if (hasKnownLimit) {
                    val sweep = (fraction * 360f).coerceAtLeast(12f)
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke
                    )
                }
            }
            if (hasKnownLimit && evaluation != null) {
                Text(
                    text = "${(fraction * 100).toInt().coerceAtMost(99)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ringColor,
                    maxLines = 1
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = ringColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Top-sliding Usage Card overlaid on ChatScreen showing the exact same data & controls as the
 * Settings Usage screen (Today / 7d / 30d, totals, API vs estimate badge, provider limits editor,
 * per-provider/model breakdown, and reset). Respects system "remove animations".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChatUsageTopOverlayCard(
    visible: Boolean,
    summary: UsageSummarySnapshot,
    selectedRange: UsageTimeRange,
    providers: List<ProviderConfig>,
    onSelectRange: (UsageTimeRange) -> Unit,
    onSaveDailyLimit: (providerId: String, providerName: String, dailyReq: Int?, dailyTok: Long?) -> Unit,
    onResetUsage: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) fadeIn(tween(0)) else fadeIn(tween(180)),
        exit = if (reduceMotion) fadeOut(tween(0)) else fadeOut(tween(150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) {
            fadeIn(tween(0))
        } else {
            slideInVertically(animationSpec = tween(240)) { -it } + fadeIn(tween(180))
        },
        exit = if (reduceMotion) {
            fadeOut(tween(0))
        } else {
            slideOutVertically(animationSpec = tween(200)) { -it } + fadeOut(tween(150))
        }
    ) {
        Surface(
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp)
                .heightIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.chat_usage_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.chat_usage_card_close)
                        )
                    }
                }
                UsageSubScreen(
                    summary = summary,
                    selectedRange = selectedRange,
                    providers = providers,
                    innerPadding = PaddingValues(0.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                    onSelectRange = onSelectRange,
                    onSaveDailyLimit = onSaveDailyLimit,
                    onResetUsage = onResetUsage
                )
            }
        }
    }
}
