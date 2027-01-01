package com.mrx7014.aivo.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.data.local.entity.UsageLimitEntity
import com.mrx7014.aivo.data.remote.UsageLimitEvaluation
import com.mrx7014.aivo.data.remote.UsageLimitMetric
import com.mrx7014.aivo.data.remote.UsageLimitSeverity
import com.mrx7014.aivo.data.remote.UsageLimitSource
import com.mrx7014.aivo.data.repository.UsageModelBreakdown
import com.mrx7014.aivo.data.repository.UsageRepository
import com.mrx7014.aivo.data.repository.UsageSummarySnapshot
import com.mrx7014.aivo.data.repository.UsageTimeRange
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.ModelBrandLogo
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import com.mrx7014.aivo.ui.theme.AivoTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UsageSubScreen(
    summary: UsageSummarySnapshot,
    selectedRange: UsageTimeRange,
    providers: List<ProviderConfig>,
    innerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onSelectRange: (UsageTimeRange) -> Unit,
    onSaveDailyLimit: (providerId: String, providerName: String, dailyReq: Int?, dailyTok: Long?) -> Unit,
    onResetUsage: () -> Unit
) {
    var editingLimitProvider by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val providerById = remember(providers) { providers.associateBy { it.id } }
    val allKnownProviders = remember(providers, summary.limitsByProviderId, summary.breakdowns) {
        val map = LinkedHashMap<String, String>()
        providers.forEach { map[it.id] = it.name }
        summary.limitsByProviderId.forEach { (id, lim) -> map.putIfAbsent(id, lim.providerName) }
        summary.breakdowns.forEach { b -> map.putIfAbsent(b.providerId, b.providerName) }
        map.entries.map { it.key to it.value }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Time range filter chips (Today / 7 days / 30 days)
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UsageTimeRange.entries.forEach { range ->
                    val label = when (range) {
                        UsageTimeRange.TODAY -> stringResource(R.string.usage_range_today)
                        UsageTimeRange.LAST_7_DAYS -> stringResource(R.string.usage_range_7d)
                        UsageTimeRange.LAST_30_DAYS -> stringResource(R.string.usage_range_30d)
                    }
                    FilterChip(
                        selected = selectedRange == range,
                        onClick = { onSelectRange(range) },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Totals card (Requests, Input tokens, Output tokens + clear API vs Estimate badge)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_usage_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (summary.totalRequests > 0) {
                            val badgeText = when {
                                summary.isPurelyEstimated -> stringResource(R.string.usage_estimated_badge)
                                summary.hasAnyEstimates -> stringResource(R.string.usage_mixed_badge)
                                else -> stringResource(R.string.usage_api_reported_badge)
                            }
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (summary.hasAnyEstimates) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (summary.hasAnyEstimates) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UsageStatTile(
                            label = stringResource(R.string.usage_total_requests),
                            value = summary.totalRequests.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        UsageStatTile(
                            label = stringResource(R.string.usage_input_tokens),
                            value = UsageRepository.formatTokenCount(summary.totalInputTokens),
                            modifier = Modifier.weight(1f)
                        )
                        UsageStatTile(
                            label = stringResource(R.string.usage_output_tokens),
                            value = UsageRepository.formatTokenCount(summary.totalOutputTokens),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.usage_local_privacy_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Provider limits section (API rate-limit headers or custom user daily limits)
        if (allKnownProviders.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.usage_provider_limits_section),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(allKnownProviders, key = { "limit_${it.first}" }) { (providerId, providerName) ->
                val eval = summary.providerEvaluations[providerId]
                val savedLimit = summary.limitsByProviderId[providerId]
                val preset = providerById[providerId]?.preset ?: ProviderPreset.CUSTOM
                ProviderLimitCard(
                    providerName = providerName,
                    preset = preset,
                    evaluation = eval,
                    savedLimit = savedLimit,
                    onEditLimit = { editingLimitProvider = providerId to providerName }
                )
            }
        }

        // Per-provider and model breakdown
        item {
            Text(
                text = stringResource(R.string.usage_by_provider_model),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (summary.breakdowns.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = stringResource(R.string.usage_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.usage_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(summary.breakdowns, key = { "${it.providerId}_${it.modelId}" }) { item ->
                val preset = providerById[item.providerId]?.preset ?: ProviderPreset.CUSTOM
                UsageBreakdownRow(item = item, providerPreset = preset)
            }
        }

        // Reset button
        item {
            OutlinedButton(
                onClick = { showResetConfirm = true },
                enabled = summary.totalRequests > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(top = 4.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.usage_reset_btn))
            }
        }
    }

    editingLimitProvider?.let { (providerId, providerName) ->
        val existing = summary.limitsByProviderId[providerId]
        DailyLimitEditorDialog(
            providerName = providerName,
            initialRequests = existing?.userDailyRequestLimit,
            initialTokens = existing?.userDailyTokenLimit,
            onDismiss = { editingLimitProvider = null },
            onSave = { req, tok ->
                onSaveDailyLimit(providerId, providerName, req, tok)
                editingLimitProvider = null
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.usage_reset_title)) },
            text = { Text(stringResource(R.string.usage_reset_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetUsage()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.usage_reset_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun UsageStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProviderLimitCard(
    providerName: String,
    preset: ProviderPreset,
    evaluation: UsageLimitEvaluation?,
    savedLimit: UsageLimitEntity?,
    onEditLimit: () -> Unit
) {
    val isReached = evaluation?.severity == UsageLimitSeverity.REACHED
    val isWarning = evaluation?.severity == UsageLimitSeverity.WARNING_80
    val containerColor = when {
        isReached -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        isWarning -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        isReached -> MaterialTheme.colorScheme.error
        isWarning -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        onClick = onEditLimit,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProviderLogoBadge(preset = preset, size = 28.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = providerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sourceLabel = when (evaluation?.source) {
                        UsageLimitSource.API_HEADER -> stringResource(R.string.usage_limit_source_header)
                        UsageLimitSource.CUSTOM_DAILY -> stringResource(R.string.usage_limit_source_custom)
                        null -> stringResource(R.string.usage_limit_not_set)
                    }
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(
                        if (savedLimit?.userDailyRequestLimit != null || savedLimit?.userDailyTokenLimit != null) {
                            R.string.usage_edit_daily_limit
                        } else {
                            R.string.usage_set_daily_limit
                        }
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (evaluation != null) {
                val progress = (evaluation.used.toFloat() / evaluation.limit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = when {
                        isReached -> MaterialTheme.colorScheme.error
                        isWarning -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
                val progressLine = when (evaluation.metric) {
                    UsageLimitMetric.REQUESTS -> stringResource(
                        R.string.usage_limit_progress_requests,
                        evaluation.used.toInt(),
                        evaluation.limit.toInt(),
                        evaluation.percentUsed
                    )
                    UsageLimitMetric.TOKENS -> stringResource(
                        R.string.usage_limit_progress_tokens,
                        UsageRepository.formatTokenCount(evaluation.used),
                        UsageRepository.formatTokenCount(evaluation.limit),
                        evaluation.percentUsed
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = progressLine,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    evaluation.resetText?.let { reset ->
                        Text(
                            text = stringResource(R.string.usage_limit_reset_hint, reset),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isReached || isWarning) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isReached) Icons.Rounded.ErrorOutline else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (isReached) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isReached) {
                                stringResource(R.string.usage_limit_reached_banner, providerName, progressLine)
                            } else {
                                stringResource(R.string.usage_limit_warning_banner, providerName, evaluation.percentUsed, progressLine)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isReached) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageBreakdownRow(
    item: UsageModelBreakdown,
    providerPreset: ProviderPreset
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModelBrandLogo(modelId = item.modelId, providerPreset = providerPreset, size = 34.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = FriendlyModelName.format(item.modelId),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.providerName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.usage_tokens_pair,
                        UsageRepository.formatTokenCount(item.totalInputTokens),
                        UsageRepository.formatTokenCount(item.totalOutputTokens)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.usage_requests_count, item.requestCount),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                val sourceBadge = when {
                    item.isPureEstimate -> stringResource(R.string.usage_estimated_badge)
                    item.hasEstimates -> stringResource(R.string.usage_mixed_badge)
                    else -> stringResource(R.string.usage_api_reported_badge)
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (item.hasEstimates) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = sourceBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.hasEstimates) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyLimitEditorDialog(
    providerName: String,
    initialRequests: Int?,
    initialTokens: Long?,
    onDismiss: () -> Unit,
    onSave: (dailyRequests: Int?, dailyTokens: Long?) -> Unit
) {
    var reqText by remember { mutableStateOf(initialRequests?.toString().orEmpty()) }
    var tokText by remember { mutableStateOf(initialTokens?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.usage_limit_dialog_title, providerName),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.usage_limit_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reqText,
                    onValueChange = { reqText = it.filter(Char::isDigit).take(8) },
                    label = { Text(stringResource(R.string.usage_limit_requests_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tokText,
                    onValueChange = { tokText = it.filter(Char::isDigit).take(12) },
                    label = { Text(stringResource(R.string.usage_limit_tokens_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        reqText.trim().toIntOrNull()?.takeIf { it > 0 },
                        tokText.trim().toLongOrNull()?.takeIf { it > 0L }
                    )
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Preview(name = "Usage Light 360dp", widthDp = 360, heightDp = 760)
@Preview(name = "Usage Arabic Dark 1.5x", widthDp = 360, heightDp = 760, locale = "ar", fontScale = 1.5f)
@Composable
private fun PreviewUsageSubScreen() {
    val sampleProviders = listOf(
        ProviderConfig(
            id = "p-or",
            name = "OpenRouter",
            preset = ProviderPreset.OPENROUTER,
            baseUrl = ProviderPreset.OPENROUTER.defaultBaseUrl,
            defaultModel = "deepseek/deepseek-r1:free",
            hasApiKey = true
        ),
        ProviderConfig(
            id = "p-gem",
            name = "Google Gemini",
            preset = ProviderPreset.GOOGLE,
            baseUrl = ProviderPreset.GOOGLE.defaultBaseUrl,
            defaultModel = "gemini-3.8-flash",
            hasApiKey = true
        )
    )
    val sampleSummary = UsageSummarySnapshot(
        range = UsageTimeRange.TODAY,
        totalRequests = 44,
        totalInputTokens = 18_420,
        totalOutputTokens = 9_610,
        apiInputTokens = 15_200,
        apiOutputTokens = 8_100,
        estimatedInputTokens = 3_220,
        estimatedOutputTokens = 1_510,
        reportedRequestCount = 38,
        estimatedRequestCount = 6,
        breakdowns = listOf(
            UsageModelBreakdown(
                providerId = "p-or",
                providerName = "OpenRouter",
                modelId = "deepseek/deepseek-r1:free",
                requestCount = 38,
                reportedRequestCount = 38,
                estimatedRequestCount = 0,
                apiInputTokens = 15_200,
                apiOutputTokens = 8_100,
                estimatedInputTokens = 0,
                estimatedOutputTokens = 0
            ),
            UsageModelBreakdown(
                providerId = "p-gem",
                providerName = "Google Gemini",
                modelId = "gemini-3.8-flash",
                requestCount = 6,
                reportedRequestCount = 0,
                estimatedRequestCount = 6,
                apiInputTokens = 0,
                apiOutputTokens = 0,
                estimatedInputTokens = 3_220,
                estimatedOutputTokens = 1_510
            )
        ),
        providerEvaluations = mapOf(
            "p-or" to UsageLimitEvaluation(
                providerId = "p-or",
                providerName = "OpenRouter",
                severity = UsageLimitSeverity.WARNING_80,
                source = UsageLimitSource.API_HEADER,
                metric = UsageLimitMetric.REQUESTS,
                used = 42,
                limit = 50,
                percentUsed = 84,
                resetText = "4h 12m"
            )
        )
    )
    AivoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            UsageSubScreen(
                summary = sampleSummary,
                selectedRange = UsageTimeRange.TODAY,
                providers = sampleProviders,
                innerPadding = PaddingValues(0.dp),
                contentPadding = PaddingValues(16.dp),
                onSelectRange = {},
                onSaveDailyLimit = { _, _, _, _ -> },
                onResetUsage = {}
            )
        }
    }
}
