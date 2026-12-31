package com.mrx7014.aivo.ui.screens.models

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.data.repository.ModelMapper
import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ModelUseCase
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.VerifiedFreeModel
import com.mrx7014.aivo.ui.components.ModelBrandLogo
import com.mrx7014.aivo.ui.components.ModelDetailsBottomSheet
import com.mrx7014.aivo.ui.components.ModelDetailsData
import com.mrx7014.aivo.ui.components.ProviderEditorDialog
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import com.mrx7014.aivo.ui.screens.spaces.SpaceOpenTarget
import com.mrx7014.aivo.ui.screens.spaces.SpacesSection
import com.mrx7014.aivo.ui.screens.topmodels.TopModelsContent
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen(
    activeConversationId: String?,
    onOpenSettings: () -> Unit,
    onOpenConversation: (String) -> Unit = {},
    onOpenArena: (presetModelId: String?) -> Unit = {},
    onOpenSpaceTarget: (SpaceOpenTarget) -> Unit = {},
    extraBottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    viewModel: ModelsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isUncensored = LocalUncensoredMode.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedVerifiedDetails by remember { mutableStateOf<VerifiedFreeModel?>(null) }
    var selectedFavoriteDetails by remember { mutableStateOf<AiModel?>(null) }

    val selectedToastTemplate = stringResource(R.string.models_selected_toast)
    val copiedIdMsg = stringResource(R.string.models_copied_id)
    LaunchedEffect(state.lastSelectedModelToast) {
        val modelId = state.lastSelectedModelToast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(String.format(selectedToastTemplate, modelId))
        viewModel.consumeToast()
    }

    val segments = listOf(
        ModelsTab.VERIFIED_FREE to R.string.models_segment_explore,
        ModelsTab.TOP_MODELS to R.string.models_segment_top,
        ModelsTab.FAVORITES to R.string.models_segment_favorites,
        ModelsTab.SPACES to R.string.models_segment_spaces
    )

    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = if (isUncensored) {
                    TopAppBarDefaults.topAppBarColors(containerColor = DarkwebSurface.copy(alpha = 0.88f))
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                title = {
                    Text(
                        text = if (isUncensored) stringResource(R.string.aivo_dark_title) else stringResource(R.string.models_title),
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Unified segmented switch: Explore / Top / Saved / Spaces
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                segments.forEachIndexed { index, (tab, labelRes) ->
                    SegmentedButton(
                        selected = state.activeTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = segments.size)
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (state.activeTab != ModelsTab.TOP_MODELS) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = {
                        Text(
                            stringResource(
                                if (state.activeTab == ModelsTab.SPACES) R.string.spaces_filter_hint
                                else R.string.models_search_hint
                            )
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (state.searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            when (state.activeTab) {
                ModelsTab.VERIFIED_FREE -> VerifiedFreeTab(
                    state = state,
                    extraBottomPadding = extraBottomPadding,
                    onSelectUseCase = viewModel::selectUseCase,
                    onVerifyOpenRouterLive = viewModel::verifyOpenRouterLive,
                    onToggleFavorite = viewModel::toggleFavoriteVerified,
                    onOpenDetails = { selectedVerifiedDetails = it },
                    onUseModel = { model ->
                        viewModel.useModel(
                            preset = model.providerPreset,
                            modelId = model.id,
                            modelDisplayName = model.displayName,
                            activeConversationId = activeConversationId,
                            onReadyForChat = onOpenConversation
                        )
                    }
                )
                ModelsTab.TOP_MODELS -> TopModelsContent(
                    onOpenConversation = onOpenConversation,
                    onOpenArena = onOpenArena,
                    extraBottomPadding = extraBottomPadding,
                    onShowToast = { msg ->
                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
                ModelsTab.FAVORITES -> FavoritesTab(
                    favorites = state.favorites,
                    extraBottomPadding = extraBottomPadding,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onOpenDetails = { selectedFavoriteDetails = it },
                    onUseModel = { model ->
                        viewModel.useModel(
                            preset = model.providerPreset,
                            modelId = model.id,
                            modelDisplayName = model.displayName,
                            explicitProviderId = model.providerId,
                            activeConversationId = activeConversationId,
                            onReadyForChat = onOpenConversation
                        )
                    }
                )
                ModelsTab.SPACES -> SpacesSection(
                    filterQuery = state.searchQuery,
                    extraBottomPadding = extraBottomPadding,
                    onOpenSpaceTarget = onOpenSpaceTarget,
                    onShowToast = { msg ->
                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }
        }
    }

    // 3.2 Expandable Details Sheet for Verified Free models
    selectedVerifiedDetails?.let { model ->
        val liveStatus = if (model.providerPreset == ProviderPreset.OPENROUTER && state.openRouterLiveCheck != null) {
            state.openRouterLiveCheck?.confirmedFreeIds?.contains(model.id)
        } else {
            null
        }
        val chips = buildList {
            add(stringResource(R.string.models_badge_free))
            val useCases = model.useCases.filterNot { uc ->
                (uc == ModelUseCase.VISION && model.supportsVision) ||
                    (uc == ModelUseCase.REASONING && model.supportsReasoning)
            }.distinct()
            useCases.forEach { add(stringResource(useCaseLabelRes(it))) }
            if (model.supportsVision) add(stringResource(R.string.models_badge_vision))
            if (model.supportsTools) add(stringResource(R.string.models_badge_tools))
            if (model.supportsReasoning) add(stringResource(R.string.models_badge_reasoning))
            model.contextLength?.takeIf { it >= 1024 }?.let { ctx ->
                add(stringResource(R.string.models_context_tokens, ctx / 1024))
            }
        }
        ModelDetailsBottomSheet(
            data = ModelDetailsData(
                id = model.id,
                displayName = model.displayName,
                providerPreset = model.providerPreset,
                capabilityChips = chips,
                freeTierNote = model.freeTierNote,
                verifiedDate = model.verifiedDate,
                liveOpenRouterFree = liveStatus,
                modelPageUrl = model.modelPageUrl,
                verificationSourceUrl = model.verificationSource,
                primaryActionLabel = stringResource(R.string.action_use_model)
            ),
            onDismiss = { selectedVerifiedDetails = null },
            onPrimaryAction = {
                viewModel.useModel(
                    preset = model.providerPreset,
                    modelId = model.id,
                    modelDisplayName = model.displayName,
                    activeConversationId = activeConversationId,
                    onReadyForChat = onOpenConversation
                )
            },
            onCompareInArena = { onOpenArena(model.id) },
            onOpenPage = model.modelPageUrl.takeIf { it.isNotBlank() }?.let { url ->
                { openExternalUrl(context, url) }
            },
            onOpenSource = model.verificationSource.takeIf { it.isNotBlank() }?.let { url ->
                { openExternalUrl(context, url) }
            },
            onCopiedModelId = {
                coroutineScope.launch { snackbarHostState.showSnackbar(copiedIdMsg) }
            }
        )
    }

    // 3.2 Expandable Details Sheet for Favorite models
    selectedFavoriteDetails?.let { model ->
        val chips = buildList {
            if (model.isFreeConfirmed) add(stringResource(R.string.models_badge_free))
            if (model.supportsVision) add(stringResource(R.string.models_badge_vision))
            if (model.supportsTools) add(stringResource(R.string.models_badge_tools))
            if (model.supportsReasoning) add(stringResource(R.string.models_badge_reasoning))
            model.contextLength?.takeIf { it >= 1024 }?.let { ctx ->
                add(stringResource(R.string.models_context_tokens, ctx / 1024))
            }
        }
        ModelDetailsBottomSheet(
            data = ModelDetailsData(
                id = model.id,
                displayName = model.displayName,
                providerPreset = model.providerPreset,
                capabilityChips = chips,
                freeTierNote = model.freeTierNote,
                verifiedDate = model.verifiedDate,
                modelPageUrl = model.modelPageUrl,
                primaryActionLabel = stringResource(R.string.action_use_model)
            ),
            onDismiss = { selectedFavoriteDetails = null },
            onPrimaryAction = {
                viewModel.useModel(
                    preset = model.providerPreset,
                    modelId = model.id,
                    modelDisplayName = model.displayName,
                    explicitProviderId = model.providerId,
                    activeConversationId = activeConversationId,
                    onReadyForChat = onOpenConversation
                )
            },
            onCompareInArena = { onOpenArena(model.id) },
            onOpenPage = model.modelPageUrl.takeIf { it.isNotBlank() }?.let { url ->
                { openExternalUrl(context, url) }
            },
            onCopiedModelId = {
                coroutineScope.launch { snackbarHostState.showSnackbar(copiedIdMsg) }
            }
        )
    }

    // 2.3 In-place Add Provider sheet prefilled with preset, base URL and model ID
    state.missingProviderPrompt?.let { prompt ->
        ProviderEditorDialog(
            initial = null,
            initialPreset = prompt.preset,
            defaultPriority = state.providers.size,
            quickSetupModelId = prompt.modelId,
            quickSetupModelName = prompt.modelDisplayName,
            onDismiss = viewModel::dismissMissingProviderPrompt,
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
                viewModel.saveQuickProviderAndUseModel(
                    name = name,
                    preset = preset,
                    baseUrl = baseUrl,
                    newApiKey = newKey,
                    defaultModel = defaultModel,
                    fallbackEnabled = fallbackEnabled,
                    priority = priority,
                    activeConversationId = activeConversationId,
                    onReadyForChat = onOpenConversation
                )
            }
        )
    }
}

@Composable
private fun VerifiedFreeTab(
    state: ModelsUiState,
    extraBottomPadding: androidx.compose.ui.unit.Dp,
    onSelectUseCase: (ModelUseCase?) -> Unit,
    onVerifyOpenRouterLive: () -> Unit,
    onToggleFavorite: (VerifiedFreeModel) -> Unit,
    onOpenDetails: (VerifiedFreeModel) -> Unit,
    onUseModel: (VerifiedFreeModel) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.selectedUseCase == null,
                onClick = { onSelectUseCase(null) },
                label = { Text(stringResource(R.string.models_category_all)) }
            )
            ModelUseCase.entries.forEach { useCase ->
                FilterChip(
                    selected = state.selectedUseCase == useCase,
                    onClick = {
                        onSelectUseCase(if (state.selectedUseCase == useCase) null else useCase)
                    },
                    label = { Text(stringResource(useCaseLabelRes(useCase))) }
                )
            }
        }

        if (state.isVerifyingOpenRouter) {
            LinearWavyProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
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
            item(key = "verified_header") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = stringResource(R.string.models_checked_date, VerifiedFreeModels.VERIFIED_DATE),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = stringResource(R.string.models_free_policy_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onVerifyOpenRouterLive,
                                enabled = !state.isVerifyingOpenRouter
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.models_live_verify_openrouter))
                            }
                            state.openRouterLiveCheck?.let { check ->
                                Text(
                                    text = "${check.totalLiveFreeCount} live · ${check.latencyMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        state.openRouterVerifyError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            items(state.verifiedFreeModels, key = { "${it.providerPreset.name}_${it.id}" }) { model ->
                val isFav = state.favoriteKeys.contains(ModelMapper.favoriteKey(model.providerPreset, model.id))
                VerifiedModelCard(
                    model = model,
                    isFavorite = isFav,
                    onToggleFavorite = { onToggleFavorite(model) },
                    onOpenDetails = { onOpenDetails(model) },
                    onUseModel = { onUseModel(model) }
                )
            }
        }
    }
}

@Composable
private fun FavoritesTab(
    favorites: List<AiModel>,
    extraBottomPadding: androidx.compose.ui.unit.Dp,
    onToggleFavorite: (AiModel) -> Unit,
    onOpenDetails: (AiModel) -> Unit,
    onUseModel: (AiModel) -> Unit
) {
    if (favorites.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 32.dp, end = 32.dp, top = 32.dp, bottom = 32.dp + extraBottomPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.StarBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = stringResource(R.string.models_empty_favorites),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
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
            items(favorites, key = { "fav_${it.providerPreset.name}_${it.id}" }) { model ->
                FavoriteModelCard(
                    model = model,
                    onToggleFavorite = { onToggleFavorite(model) },
                    onOpenDetails = { onOpenDetails(model) },
                    onUseModel = { onUseModel(model) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerifiedModelCard(
    model: VerifiedFreeModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit,
    onUseModel: () -> Unit
) {
    // Strictly up to 3 chips: Provider + 2 highest-signal chips (deduplicated)
    val extraChips = buildList {
        add(stringResource(R.string.models_badge_free))
        if (model.supportsReasoning) add(stringResource(R.string.models_badge_reasoning))
        if (model.supportsVision) add(stringResource(R.string.models_badge_vision))
        model.contextLength?.takeIf { it >= 1024 }?.let { ctx ->
            add(stringResource(R.string.models_context_tokens, ctx / 1024))
        }
        if (model.supportsTools) add(stringResource(R.string.models_badge_tools))
    }.distinct().take(2)

    Card(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModelBrandLogo(
                    modelId = model.id,
                    providerPreset = model.providerPreset,
                    size = 42.dp
                )
                Text(
                    text = model.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = stringResource(
                            if (isFavorite) R.string.models_favorite_remove else R.string.models_favorite_add
                        ),
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProviderBadgeChip(
                    preset = model.providerPreset,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                extraChips.forEachIndexed { idx, chipText ->
                    BadgeChip(
                        text = chipText,
                        containerColor = if (idx == 0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (idx == 0) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onUseModel,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.action_use_model))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FavoriteModelCard(
    model: AiModel,
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit,
    onUseModel: () -> Unit
) {
    val extraChips = buildList {
        if (model.isFreeConfirmed) add(stringResource(R.string.models_badge_free))
        if (model.supportsReasoning) add(stringResource(R.string.models_badge_reasoning))
        if (model.supportsVision) add(stringResource(R.string.models_badge_vision))
        model.contextLength?.takeIf { it >= 1024 }?.let { ctx ->
            add(stringResource(R.string.models_context_tokens, ctx / 1024))
        }
        if (model.supportsTools) add(stringResource(R.string.models_badge_tools))
    }.distinct().take(2)

    Card(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (model.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = stringResource(
                            if (model.isFavorite) R.string.models_favorite_remove else R.string.models_favorite_add
                        ),
                        tint = if (model.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProviderBadgeChip(
                    preset = model.providerPreset,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                extraChips.forEach { chipText ->
                    BadgeChip(
                        text = chipText,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onUseModel,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.action_use_model))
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

@Composable
private fun ProviderBadgeChip(
    preset: ProviderPreset,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            ProviderLogoBadge(preset = preset, size = 14.dp)
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor
            )
        }
    }
}

@Composable
private fun BadgeChip(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun useCaseLabelRes(useCase: ModelUseCase): Int = when (useCase) {
    ModelUseCase.GENERAL -> R.string.models_category_general
    ModelUseCase.CODING -> R.string.models_category_coding
    ModelUseCase.REASONING -> R.string.models_category_reasoning
    ModelUseCase.VISION -> R.string.models_category_vision
    ModelUseCase.FAST -> R.string.models_category_fast
}

private fun openExternalUrl(context: Context, url: String) {
    val clean = url.trim()
    if (!clean.startsWith("https://", ignoreCase = true) && !clean.startsWith("http://", ignoreCase = true)) {
        return
    }
    val uri = Uri.parse(clean)
    val launched = runCatching {
        CustomTabsIntent.Builder().build().launchUrl(context, uri)
    }.isSuccess
    if (!launched) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }
}
