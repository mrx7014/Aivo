package com.mrx7014.aivo.ui.screens.arena

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.ui.components.MarkdownText
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArenaScreen(
    presetModelId: String? = null,
    isWideScreen: Boolean = false,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onContinueWinner: (String) -> Unit,
    viewModel: ArenaViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(presetModelId) {
        viewModel.prefillLeftModel(presetModelId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.arena_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            if (state.providers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = stringResource(R.string.arena_no_providers),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Button(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.nav_settings))
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Model A & Model B Pickers
                    if (isWideScreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ArenaPickerCard(
                                label = stringResource(R.string.arena_model_a),
                                side = state.left,
                                providers = state.providers,
                                onSelectProvider = { viewModel.selectLeft(it) },
                                onModelIdChange = viewModel::updateLeftModelId,
                                modifier = Modifier.weight(1f)
                            )
                            ArenaPickerCard(
                                label = stringResource(R.string.arena_model_b),
                                side = state.right,
                                providers = state.providers,
                                onSelectProvider = { viewModel.selectRight(it) },
                                onModelIdChange = viewModel::updateRightModelId,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        ArenaPickerCard(
                            label = stringResource(R.string.arena_model_a),
                            side = state.left,
                            providers = state.providers,
                            onSelectProvider = { viewModel.selectLeft(it) },
                            onModelIdChange = viewModel::updateLeftModelId
                        )
                        ArenaPickerCard(
                            label = stringResource(R.string.arena_model_b),
                            side = state.right,
                            providers = state.providers,
                            onSelectProvider = { viewModel.selectRight(it) },
                            onModelIdChange = viewModel::updateRightModelId
                        )
                    }

                    // Live Comparison Output Panels
                    if (state.lastPrompt.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.lastPrompt,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        if (isWideScreen) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ArenaResultCard(
                                    badge = stringResource(R.string.arena_model_a),
                                    side = state.left,
                                    canPickWinner = !state.isRunning && state.left.content.isNotBlank() && !state.left.isError,
                                    onPickWinner = { viewModel.continueWithWinner(true, onContinueWinner) },
                                    modifier = Modifier.weight(1f)
                                )
                                ArenaResultCard(
                                    badge = stringResource(R.string.arena_model_b),
                                    side = state.right,
                                    canPickWinner = !state.isRunning && state.right.content.isNotBlank() && !state.right.isError,
                                    onPickWinner = { viewModel.continueWithWinner(false, onContinueWinner) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            ArenaResultCard(
                                badge = stringResource(R.string.arena_model_a),
                                side = state.left,
                                canPickWinner = !state.isRunning && state.left.content.isNotBlank() && !state.left.isError,
                                onPickWinner = { viewModel.continueWithWinner(true, onContinueWinner) }
                            )
                            ArenaResultCard(
                                badge = stringResource(R.string.arena_model_b),
                                side = state.right,
                                canPickWinner = !state.isRunning && state.right.content.isNotBlank() && !state.right.isError,
                                onPickWinner = { viewModel.continueWithWinner(false, onContinueWinner) }
                            )
                        }
                    }
                }

                // Bottom Prompt Bar
                Surface(
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.promptInput,
                            onValueChange = viewModel::updatePrompt,
                            placeholder = { Text(stringResource(R.string.arena_prompt_hint)) },
                            shape = RoundedCornerShape(22.dp),
                            maxLines = 4,
                            modifier = Modifier.weight(1f)
                        )
                        FilledIconButton(
                            onClick = {
                                if (state.isRunning) viewModel.stopComparison()
                                else viewModel.runComparison()
                            },
                            enabled = state.isRunning || state.promptInput.isNotBlank(),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isRunning) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.arena_compare_action)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaPickerCard(
    label: String,
    side: ArenaSideState,
    providers: List<ProviderConfig>,
    onSelectProvider: (ProviderConfig) -> Unit,
    onModelIdChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val activeProvider = providers.firstOrNull { it.id == side.providerId }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Box {
                    OutlinedButton(
                        onClick = { menuExpanded = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        if (activeProvider != null) {
                            ProviderLogoBadge(preset = activeProvider.preset, size = 16.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = side.providerName.ifBlank { stringResource(R.string.arena_select_provider) },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        providers.forEach { p ->
                            DropdownMenuItem(
                                leadingIcon = { ProviderLogoBadge(preset = p.preset, size = 18.dp) },
                                text = { Text(p.name) },
                                onClick = {
                                    menuExpanded = false
                                    onSelectProvider(p)
                                }
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = side.modelId,
                onValueChange = onModelIdChange,
                label = { Text(stringResource(R.string.provider_default_model)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ArenaResultCard(
    badge: String,
    side: ArenaSideState,
    canPickWinner: Boolean,
    onPickWinner: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$badge · ${side.providerName}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = side.modelId,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val stats = buildList {
                    if (side.latencyMs > 0L) add("${side.latencyMs}ms")
                    side.tokensPerSecond?.let { add(String.format(Locale.US, "%.1f tok/s", it)) }
                    side.tokenCount?.let { add("$it tok") }
                }.joinToString(" · ")
                if (stats.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = stats,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (side.isStreaming) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (side.content.isNotBlank()) {
                MarkdownText(
                    markdown = side.content,
                    textColor = if (side.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            } else if (!side.isStreaming) {
                Text(
                    text = stringResource(R.string.arena_waiting_reply),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canPickWinner) {
                Spacer(modifier = Modifier.height(2.dp))
                FilledTonalButton(
                    onClick = onPickWinner,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.arena_continue_winner))
                }
            }
        }
    }
}
