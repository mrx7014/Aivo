package com.mrx7014.aivo.ui.screens.models

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ModelPricingTier
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.ui.components.LocalReduceMotion
import com.mrx7014.aivo.ui.components.ModelBrandLogo
import com.mrx7014.aivo.ui.components.ModelCardSkeleton
import com.mrx7014.aivo.ui.components.ModelDetailsBottomSheet
import com.mrx7014.aivo.ui.components.ModelDetailsData
import com.mrx7014.aivo.ui.components.ProviderEditorDialog
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import com.mrx7014.aivo.ui.components.rememberCollapsibleControlsVisible
import com.mrx7014.aivo.ui.screens.spaces.SpaceOpenTarget
import com.mrx7014.aivo.ui.screens.spaces.SpacesSection
import com.mrx7014.aivo.ui.screens.topmodels.TopModelsContent
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import kotlinx.coroutines.launch

private val HEADER_SUPPORTED_PROVIDERS = listOf(
    ProviderPreset.NVIDIA,
    ProviderPreset.OPENROUTER,
    ProviderPreset.GROQ,
    ProviderPreset.GOOGLE,
    ProviderPreset.HUGGINGFACE
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen(
    activeConversationId: String?,
    onOpenSettings: () -> Unit,
    onOpenConversation: (String) -> Unit = {},
    onOpenArena: (presetModelId: String?) -> Unit = {},
    onOpenSpaceTarget: (SpaceOpenTarget) -> Unit = {},
    isSimpleMode: Boolean = false,
    showOneTimeHint: Boolean = false,
    onDismissOneTimeHint: () -> Unit = {},
    extraBottomPadding: Dp = 0.dp,
    viewModel: ModelsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isUncensored = LocalUncensoredMode.current
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val exploreListState = rememberLazyListState()
    val favoritesListState = rememberLazyListState()

    var selectedModelDetails by remember { mutableStateOf<AiModel?>(null) }
    var topModelsVisibleCount by remember { mutableIntStateOf(VerifiedFreeModels.ALL.size) }
    var spacesVisibleCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(isSimpleMode, state.activeTab) {
        if (isSimpleMode && (state.activeTab == ModelsTab.TOP_MODELS || state.activeTab == ModelsTab.SPACES)) {
            viewModel.selectTab(ModelsTab.VERIFIED_FREE)
        }
    }

    val imeOpen = WindowInsets.ime.getBottom(density) > 0
    val activeListState = when (state.activeTab) {
        ModelsTab.FAVORITES -> favoritesListState
        else -> exploreListState
    }
    val filtersVisible = rememberCollapsibleControlsVisible(
        listState = activeListState,
        forceVisible = state.activeTab == ModelsTab.TOP_MODELS || state.activeTab == ModelsTab.SPACES || state.searchQuery.isNotBlank()
    )

    val selectedToastTemplate = stringResource(R.string.models_selected_toast)
    val copiedIdMsg = stringResource(R.string.models_copied_id)
    LaunchedEffect(state.lastSelectedModelToast) {
        val modelId = state.lastSelectedModelToast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(String.format(selectedToastTemplate, modelId))
        viewModel.consumeToast()
    }

    // Tab order: Explore, Top, Spaces, Saved (Simple mode shows Explore and Saved only)
    val segments = if (isSimpleMode) {
        listOf(
            ModelsTab.VERIFIED_FREE to R.string.models_segment_explore,
            ModelsTab.FAVORITES to R.string.models_segment_favorites
        )
    } else {
        listOf(
            ModelsTab.VERIFIED_FREE to R.string.models_segment_explore,
            ModelsTab.TOP_MODELS to R.string.models_segment_top,
            ModelsTab.SPACES to R.string.models_segment_spaces,
            ModelsTab.FAVORITES to R.string.models_segment_favorites
        )
    }

    val visibleItemCount = when (state.activeTab) {
        ModelsTab.VERIFIED_FREE -> state.exploreModels.size
        ModelsTab.TOP_MODELS -> topModelsVisibleCount
        ModelsTab.SPACES -> spacesVisibleCount
        ModelsTab.FAVORITES -> state.favorites.size
    }

    val showBottomSearchDock = state.activeTab != ModelsTab.TOP_MODELS

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ModelsHeaderTopBar(
                isUncensored = isUncensored,
                visibleCount = visibleItemCount,
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = {
            if (showBottomSearchDock) {
                // One-hand thumb-reachable bottom search dock adapting cleanly to floating nav & keyboard
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .padding(bottom = if (imeOpen) 0.dp else extraBottomPadding)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = {
                                Text(
                                    text = stringResource(
                                        if (state.activeTab == ModelsTab.SPACES) R.string.spaces_filter_hint
                                        else R.string.models_search_hint
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            com.mrx7014.aivo.ui.components.OneTimeScreenHintCard(
                visible = showOneTimeHint,
                title = stringResource(R.string.hint_models_title),
                body = stringResource(R.string.hint_models_body),
                onDismiss = onDismissOneTimeHint
            )

            // Segmented tab switch collapses on scroll down and returns immediately on scroll up
            AnimatedVisibility(
                visible = filtersVisible,
                enter = com.mrx7014.aivo.ui.components.AivoMotion.expandEnter(reduceMotion),
                exit = com.mrx7014.aivo.ui.components.AivoMotion.collapseExit(reduceMotion)
            ) {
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
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            val listExtraBottom = if (showBottomSearchDock) 0.dp else extraBottomPadding

            androidx.compose.animation.AnimatedContent(
                targetState = state.activeTab,
                transitionSpec = { com.mrx7014.aivo.ui.components.AivoMotion.tabTransition(reduceMotion) },
                label = "models_tab_transition",
                modifier = Modifier.weight(1f)
            ) { activeTab ->
                when (activeTab) {
                    ModelsTab.VERIFIED_FREE -> ExploreModelsTab(
                        state = state,
                        listState = exploreListState,
                        filtersVisible = filtersVisible,
                        reduceMotion = reduceMotion,
                        extraBottomPadding = listExtraBottom,
                        onSelectPriceFilter = viewModel::selectPriceFilter,
                        onSyncConfiguredProviders = viewModel::refreshConfiguredProviderCatalogs,
                        onVerifyOpenRouterLive = viewModel::verifyOpenRouterLive,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onOpenDetails = { selectedModelDetails = it },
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
                    ModelsTab.TOP_MODELS -> TopModelsContent(
                        onOpenConversation = onOpenConversation,
                        onOpenArena = onOpenArena,
                        extraBottomPadding = listExtraBottom,
                        onShowToast = { msg ->
                            coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onVisibleCountChanged = { topModelsVisibleCount = it }
                    )
                    ModelsTab.SPACES -> SpacesSection(
                        filterQuery = state.searchQuery,
                        extraBottomPadding = listExtraBottom,
                        onOpenSpaceTarget = onOpenSpaceTarget,
                        onShowToast = { msg ->
                            coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onVisibleCountChanged = { spacesVisibleCount = it }
                    )
                    ModelsTab.FAVORITES -> FavoritesTab(
                        favorites = state.favorites,
                        listState = favoritesListState,
                        extraBottomPadding = listExtraBottom,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onOpenDetails = { selectedModelDetails = it },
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
                }
            }
        }
    }

    // Expandable Details Sheet for Explore & Saved models
    selectedModelDetails?.let { model ->
        val verifiedMatch = VerifiedFreeModels.find(model.providerPreset, model.id)
        val liveStatus = if (model.providerPreset == ProviderPreset.OPENROUTER && state.openRouterLiveCheck != null) {
            state.openRouterLiveCheck?.confirmedFreeIds?.contains(model.id)
        } else {
            null
        }
        val chips = buildList {
            when (model.pricingTier) {
                ModelPricingTier.FREE -> add(stringResource(R.string.models_badge_free))
                ModelPricingTier.PAID -> add(model.pricingSummary ?: stringResource(R.string.models_badge_paid))
                ModelPricingTier.UNKNOWN -> Unit
            }
            if (model.supportsVision) add(stringResource(R.string.models_badge_vision))
            if (model.supportsTools) add(stringResource(R.string.models_badge_tools))
            if (model.supportsReasoning) add(stringResource(R.string.models_badge_reasoning))
            model.contextLength?.takeIf { it >= 1024 }?.let { ctx ->
                add(stringResource(R.string.models_context_tokens, ctx / 1024))
            }
        }.distinct()
        ModelDetailsBottomSheet(
            data = ModelDetailsData(
                id = model.id,
                displayName = model.displayName,
                providerPreset = model.providerPreset,
                capabilityChips = chips,
                freeTierNote = model.freeTierNote ?: model.pricingSummary,
                verifiedDate = model.verifiedDate,
                liveOpenRouterFree = liveStatus,
                modelPageUrl = model.modelPageUrl,
                verificationSourceUrl = verifiedMatch?.verificationSource.orEmpty(),
                primaryActionLabel = stringResource(R.string.action_use_model)
            ),
            onDismiss = { selectedModelDetails = null },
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
            onOpenSource = verifiedMatch?.verificationSource?.takeIf { it.isNotBlank() }?.let { url ->
                { openExternalUrl(context, url) }
            },
            onCopiedModelId = {
                coroutineScope.launch { snackbarHostState.showSnackbar(copiedIdMsg) }
            }
        )
    }

    // In-place Add Provider sheet prefilled with preset, base URL and model ID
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModelsHeaderTopBar(
    isUncensored: Boolean,
    visibleCount: Int,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    val countPillDesc = stringResource(R.string.models_count_pill_desc, visibleCount)
    val stackDesc = stringResource(R.string.models_providers_stack_desc)
    val ringColor = if (isUncensored) DarkwebSurface else MaterialTheme.colorScheme.background

    TopAppBar(
        scrollBehavior = scrollBehavior,
        colors = if (isUncensored) {
            TopAppBarDefaults.topAppBarColors(containerColor = DarkwebSurface.copy(alpha = 0.88f))
        } else {
            TopAppBarDefaults.topAppBarColors()
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isUncensored) stringResource(R.string.aivo_dark_title) else stringResource(R.string.models_title),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!isUncensored) {
                    OverlappedProviderLogosStack(
                        presets = HEADER_SUPPORTED_PROVIDERS,
                        ringColor = ringColor,
                        modifier = Modifier.semantics { contentDescription = stackDesc }
                    )
                }
            }
        },
        actions = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier
                    .padding(end = 12.dp)
                    .heightIn(min = 28.dp)
                    .semantics { contentDescription = countPillDesc }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = visibleCount.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    )
}

/**
 * RTL-safe overlapped stack of supported provider logos laid out via Compose [Layout]
 * (no fixed screen offsets).
 */
@Composable
internal fun OverlappedProviderLogosStack(
    presets: List<ProviderPreset>,
    ringColor: Color,
    badgeSize: Dp = 24.dp,
    overlap: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier,
        content = {
            presets.forEach { preset ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(width = 1.5.dp, color = ringColor, shape = CircleShape)
                        .padding(3.dp)
                ) {
                    ProviderLogoBadge(preset = preset, size = badgeSize - 8.dp)
                }
            }
        }
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        if (placeables.isEmpty()) {
            return@Layout layout(0, 0) {}
        }
        val overlapPx = overlap.roundToPx()
        val itemWidth = placeables.first().width
        val step = (itemWidth - overlapPx).coerceAtLeast(1)
        val totalWidth = itemWidth + step * (placeables.size - 1)
        val totalHeight = placeables.maxOf { it.height }
        layout(totalWidth, totalHeight) {
            placeables.forEachIndexed { index, placeable ->
                val y = (totalHeight - placeable.height) / 2
                placeable.placeRelative(
                    x = index * step,
                    y = y,
                    zIndex = index.toFloat()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExploreModelsTab(
    state: ModelsUiState,
    listState: LazyListState,
    filtersVisible: Boolean,
    reduceMotion: Boolean,
    extraBottomPadding: Dp,
    onSelectPriceFilter: (ModelsPriceFilter) -> Unit,
    onSyncConfiguredProviders: () -> Unit,
    onVerifyOpenRouterLive: () -> Unit,
    onToggleFavorite: (AiModel) -> Unit,
    onOpenDetails: (AiModel) -> Unit,
    onUseModel: (AiModel) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = filtersVisible,
            enter = if (reduceMotion) fadeIn(tween(0)) else fadeIn(tween(150)) + expandVertically(tween(180)),
            exit = if (reduceMotion) fadeOut(tween(0)) else fadeOut(tween(120)) + shrinkVertically(tween(160))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.priceFilter == ModelsPriceFilter.ALL,
                        onClick = { onSelectPriceFilter(ModelsPriceFilter.ALL) },
                        label = { Text(stringResource(R.string.models_filter_all)) }
                    )
                    FilterChip(
                        selected = state.priceFilter == ModelsPriceFilter.FREE,
                        onClick = { onSelectPriceFilter(ModelsPriceFilter.FREE) },
                        label = { Text(stringResource(R.string.models_filter_free)) }
                    )
                    FilterChip(
                        selected = state.priceFilter == ModelsPriceFilter.PAID,
                        onClick = { onSelectPriceFilter(ModelsPriceFilter.PAID) },
                        label = { Text(stringResource(R.string.models_filter_paid)) }
                    )
                }
                if (state.providers.isNotEmpty()) {
                    IconButton(
                        onClick = onSyncConfiguredProviders,
                        enabled = !state.isLoadingCatalogs
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.models_provider_catalog_sync)
                        )
                    }
                }
            }
        }

        if ((state.isVerifyingOpenRouter || state.isLoadingCatalogs) && state.exploreModels.isNotEmpty()) {
            LinearWavyProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        LazyColumn(
            state = listState,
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
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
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
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.models_checked_date, VerifiedFreeModels.VERIFIED_DATE),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = stringResource(R.string.models_free_policy_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

            // Item 25: Skeleton cards while loading provider catalogs into an empty list
            if ((state.isLoadingCatalogs || state.isVerifyingOpenRouter) && state.exploreModels.isEmpty()) {
                items(5) {
                    ModelCardSkeleton()
                }
            } else if (state.exploreModels.isEmpty()) {
                item(key = "explore_empty") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(
                                if (state.priceFilter == ModelsPriceFilter.PAID) {
                                    R.string.models_empty_filter_paid
                                } else {
                                    R.string.models_empty_filter_generic
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(
                    items = state.exploreModels,
                    key = { "${it.providerPreset.name}_${it.id}" }
                ) { model ->
                    ExploreModelCard(
                        model = model,
                        onToggleFavorite = { onToggleFavorite(model) },
                        onOpenDetails = { onOpenDetails(model) },
                        onUseModel = { onUseModel(model) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritesTab(
    favorites: List<AiModel>,
    listState: LazyListState,
    extraBottomPadding: Dp,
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
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
            state = listState,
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
                ExploreModelCard(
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
private fun ExploreModelCard(
    model: AiModel,
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit,
    onUseModel: () -> Unit
) {
    // Strictly up to 3 chips: Provider + up to 2 highest-signal chips (pricing + capability)
    val pricingChip: Pair<String, Boolean>? = when (model.pricingTier) {
        ModelPricingTier.FREE -> stringResource(R.string.models_badge_free) to true
        ModelPricingTier.PAID -> (model.pricingSummary ?: stringResource(R.string.models_badge_paid)) to false
        ModelPricingTier.UNKNOWN -> null
    }
    val extraCapabilities = buildList {
        if (model.supportsReasoning) add(stringResource(R.string.models_badge_reasoning))
        if (model.supportsVision) add(stringResource(R.string.models_badge_vision))
        model.contextLength?.takeIf { it >= 1024 }?.let { ctx ->
            add(stringResource(R.string.models_context_tokens, ctx / 1024))
        }
        if (model.supportsTools) add(stringResource(R.string.models_badge_tools))
    }.distinct().take(if (pricingChip != null) 1 else 2)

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
                        imageVector = if (model.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = stringResource(
                            if (model.isFavorite) R.string.models_favorite_remove else R.string.models_favorite_add
                        ),
                        tint = if (model.isFavorite) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Item 31: Neutral metadata chips so theme primary stays focused on the "Use model" CTA
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProviderBadgeChip(
                    preset = model.providerPreset,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                pricingChip?.let { (label, _) ->
                    BadgeChip(
                        text = label,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
                extraCapabilities.forEach { chipText ->
                    BadgeChip(
                        text = chipText,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onUseModel,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.action_use_model))
                }
                TextButton(onClick = onOpenDetails) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.models_details_button),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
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
