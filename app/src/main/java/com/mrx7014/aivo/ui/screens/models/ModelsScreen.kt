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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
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
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode

@Composable
fun ModelsScreen(
    activeConversationId: String?,
    onOpenSettings: () -> Unit,
    viewModel: ModelsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isUncensored = LocalUncensoredMode.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedToastTemplate = stringResource(R.string.models_selected_toast)
    LaunchedEffect(state.lastSelectedModelToast) {
        val modelId = state.lastSelectedModelToast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(String.format(selectedToastTemplate, modelId))
        viewModel.consumeToast()
    }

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
                    Text(if (isUncensored) "AIVO://MODELS" else stringResource(R.string.models_title))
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
            PrimaryTabRow(selectedTabIndex = state.activeTab.ordinal) {
                Tab(
                    selected = state.activeTab == ModelsTab.VERIFIED_FREE,
                    onClick = { viewModel.selectTab(ModelsTab.VERIFIED_FREE) },
                    text = {
                        Text(
                            stringResource(R.string.models_tab_free),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                Tab(
                    selected = state.activeTab == ModelsTab.LIVE_BROWSER,
                    onClick = { viewModel.selectTab(ModelsTab.LIVE_BROWSER) },
                    text = {
                        Text(
                            stringResource(R.string.models_tab_browse),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                Tab(
                    selected = state.activeTab == ModelsTab.FAVORITES,
                    onClick = { viewModel.selectTab(ModelsTab.FAVORITES) },
                    text = {
                        Text(
                            stringResource(R.string.models_tab_favorites),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                placeholder = { Text(stringResource(R.string.models_search_hint)) },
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
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            when (state.activeTab) {
                ModelsTab.VERIFIED_FREE -> VerifiedFreeTab(
                    state = state,
                    onSelectUseCase = viewModel::selectUseCase,
                    onVerifyOpenRouterLive = viewModel::verifyOpenRouterLive,
                    onToggleFavorite = viewModel::toggleFavoriteVerified,
                    onOpenLink = { url -> openExternalUrl(context, url) },
                    onUseModel = { model ->
                        viewModel.useModel(
                            preset = model.providerPreset,
                            modelId = model.id,
                            activeConversationId = activeConversationId
                        )
                    }
                )
                ModelsTab.LIVE_BROWSER -> LiveBrowserTab(
                    state = state,
                    onSelectProvider = viewModel::selectProvider,
                    onFetch = viewModel::fetchLiveModels,
                    onToggleFree = viewModel::toggleFreeFilter,
                    onToggleVision = viewModel::toggleVisionFilter,
                    onToggleTools = viewModel::toggleToolsFilter,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onOpenLink = { url -> openExternalUrl(context, url) },
                    onUseModel = { model ->
                        viewModel.useModel(
                            preset = model.providerPreset,
                            modelId = model.id,
                            explicitProviderId = model.providerId ?: state.selectedProviderId,
                            activeConversationId = activeConversationId
                        )
                    },
                    onOpenSettings = onOpenSettings
                )
                ModelsTab.FAVORITES -> FavoritesTab(
                    favorites = state.favorites,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onOpenLink = { url -> openExternalUrl(context, url) },
                    onUseModel = { model ->
                        viewModel.useModel(
                            preset = model.providerPreset,
                            modelId = model.id,
                            explicitProviderId = model.providerId,
                            activeConversationId = activeConversationId
                        )
                    }
                )
            }
        }
    }

    state.missingProviderPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = viewModel::dismissMissingProviderPrompt,
            title = {
                Text(stringResource(R.string.models_provider_missing_title, prompt.preset.displayName))
            },
            text = {
                Text(
                    stringResource(
                        R.string.models_provider_missing_body,
                        prompt.preset.displayName,
                        prompt.modelId
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissMissingProviderPrompt()
                        onOpenSettings()
                    }
                ) {
                    Text(stringResource(R.string.chat_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissMissingProviderPrompt) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun VerifiedFreeTab(
    state: ModelsUiState,
    onSelectUseCase: (ModelUseCase?) -> Unit,
    onVerifyOpenRouterLive: () -> Unit,
    onToggleFavorite: (VerifiedFreeModel) -> Unit,
    onOpenLink: (String) -> Unit,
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "verified_header") {
                Card(
                    shape = RoundedCornerShape(24.dp),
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
                val liveStatus = if (model.providerPreset == ProviderPreset.OPENROUTER && state.openRouterLiveCheck != null) {
                    state.openRouterLiveCheck.confirmedFreeIds.contains(model.id)
                } else {
                    null
                }
                VerifiedModelCard(
                    model = model,
                    isFavorite = isFav,
                    liveOpenRouterFree = liveStatus,
                    onToggleFavorite = { onToggleFavorite(model) },
                    onOpenPage = { onOpenLink(model.modelPageUrl) },
                    onOpenSource = { onOpenLink(model.verificationSource) },
                    onUseModel = { onUseModel(model) }
                )
            }
        }
    }
}

@Composable
private fun LiveBrowserTab(
    state: ModelsUiState,
    onSelectProvider: (String) -> Unit,
    onFetch: () -> Unit,
    onToggleFree: () -> Unit,
    onToggleVision: () -> Unit,
    onToggleTools: () -> Unit,
    onToggleFavorite: (AiModel) -> Unit,
    onOpenLink: (String) -> Unit,
    onUseModel: (AiModel) -> Unit,
    onOpenSettings: () -> Unit
) {
    if (state.providers.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(stringResource(R.string.chat_no_provider_title), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.models_empty_live),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.chat_open_settings))
                    }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            state.providers.forEach { provider ->
                FilterChip(
                    selected = provider.id == state.selectedProviderId,
                    onClick = { onSelectProvider(provider.id) },
                    label = { Text(provider.name) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onFetch,
                enabled = !state.isLoadingLive && state.selectedProviderId != null
            ) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.models_fetch_live))
            }
            if (state.liveModels.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.models_count_loaded, state.liveModels.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.filterFreeOnly,
                onClick = onToggleFree,
                label = { Text(stringResource(R.string.models_filter_free_only)) }
            )
            FilterChip(
                selected = state.filterVisionOnly,
                onClick = onToggleVision,
                label = { Text(stringResource(R.string.models_filter_vision_only)) }
            )
            FilterChip(
                selected = state.filterToolsOnly,
                onClick = onToggleTools,
                label = { Text(stringResource(R.string.models_filter_tools_only)) }
            )
        }

        if (state.isLoadingLive) {
            LinearWavyProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        state.liveError?.let { err ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (state.liveModels.isEmpty() && !state.isLoadingLive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.models_empty_live),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.liveModels, key = { "${it.providerPreset.name}_${it.id}" }) { model ->
                    LiveModelCard(
                        model = model,
                        onToggleFavorite = { onToggleFavorite(model) },
                        onOpenPage = { onOpenLink(model.modelPageUrl) },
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
    onToggleFavorite: (AiModel) -> Unit,
    onOpenLink: (String) -> Unit,
    onUseModel: (AiModel) -> Unit
) {
    if (favorites.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(favorites, key = { "fav_${it.providerPreset.name}_${it.id}" }) { model ->
                LiveModelCard(
                    model = model,
                    onToggleFavorite = { onToggleFavorite(model) },
                    onOpenPage = { onOpenLink(model.modelPageUrl) },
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
    liveOpenRouterFree: Boolean?,
    onToggleFavorite: () -> Unit,
    onOpenPage: () -> Unit,
    onOpenSource: () -> Unit,
    onUseModel: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = model.id,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BadgeChip(
                    text = model.providerPreset.displayName,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                BadgeChip(
                    text = stringResource(R.string.models_badge_free),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
                model.useCases.forEach { uc ->
                    BadgeChip(
                        text = stringResource(useCaseLabelRes(uc)),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (model.supportsVision) {
                    BadgeChip(
                        text = stringResource(R.string.models_badge_vision),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (model.supportsTools) {
                    BadgeChip(
                        text = stringResource(R.string.models_badge_tools),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (model.supportsReasoning) {
                    BadgeChip(
                        text = stringResource(R.string.models_badge_reasoning),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                model.contextLength?.takeIf { it >= 1024 }?.let { ctx ->
                    BadgeChip(
                        text = stringResource(R.string.models_context_tokens, ctx / 1024),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (liveOpenRouterFree != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (liveOpenRouterFree) Icons.Rounded.Check else Icons.Rounded.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (liveOpenRouterFree) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = stringResource(
                            if (liveOpenRouterFree) R.string.models_live_verified_now
                            else R.string.models_live_not_confirmed
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (liveOpenRouterFree) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }

            Text(
                text = "${model.freeTierNote} (${model.verifiedDate})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(onClick = onUseModel) {
                    Text(stringResource(R.string.action_use_model))
                }
                if (model.modelPageUrl.isNotBlank()) {
                    TextButton(onClick = onOpenPage) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_open_link))
                    }
                }
                if (model.verificationSource.isNotBlank()) {
                    AssistChip(
                        onClick = onOpenSource,
                        label = { Text(stringResource(R.string.models_verification_source)) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveModelCard(
    model: AiModel,
    onToggleFavorite: () -> Unit,
    onOpenPage: () -> Unit,
    onUseModel: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = model.id,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (model.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = if (model.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BadgeChip(
                    text = model.providerPreset.displayName,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                if (model.isFreeConfirmed) {
                    val label = if (!model.verifiedDate.isNullOrBlank()) {
                        "${stringResource(R.string.models_badge_free)} · ${model.verifiedDate}"
                    } else {
                        stringResource(R.string.models_badge_free)
                    }
                    BadgeChip(
                        text = label,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                if (model.supportsVision) {
                    BadgeChip(
                        text = stringResource(R.string.models_badge_vision),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (model.supportsTools) {
                    BadgeChip(
                        text = stringResource(R.string.models_badge_tools),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (model.supportsReasoning) {
                    BadgeChip(
                        text = stringResource(R.string.models_badge_reasoning),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                model.contextLength?.takeIf { it >= 1024 }?.let { ctx ->
                    BadgeChip(
                        text = stringResource(R.string.models_context_tokens, ctx / 1024),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!model.freeTierNote.isNullOrBlank()) {
                Text(
                    text = model.freeTierNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(onClick = onUseModel) {
                    Text(stringResource(R.string.action_use_model))
                }
                if (model.modelPageUrl.isNotBlank()) {
                    TextButton(onClick = onOpenPage) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_open_link))
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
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
