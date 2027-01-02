package com.mrx7014.aivo.ui.screens.topmodels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.ui.components.ModelBrandLogo
import com.mrx7014.aivo.ui.components.ModelDetailsBottomSheet
import com.mrx7014.aivo.ui.components.ModelDetailsData
import com.mrx7014.aivo.ui.components.ProviderEditorDialog
import com.mrx7014.aivo.ui.components.ProviderLogoBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopModelsScreen(
    onOpenConversation: (String) -> Unit,
    onOpenArena: (presetModelId: String?) -> Unit,
    onOpenSettings: () -> Unit,
    extraBottomPadding: Dp = 0.dp,
    viewModel: TopModelsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.top_models_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = stringResource(R.string.top_models_verified_date, state.verifiedDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TopModelsContent(
                onOpenConversation = onOpenConversation,
                onOpenArena = onOpenArena,
                extraBottomPadding = extraBottomPadding,
                viewModel = viewModel
            )
        }
    }
}

/**
 * Embeddable Top Models leaderboard + Arena hero card used inside the unified Models hub.
 */
@Composable
fun TopModelsContent(
    onOpenConversation: (String) -> Unit,
    onOpenArena: (presetModelId: String?) -> Unit,
    extraBottomPadding: Dp = 0.dp,
    onShowToast: ((String) -> Unit)? = null,
    onVisibleCountChanged: ((Int) -> Unit)? = null,
    viewModel: TopModelsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    var setupEntry by remember { mutableStateOf<RankedModelEntry?>(null) }
    var detailsEntry by remember { mutableStateOf<RankedModelEntry?>(null) }
    val copiedMsg = stringResource(R.string.models_copied_id)

    androidx.compose.runtime.LaunchedEffect(state.entries.size) {
        onVisibleCountChanged?.invoke(state.entries.size)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 24.dp + extraBottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Arena Compare Hero Card (neutral container so primary highlights the main CTA button)
        item(key = "arena_hero") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.arena_banner_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.arena_banner_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onOpenArena(null) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(stringResource(R.string.arena_launch_cta))
                        }
                    }
                }
            }
        }

        // Category Filter Chips
        item(key = "top_categories") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeaderboardCategory.entries.forEach { cat ->
                    val label = when (cat) {
                        LeaderboardCategory.ALL -> stringResource(R.string.top_models_cat_all)
                        LeaderboardCategory.CODING -> stringResource(R.string.top_models_cat_coding)
                        LeaderboardCategory.REASONING -> stringResource(R.string.top_models_cat_reasoning)
                        LeaderboardCategory.ARABIC -> stringResource(R.string.top_models_cat_arabic)
                        LeaderboardCategory.VISION -> stringResource(R.string.top_models_cat_vision)
                        LeaderboardCategory.FAST -> stringResource(R.string.top_models_cat_fast)
                    }
                    FilterChip(
                        selected = state.category == cat,
                        onClick = { viewModel.selectCategory(cat) },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Ranked Leaderboard Cards (simplified: logo, friendly name, max 3 chips, 1 primary button)
        items(state.entries, key = { "${it.model.providerPreset.name}_${it.model.id}" }) { entry ->
            LeaderboardModelCard(
                entry = entry,
                onTryInChat = {
                    viewModel.startChatWithModel(
                        entry = entry,
                        onConversationCreated = onOpenConversation,
                        onNeedsProvider = { missing -> setupEntry = missing }
                    )
                },
                onOpenDetails = { detailsEntry = entry }
            )
        }
    }

    // Expandable Model Details Sheet (model ID, verification note, Arena, Open page, Source)
    detailsEntry?.let { entry ->
        val model = entry.model
        val allChips = buildList {
            add(stringResource(R.string.models_badge_free))
            model.contextLength?.let { ctx ->
                add(if (ctx >= 1_000_000) "1M ctx" else "${ctx / 1024}K ctx")
            }
            if (model.supportsReasoning) add(stringResource(R.string.top_models_cat_reasoning))
            if (model.supportsVision) add(stringResource(R.string.top_models_cat_vision))
            if (model.supportsTools) add(stringResource(R.string.models_badge_tools))
            if (entry.isArabicStrong) add(stringResource(R.string.top_models_cat_arabic))
        }
        val primaryLabel = if (entry.hasConfiguredProvider) {
            stringResource(R.string.top_models_try_chat)
        } else {
            stringResource(R.string.top_models_setup_provider, model.providerPreset.displayName)
        }
        ModelDetailsBottomSheet(
            data = ModelDetailsData(
                id = model.id,
                displayName = model.displayName,
                providerPreset = model.providerPreset,
                capabilityChips = allChips,
                freeTierNote = model.freeTierNote,
                verifiedDate = model.verifiedDate,
                modelPageUrl = model.modelPageUrl,
                verificationSourceUrl = model.verificationSource,
                primaryActionLabel = primaryLabel
            ),
            onDismiss = { detailsEntry = null },
            onPrimaryAction = {
                viewModel.startChatWithModel(
                    entry = entry,
                    onConversationCreated = onOpenConversation,
                    onNeedsProvider = { missing -> setupEntry = missing }
                )
            },
            onCompareInArena = { onOpenArena(model.id) },
            onOpenPage = model.modelPageUrl.takeIf { it.isNotBlank() }?.let { url ->
                { runCatching { uriHandler.openUri(url) } }
            },
            onOpenSource = model.verificationSource.takeIf { it.isNotBlank() }?.let { url ->
                { runCatching { uriHandler.openUri(url) } }
            },
            onCopiedModelId = { onShowToast?.invoke(copiedMsg) }
        )
    }

    // 2.3 In-place Add Provider sheet for Top Models "Setup ..."
    setupEntry?.let { pending ->
        ProviderEditorDialog(
            initial = null,
            initialPreset = pending.model.providerPreset,
            defaultPriority = state.configuredProviderCount,
            quickSetupModelId = pending.model.id,
            quickSetupModelName = pending.model.displayName,
            onDismiss = { setupEntry = null },
            onTest = { preset, rawUrl, modelId, apiKeyInput, _, customName, cb ->
                viewModel.testProviderConnection(
                    preset = preset,
                    rawUrl = rawUrl,
                    modelId = modelId,
                    apiKeyInput = apiKeyInput,
                    customName = customName,
                    onResult = cb
                )
            },
            onSave = { name, preset, baseUrl, newKey, defaultModel, fallbackEnabled, priority ->
                val target = pending
                setupEntry = null
                viewModel.saveQuickProviderAndStartChat(
                    entry = target,
                    name = name,
                    preset = preset,
                    baseUrl = baseUrl,
                    newApiKey = newKey,
                    defaultModel = defaultModel,
                    fallbackEnabled = fallbackEnabled,
                    priority = priority,
                    onConversationCreated = onOpenConversation
                )
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeaderboardModelCard(
    entry: RankedModelEntry,
    onTryInChat: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val model = entry.model
    val medalBg = when (entry.rank) {
        1 -> Color(0xFFFFD54F)
        2 -> Color(0xFFCFD8DC)
        3 -> Color(0xFFFFAB91)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val medalFg = when (entry.rank) {
        1, 2, 3 -> Color(0xFF1A1C1E)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    // Strictly up to 3 chips: Provider + up to 2 highest-signal capabilities
    val secondaryChips = buildList {
        model.contextLength?.let { ctx ->
            add(if (ctx >= 1_000_000) "1M ctx" else "${ctx / 1024}K ctx")
        }
        if (model.supportsReasoning) add(stringResource(R.string.top_models_cat_reasoning))
        if (model.supportsVision) add(stringResource(R.string.top_models_cat_vision))
        if (entry.isArabicStrong) add(stringResource(R.string.top_models_cat_arabic))
    }.distinct().take(2)

    ElevatedCard(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = medalBg,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "#${entry.rank}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = medalFg
                        )
                    }
                }

                ModelBrandLogo(
                    modelId = model.id,
                    providerPreset = model.providerPreset,
                    size = 40.dp
                )

                Text(
                    text = model.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = entry.scoreLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Up to 3 chips: Provider + 2 capability pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        ProviderLogoBadge(preset = model.providerPreset, size = 14.dp)
                        Text(
                            text = model.providerPreset.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                secondaryChips.forEach { label ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // One primary button + subtle details trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onTryInChat,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (entry.hasConfiguredProvider) Icons.AutoMirrored.Rounded.Chat else Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (entry.hasConfiguredProvider) {
                            stringResource(R.string.top_models_try_chat)
                        } else {
                            stringResource(R.string.top_models_setup_provider, model.providerPreset.displayName)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TextButton(onClick = onOpenDetails) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.models_details_button))
                }
            }
        }
    }
}
