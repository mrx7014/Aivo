package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.RecentModelEntry
import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.ModelBrandLogo
import com.mrx7014.aivo.ui.components.ProviderLogoBadge

private data class PickerModelItem(
    val provider: ProviderConfig,
    val modelId: String,
    val displayName: String,
    val isDefault: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatModelPickerSheet(
    providers: List<ProviderConfig>,
    openAiSpaces: List<SpaceConfig>,
    favoriteModels: List<AiModel>,
    recentModels: List<RecentModelEntry>,
    liveModelsByProviderId: Map<String, List<AiModel>>,
    selectedProviderId: String?,
    selectedModelId: String,
    titleOverride: String? = null,
    onSelectModel: (providerId: String, modelId: String) -> Unit,
    onSelectOpenAiSpace: (SpaceConfig) -> Unit,
    onToggleFavorite: (provider: ProviderConfig, modelId: String) -> Unit,
    onBrowseAllModels: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        ChatModelPickerSheetContent(
            providers = providers,
            openAiSpaces = openAiSpaces,
            favoriteModels = favoriteModels,
            recentModels = recentModels,
            liveModelsByProviderId = liveModelsByProviderId,
            selectedProviderId = selectedProviderId,
            selectedModelId = selectedModelId,
            titleOverride = titleOverride,
            onSelectModel = onSelectModel,
            onSelectOpenAiSpace = onSelectOpenAiSpace,
            onToggleFavorite = onToggleFavorite,
            onBrowseAllModels = onBrowseAllModels
        )
    }
}

@Composable
internal fun ChatModelPickerSheetContent(
    providers: List<ProviderConfig>,
    openAiSpaces: List<SpaceConfig>,
    favoriteModels: List<AiModel>,
    recentModels: List<RecentModelEntry>,
    liveModelsByProviderId: Map<String, List<AiModel>>,
    selectedProviderId: String?,
    selectedModelId: String,
    titleOverride: String? = null,
    onSelectModel: (providerId: String, modelId: String) -> Unit,
    onSelectOpenAiSpace: (SpaceConfig) -> Unit,
    onToggleFavorite: (provider: ProviderConfig, modelId: String) -> Unit,
    onBrowseAllModels: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val normalizedQuery = searchQuery.trim().lowercase()
    val providersById = remember(providers) { providers.associateBy { it.id } }

    val favoriteKeySet = remember(favoriteModels) {
        favoriteModels.map { "${it.providerPreset.name}::${it.id.trim().lowercase()}" }.toSet()
    }

    fun isFavorited(provider: ProviderConfig, modelId: String): Boolean =
        "${provider.preset.name}::${modelId.trim().lowercase()}" in favoriteKeySet

    fun matchesQuery(providerName: String, modelId: String, displayName: String): Boolean {
        if (normalizedQuery.isEmpty()) return true
        return displayName.lowercase().contains(normalizedQuery) ||
            modelId.lowercase().contains(normalizedQuery) ||
            providerName.lowercase().contains(normalizedQuery)
    }

    // 1. Favorites mapped to configured providers
    val favoriteItems = remember(favoriteModels, providers, normalizedQuery) {
        favoriteModels.mapNotNull { fav ->
            val provider = providers.firstOrNull { it.preset == fav.providerPreset } ?: return@mapNotNull null
            val display = fav.displayName.ifBlank { FriendlyModelName.format(fav.id) }
            if (!matchesQuery(provider.name, fav.id, display)) return@mapNotNull null
            PickerModelItem(
                provider = provider,
                modelId = fav.id,
                displayName = display,
                isDefault = provider.defaultModel.equals(fav.id, ignoreCase = true)
            )
        }.distinctBy { "${it.provider.id}::${it.modelId.lowercase()}" }
    }

    // 2. Recent models mapped to configured providers
    val recentItems = remember(recentModels, providersById, normalizedQuery) {
        recentModels.mapNotNull { recent ->
            val provider = providersById[recent.providerId] ?: return@mapNotNull null
            val display = FriendlyModelName.format(recent.modelId)
            if (!matchesQuery(provider.name, recent.modelId, display)) return@mapNotNull null
            PickerModelItem(
                provider = provider,
                modelId = recent.modelId,
                displayName = display,
                isDefault = provider.defaultModel.equals(recent.modelId, ignoreCase = true)
            )
        }.distinctBy { "${it.provider.id}::${it.modelId.lowercase()}" }.take(6)
    }

    // 3. Models grouped by configured provider
    val groupedByProvider = remember(providers, liveModelsByProviderId, normalizedQuery, selectedProviderId, selectedModelId) {
        providers.mapNotNull { provider ->
            val seen = LinkedHashSet<String>()
            val items = mutableListOf<PickerModelItem>()

            fun addModel(modelId: String, displayName: String? = null, isDefault: Boolean = false) {
                val cleanId = modelId.trim()
                if (cleanId.isEmpty() || !seen.add(cleanId.lowercase())) return
                val label = displayName?.takeIf { it.isNotBlank() } ?: FriendlyModelName.format(cleanId)
                if (matchesQuery(provider.name, cleanId, label)) {
                    items.add(
                        PickerModelItem(
                            provider = provider,
                            modelId = cleanId,
                            displayName = label,
                            isDefault = isDefault
                        )
                    )
                }
            }

            // Provider default model always comes first
            val defaultId = provider.defaultModel.ifBlank { provider.preset.suggestedDefaultModel }
            if (defaultId.isNotBlank()) {
                addModel(defaultId, isDefault = true)
            }
            // Currently selected chat model if it belongs to this provider
            if (provider.id == selectedProviderId && selectedModelId.isNotBlank()) {
                addModel(selectedModelId)
            }
            // Verified free catalog models for this preset
            VerifiedFreeModels.ALL
                .filter { it.providerPreset == provider.preset }
                .forEach { verified ->
                    addModel(verified.id, verified.displayName)
                }
            // Live fetched /models entries if available
            liveModelsByProviderId[provider.id].orEmpty().forEach { remote ->
                addModel(remote.id, remote.displayName)
            }

            if (items.isEmpty()) null else (provider to items)
        }
    }

    val filteredSpaces = remember(openAiSpaces, normalizedQuery) {
        if (normalizedQuery.isEmpty()) openAiSpaces
        else openAiSpaces.filter { sp ->
            sp.name.lowercase().contains(normalizedQuery) ||
                sp.repoId.lowercase().contains(normalizedQuery) ||
                sp.openaiModelId.orEmpty().lowercase().contains(normalizedQuery)
        }
    }

    val customTargetProvider = remember(providers, selectedProviderId) {
        providers.firstOrNull { it.id == selectedProviderId } ?: providers.firstOrNull()
    }
    val hasExactMatch = remember(normalizedQuery, groupedByProvider) {
        normalizedQuery.isNotEmpty() && groupedByProvider.any { (_, list) ->
            list.any { it.modelId.equals(normalizedQuery, ignoreCase = true) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleOverride ?: stringResource(R.string.model_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.model_picker_this_chat_only),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onBrowseAllModels) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.chat_browse_models),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = stringResource(R.string.model_picker_search_hint),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_clear)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (favoriteItems.isNotEmpty()) {
                item(key = "header_favorites") {
                    PickerSectionHeader(
                        icon = Icons.Rounded.Star,
                        title = stringResource(R.string.model_picker_section_favorites)
                    )
                }
                items(
                    items = favoriteItems,
                    key = { "fav_${it.provider.id}_${it.modelId}" }
                ) { item ->
                    PickerModelRow(
                        item = item,
                        showProviderSubtitle = true,
                        isSelected = item.provider.id == selectedProviderId &&
                            item.modelId.equals(selectedModelId, ignoreCase = true),
                        isFavorite = true,
                        onSelect = { onSelectModel(item.provider.id, item.modelId) },
                        onToggleFavorite = { onToggleFavorite(item.provider, item.modelId) }
                    )
                }
            }

            if (recentItems.isNotEmpty()) {
                item(key = "header_recent") {
                    PickerSectionHeader(
                        icon = Icons.Rounded.History,
                        title = stringResource(R.string.model_picker_section_recent)
                    )
                }
                items(
                    items = recentItems,
                    key = { "recent_${it.provider.id}_${it.modelId}" }
                ) { item ->
                    PickerModelRow(
                        item = item,
                        showProviderSubtitle = true,
                        isSelected = item.provider.id == selectedProviderId &&
                            item.modelId.equals(selectedModelId, ignoreCase = true),
                        isFavorite = isFavorited(item.provider, item.modelId),
                        onSelect = { onSelectModel(item.provider.id, item.modelId) },
                        onToggleFavorite = { onToggleFavorite(item.provider, item.modelId) }
                    )
                }
            }

            groupedByProvider.forEach { (provider, itemsForProvider) ->
                item(key = "provider_hdr_${provider.id}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProviderLogoBadge(preset = provider.preset, size = 18.dp)
                        Text(
                            text = provider.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                items(
                    items = itemsForProvider,
                    key = { "prov_${it.provider.id}_${it.modelId}" }
                ) { item ->
                    PickerModelRow(
                        item = item,
                        showProviderSubtitle = false,
                        isSelected = item.provider.id == selectedProviderId &&
                            item.modelId.equals(selectedModelId, ignoreCase = true),
                        isFavorite = isFavorited(item.provider, item.modelId),
                        onSelect = { onSelectModel(item.provider.id, item.modelId) },
                        onToggleFavorite = { onToggleFavorite(item.provider, item.modelId) }
                    )
                }
            }

            if (filteredSpaces.isNotEmpty()) {
                item(key = "header_spaces") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_brand_huggingface),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.spaces_group_header),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                items(
                    items = filteredSpaces,
                    key = { "space_${it.id}" }
                ) { space ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectOpenAiSpace(space) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_brand_huggingface),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = space.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = space.openaiModelId?.takeIf { it.isNotBlank() } ?: space.repoId,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (normalizedQuery.isNotEmpty() && !hasExactMatch && customTargetProvider != null) {
                item(key = "custom_model_option") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectModel(customTargetProvider.id, searchQuery.trim())
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProviderLogoBadge(preset = customTargetProvider.preset, size = 20.dp)
                            Text(
                                text = stringResource(
                                    R.string.model_picker_use_custom,
                                    searchQuery.trim(),
                                    customTargetProvider.name
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (favoriteItems.isEmpty() && recentItems.isEmpty() && groupedByProvider.isEmpty() && filteredSpaces.isEmpty()) {
                item(key = "empty_search") {
                    Text(
                        text = stringResource(R.string.model_picker_empty_search),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp, horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PickerModelRow(
    item: PickerModelItem,
    showProviderSubtitle: Boolean,
    isSelected: Boolean,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val border = if (isSelected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModelBrandLogo(
                modelId = item.modelId,
                providerPreset = item.provider.preset,
                size = 30.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.isDefault) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.model_picker_default_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                val subtitle = if (showProviderSubtitle) {
                    "${item.provider.name} · ${item.modelId}"
                } else {
                    item.modelId
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.model_picker_favorite_remove
                        else R.string.model_picker_favorite_add
                    ),
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
