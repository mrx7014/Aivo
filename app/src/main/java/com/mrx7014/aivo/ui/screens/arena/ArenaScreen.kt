package com.mrx7014.aivo.ui.screens.arena

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.MarkdownText
import com.mrx7014.aivo.ui.components.ModelBrandLogo
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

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
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    var pickerForSide by remember { mutableStateOf<ArenaSide?>(null) }

    LaunchedEffect(presetModelId) {
        viewModel.prefillLeftModel(presetModelId)
    }

    // One gentle haptic tap when a clear overall speed winner finishes
    LaunchedEffect(state.runId, state.speedVerdict.overallWinner) {
        if (state.runId > 0 && state.speedVerdict.overallWinner != null) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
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
                    // Model A & Model B Searchable Pickers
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
                                onOpenModelPicker = { pickerForSide = ArenaSide.LEFT },
                                modifier = Modifier.weight(1f)
                            )
                            ArenaPickerCard(
                                label = stringResource(R.string.arena_model_b),
                                side = state.right,
                                providers = state.providers,
                                onSelectProvider = { viewModel.selectRight(it) },
                                onOpenModelPicker = { pickerForSide = ArenaSide.RIGHT },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        ArenaPickerCard(
                            label = stringResource(R.string.arena_model_a),
                            side = state.left,
                            providers = state.providers,
                            onSelectProvider = { viewModel.selectLeft(it) },
                            onOpenModelPicker = { pickerForSide = ArenaSide.LEFT }
                        )
                        ArenaPickerCard(
                            label = stringResource(R.string.arena_model_b),
                            side = state.right,
                            providers = state.providers,
                            onSelectProvider = { viewModel.selectRight(it) },
                            onOpenModelPicker = { pickerForSide = ArenaSide.RIGHT }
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
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDirection = TextDirection.Content
                                ),
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        if (state.speedVerdict.hasAnyAward) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Speed,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.arena_speed_disclaimer),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        val verdict = state.speedVerdict
                        if (isWideScreen) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ArenaResultCard(
                                    badge = stringResource(R.string.arena_model_a),
                                    sideKey = ArenaSide.LEFT,
                                    side = state.left,
                                    verdict = verdict,
                                    runId = state.runId,
                                    reduceMotion = reduceMotion,
                                    canPickWinner = !state.isRunning && state.left.content.isNotBlank() && !state.left.isError,
                                    onPickWinner = { viewModel.continueWithWinner(true, onContinueWinner) },
                                    modifier = Modifier.weight(1f)
                                )
                                ArenaResultCard(
                                    badge = stringResource(R.string.arena_model_b),
                                    sideKey = ArenaSide.RIGHT,
                                    side = state.right,
                                    verdict = verdict,
                                    runId = state.runId,
                                    reduceMotion = reduceMotion,
                                    canPickWinner = !state.isRunning && state.right.content.isNotBlank() && !state.right.isError,
                                    onPickWinner = { viewModel.continueWithWinner(false, onContinueWinner) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            ArenaResultCard(
                                badge = stringResource(R.string.arena_model_a),
                                sideKey = ArenaSide.LEFT,
                                side = state.left,
                                verdict = verdict,
                                runId = state.runId,
                                reduceMotion = reduceMotion,
                                canPickWinner = !state.isRunning && state.left.content.isNotBlank() && !state.left.isError,
                                onPickWinner = { viewModel.continueWithWinner(true, onContinueWinner) }
                            )
                            ArenaResultCard(
                                badge = stringResource(R.string.arena_model_b),
                                sideKey = ArenaSide.RIGHT,
                                side = state.right,
                                verdict = verdict,
                                runId = state.runId,
                                reduceMotion = reduceMotion,
                                canPickWinner = !state.isRunning && state.right.content.isNotBlank() && !state.right.isError,
                                onPickWinner = { viewModel.continueWithWinner(false, onContinueWinner) }
                            )
                        }
                    }
                }

                // Bottom Prompt Bar
                Surface(
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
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

    pickerForSide?.let { targetSide ->
        val sideState = if (targetSide == ArenaSide.LEFT) state.left else state.right
        val activeProvider = state.providers.firstOrNull { it.id == sideState.providerId }
        val options = remember(activeProvider) { viewModel.modelOptionsForProvider(activeProvider) }
        ArenaSearchableModelPickerDialog(
            currentModelId = sideState.modelId,
            options = options,
            onDismiss = { pickerForSide = null },
            onSelectModel = { picked ->
                if (targetSide == ArenaSide.LEFT) {
                    viewModel.updateLeftModelId(picked)
                } else {
                    viewModel.updateRightModelId(picked)
                }
                pickerForSide = null
            }
        )
    }
}

@Composable
private fun ArenaPickerCard(
    label: String,
    side: ArenaSideState,
    providers: List<ProviderConfig>,
    onSelectProvider: (ProviderConfig) -> Unit,
    onOpenModelPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val activeProvider = providers.firstOrNull { it.id == side.providerId }
    val friendlyModel = remember(side.modelId) { FriendlyModelName.format(side.modelId) }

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

            // Searchable Model Picker trigger (replaces free-text model ID box)
            Surface(
                onClick = onOpenModelPicker,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModelBrandLogo(
                        modelId = side.modelId,
                        providerPreset = activeProvider?.preset ?: side.providerPreset,
                        size = 24.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = friendlyModel.ifBlank { stringResource(R.string.arena_choose_model) },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (side.modelId.isNotBlank()) {
                            Text(
                                text = side.modelId,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.arena_choose_model),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaSearchableModelPickerDialog(
    currentModelId: String,
    options: List<ArenaModelOption>,
    onDismiss: () -> Unit,
    onSelectModel: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showManualInput by remember { mutableStateOf(false) }
    var manualModelId by remember { mutableStateOf(currentModelId) }

    val filtered = remember(searchQuery, options) {
        val q = searchQuery.trim()
        if (q.isEmpty()) options
        else options.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.modelId.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.arena_choose_model)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.models_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.modelId }) { opt ->
                        val selected = opt.modelId.equals(currentModelId, ignoreCase = true)
                        Surface(
                            onClick = { onSelectModel(opt.modelId) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ModelBrandLogo(
                                    modelId = opt.modelId,
                                    providerPreset = opt.providerPreset,
                                    size = 24.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = opt.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = opt.modelId,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Manual model ID kept as an expandable advanced option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showManualInput = !showManualInput }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.arena_manual_model_id),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showManualInput) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                AnimatedVisibility(visible = showManualInput) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manualModelId,
                            onValueChange = { manualModelId = it },
                            label = { Text(stringResource(R.string.provider_default_model)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FilledTonalButton(
                            onClick = { onSelectModel(manualModelId.trim()) },
                            enabled = manualModelId.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.action_apply))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun ArenaResultCard(
    badge: String,
    sideKey: ArenaSide,
    side: ArenaSideState,
    verdict: ArenaSpeedVerdict,
    runId: Int,
    reduceMotion: Boolean,
    canPickWinner: Boolean,
    onPickWinner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOverallWinner = verdict.overallWinner == sideKey
    val isOverallLoser = verdict.overallWinner != null && verdict.overallWinner != sideKey
    val isSplitFastest = verdict.overallWinner == null && verdict.fastestReplySide == sideKey
    val isSplitHighestSpeed = verdict.overallWinner == null && verdict.highestSpeedSide == sideKey

    val targetScale = if (isOverallWinner) 1.022f else 1f
    val cardScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "arena_winner_scale"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (isOverallLoser) 0.78f else 1f,
        animationSpec = tween(if (reduceMotion) 0 else 280),
        label = "arena_loser_dim"
    )

    val glowPhase = if (isOverallWinner && !reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "winner_glow")
        val anim by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "winner_glow_phase"
        )
        anim
    } else {
        0.5f
    }

    // One-shot particle burst when this card wins overall speed
    val burstProgress = remember(runId, isOverallWinner) { Animatable(0f) }
    LaunchedEffect(runId, isOverallWinner, reduceMotion) {
        if (isOverallWinner && !reduceMotion && runId > 0) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, animationSpec = tween(1050, easing = LinearEasing))
        }
    }

    val gold = Color(0xFFFFC107)
    val amber = Color(0xFFFF8F00)
    val primary = MaterialTheme.colorScheme.primary

    val borderStroke = when {
        isOverallWinner -> BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    gold.copy(alpha = 0.75f + 0.25f * glowPhase),
                    primary,
                    amber.copy(alpha = 0.75f + 0.25f * (1f - glowPhase))
                )
            )
        )
        isSplitFastest || isSplitHighestSpeed -> BorderStroke(1.5.dp, primary.copy(alpha = 0.65f))
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(cardScale)
            .alpha(cardAlpha)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            border = borderStroke,
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Speed winner / split badges
                    if (isOverallWinner) {
                        val bestRatio = maxOf(
                            verdict.timeMarginRatio ?: 0f,
                            verdict.tpsMarginRatio ?: 0f
                        ).takeIf { it >= 1.05f }
                        val ratioText = ArenaSpeedEvaluator.formatRatio(bestRatio)
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color(0xFFFFECB3),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color(0xFF795500),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (ratioText != null) {
                                        stringResource(R.string.arena_speed_winner_margin, ratioText)
                                    } else {
                                        stringResource(R.string.arena_speed_winner_badge)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4E3400)
                                )
                            }
                        }
                    } else if (isSplitFastest || isSplitHighestSpeed) {
                        val ratioText = if (isSplitFastest) {
                            ArenaSpeedEvaluator.formatRatio(verdict.timeMarginRatio)
                        } else {
                            ArenaSpeedEvaluator.formatRatio(verdict.tpsMarginRatio)
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSplitFastest) Icons.Rounded.Bolt else Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                val baseLabel = stringResource(
                                    if (isSplitFastest) R.string.arena_badge_fastest_reply
                                    else R.string.arena_badge_highest_speed
                                )
                                Text(
                                    text = if (ratioText != null) "$baseLabel · $ratioText" else baseLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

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
                                text = FriendlyModelName.format(side.modelId).ifBlank { side.modelId },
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

        // Short particle burst overlay for the overall speed winner (skipped under reduced motion)
        if (isOverallWinner && !reduceMotion && burstProgress.value in 0.01f..0.99f) {
            val p = burstProgress.value
            val palette = listOf(gold, primary, amber, Color(0xFF4ADE80), Color(0xFF38BDF8))
            Canvas(
                modifier = Modifier
                    .matchParentSize()
            ) {
                val originX = size.width * 0.5f
                val originY = 44.dp.toPx()
                val count = 18
                for (i in 0 until count) {
                    val angle = (i.toFloat() / count) * (Math.PI * 2.0)
                    val speed = 48.dp.toPx() + (i % 4) * 26.dp.toPx()
                    val dist = speed * p
                    val gravity = 28.dp.toPx() * p * p
                    val cx = originX + (cos(angle) * dist).toFloat()
                    val cy = originY + (sin(angle) * dist * 0.55).toFloat() + gravity
                    val alpha = (1f - p).coerceIn(0f, 1f)
                    val radius = (4.5f - 2.5f * p).dp.toPx().coerceAtLeast(1.5f)
                    drawCircle(
                        color = palette[i % palette.size].copy(alpha = alpha),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}
