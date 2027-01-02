package com.mrx7014.aivo.ui.screens.spaces

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.domain.model.SpaceHubSearchItem
import com.mrx7014.aivo.domain.model.SpaceMode

/**
 * "Spaces" section living inside the Models tab (never mixed into Settings Providers).
 * Supports unlimited Spaces (pinned first), live local filtering, paste-a-link,
 * in-app Hugging Face Hub search, and per-Space actions.
 */
@Composable
fun SpacesSection(
    filterQuery: String,
    extraBottomPadding: Dp,
    onOpenSpaceTarget: (SpaceOpenTarget) -> Unit,
    onShowToast: (String) -> Unit,
    onVisibleCountChanged: ((Int) -> Unit)? = null,
    viewModel: SpacesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showPasteLinkDialog by remember { mutableStateOf(false) }
    var showHubSearchSheet by remember { mutableStateOf(false) }
    var editingSpace by remember { mutableStateOf<SpaceConfig?>(null) }
    var keyEditingSpace by remember { mutableStateOf<SpaceConfig?>(null) }
    var deletingSpace by remember { mutableStateOf<SpaceConfig?>(null) }

    val refreshedMsg = stringResource(R.string.spaces_status_refreshed)
    val redetectedTemplate = stringResource(R.string.spaces_status_redetected)

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        onShowToast(msg)
        viewModel.consumeToast()
    }

    val filteredSpaces = remember(state.spaces, filterQuery) {
        val q = filterQuery.trim()
        if (q.isEmpty()) state.spaces
        else state.spaces.filter { s ->
            s.name.contains(q, ignoreCase = true) ||
                s.repoId.contains(q, ignoreCase = true) ||
                s.description.contains(q, ignoreCase = true) ||
                s.effectiveMode.name.contains(q, ignoreCase = true)
        }
    }

    LaunchedEffect(filteredSpaces.size) {
        onVisibleCountChanged?.invoke(filteredSpaces.size)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick action bar: Paste Space link + Search Hugging Face Hub
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { showPasteLinkDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.spaces_add_link_btn),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = {
                    showHubSearchSheet = true
                    viewModel.openHubSearchIfEmpty()
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.spaces_discover_btn),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (filteredSpaces.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 28.dp, end = 28.dp, top = 28.dp, bottom = 28.dp + extraBottomPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_huggingface),
                        contentDescription = null,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = stringResource(R.string.spaces_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.spaces_empty_subtitle),
                        style = MaterialTheme.typography.bodySmall,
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
                    top = 6.dp,
                    bottom = 24.dp + extraBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredSpaces, key = { it.id }) { space ->
                    SpaceListCard(
                        space = space,
                        isBusy = state.busySpaceId == space.id,
                        onOpen = { viewModel.openSpace(space, onOpenSpaceTarget) },
                        onTogglePin = { viewModel.togglePin(space.id) },
                        onEdit = { editingSpace = space },
                        onRefresh = { viewModel.refreshSpaceInfo(space.id, refreshedMsg) },
                        onRedetect = { viewModel.redetectSpaceMode(space.id, redetectedTemplate) },
                        onToggleForceWeb = { viewModel.setForceWebView(space.id, !space.userForcedWebView) },
                        onEditKey = { keyEditingSpace = space },
                        onDelete = { deletingSpace = space }
                    )
                }
            }
        }
    }

    if (showPasteLinkDialog) {
        SpacePasteLinkDialog(
            onDismiss = { showPasteLinkDialog = false },
            onPreview = { parsed, raw ->
                showPasteLinkDialog = false
                viewModel.startPreview(parsed, raw)
            }
        )
    }

    if (showHubSearchSheet) {
        SpaceHubSearchSheet(
            state = state.hubSearch,
            addedRepoIds = state.addedRepoIds,
            addedDirectUrls = state.addedDirectUrls,
            onQueryChange = viewModel::updateHubSearchQuery,
            onToggleSemantic = viewModel::toggleHubSearchSemantic,
            onLoadMore = viewModel::loadMoreHubSearch,
            onRetry = viewModel::retryHubSearch,
            onSelectSpace = { item ->
                val link = HuggingFaceUrlParser.parseSpaceLink(item.repoId)
                    ?: HuggingFaceUrlParser.parseSpaceLink(item.directUrl)
                if (link != null) {
                    showHubSearchSheet = false
                    viewModel.startPreview(link, item.repoId)
                }
            },
            onDismiss = { showHubSearchSheet = false }
        )
    }

    editingSpace?.let { space ->
        SpaceEditDetailsDialog(
            initialName = space.name,
            initialDescription = space.description,
            onDismiss = { editingSpace = null },
            onSave = { name, desc ->
                viewModel.updateSpaceDetails(space.id, name, desc)
                editingSpace = null
            }
        )
    }

    keyEditingSpace?.let { space ->
        SpacePerSpaceKeyDialog(
            spaceName = space.name,
            hasExistingKey = space.hasApiKey,
            onDismiss = { keyEditingSpace = null },
            onSave = { rawKey ->
                viewModel.setPerSpaceToken(space.id, rawKey)
                keyEditingSpace = null
            }
        )
    }

    deletingSpace?.let { space ->
        var deleteHistory by remember(space.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { deletingSpace = null },
            title = { Text(stringResource(R.string.spaces_delete_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.spaces_delete_body, space.name))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { deleteHistory = !deleteHistory }
                    ) {
                        Checkbox(
                            checked = deleteHistory,
                            onCheckedChange = { deleteHistory = it }
                        )
                        Text(
                            text = stringResource(R.string.spaces_delete_history_checkbox),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSpace(space, deleteHistory = deleteHistory)
                        deletingSpace = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSpace = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SpaceListCard(
    space: SpaceConfig,
    isBusy: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onRefresh: () -> Unit,
    onRedetect: () -> Unit,
    onToggleForceWeb: () -> Unit,
    onEditKey: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val effectiveMode = space.effectiveMode

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_huggingface),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (space.pinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = space.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                textDirection = TextDirection.Content
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = stringResource(R.string.spaces_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        SpaceModeBadge(mode = effectiveMode)
                    }
                }

                if (isBusy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.action_more_options)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (space.pinned) R.string.spaces_action_unpin
                                            else R.string.spaces_action_pin
                                        )
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.spaces_action_edit)) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.spaces_action_refresh)) },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onRefresh()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.spaces_action_redetect)) },
                                leadingIcon = { Icon(Icons.Rounded.Radar, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onRedetect()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (space.userForcedWebView) R.string.spaces_action_auto_mode
                                            else R.string.spaces_action_force_web
                                        )
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onToggleForceWeb()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.spaces_action_api_key)) },
                                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEditKey()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.action_delete),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            if (space.description.isNotBlank() && space.description != space.name) {
                Text(
                    text = space.description,
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(onClick = onOpen) {
                    Text(stringResource(R.string.spaces_action_open))
                }
            }
        }
    }
}

@Composable
private fun SpacePasteLinkDialog(
    onDismiss: () -> Unit,
    onPreview: (com.mrx7014.aivo.core.preferences.ParsedSpaceLink, String) -> Unit
) {
    var linkInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_huggingface),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Text(stringResource(R.string.spaces_preset_name))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = linkInput,
                    onValueChange = {
                        linkInput = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.spaces_link_label)) },
                    placeholder = { Text(stringResource(R.string.spaces_link_placeholder)) },
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(stringResource(R.string.spaces_link_invalid)) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = HuggingFaceUrlParser.parseSpaceLink(linkInput)
                    if (parsed != null) {
                        onPreview(parsed, linkInput.trim())
                    } else {
                        showError = true
                    }
                },
                enabled = linkInput.isNotBlank()
            ) {
                Text(stringResource(R.string.spaces_preview_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpaceHubSearchSheet(
    state: SpaceHubSearchUiState,
    addedRepoIds: Set<String>,
    addedDirectUrls: Set<String>,
    onQueryChange: (String) -> Unit,
    onToggleSemantic: (Boolean) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onSelectSpace: (SpaceHubSearchItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.spaces_search_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.spaces_search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear))
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.useSemantic,
                    onClick = { onToggleSemantic(true) },
                    label = { Text(stringResource(R.string.spaces_search_semantic)) }
                )
                FilterChip(
                    selected = !state.useSemantic,
                    onClick = { onToggleSemantic(false) },
                    label = { Text(stringResource(R.string.spaces_search_regular)) }
                )
            }

            when {
                state.isLoading -> {
                    com.mrx7014.aivo.ui.components.SpaceListSkeleton(
                        itemCount = 4,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                state.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.spaces_search_offline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(onClick = onRetry) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.chat_retry))
                        }
                    }
                }
                state.items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.spaces_search_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 440.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.items, key = { it.repoId }) { item ->
                            val isAdded = item.repoId.lowercase() in addedRepoIds ||
                                (item.directUrl.isNotBlank() && item.directUrl.trimEnd('/').lowercase() in addedDirectUrls)
                            Surface(
                                onClick = { onSelectSpace(item) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (item.emoji.isNotBlank()) {
                                            Text(text = item.emoji, style = MaterialTheme.typography.titleMedium)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = item.owner,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isAdded) {
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.spaces_search_added_badge),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (item.shortDescription.isNotBlank()) {
                                        Text(
                                            text = item.shortDescription,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (item.sdk.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                                            ) {
                                                Text(
                                                    text = item.sdk,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Favorite,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = item.likes.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.hasMore) {
                            item(key = "load_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.isLoadingMore) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                    } else {
                                        OutlinedButton(onClick = onLoadMore) {
                                            Text(stringResource(R.string.spaces_search_load_more))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpaceEditDetailsDialog(
    initialName: String,
    initialDescription: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.spaces_edit_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.spaces_preview_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.spaces_preview_desc_label)) },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), description.trim()) },
                enabled = name.isNotBlank()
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

@Composable
fun SpacePerSpaceKeyDialog(
    spaceName: String,
    hasExistingKey: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var tokenInput by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${stringResource(R.string.spaces_key_dialog_title)} · $spaceName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.spaces_key_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text(stringResource(R.string.spaces_action_api_key)) },
                    placeholder = { Text(stringResource(R.string.spaces_key_placeholder)) },
                    supportingText = if (hasExistingKey) {
                        { Text(stringResource(R.string.settings_provider_api_key_saved)) }
                    } else null,
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(
                                imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(
                                    if (showToken) R.string.action_hide_secret else R.string.action_show_secret
                                )
                            )
                        }
                    },
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(tokenInput.trim()) }) {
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
