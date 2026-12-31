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
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.MarkdownText
import com.mrx7014.aivo.ui.components.ModelBrandLogo
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private enum class ArenaTab {
    COMPARE,
    MY_RANKING
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    var activeTab by rememberSaveable { mutableStateOf(ArenaTab.COMPARE) }
    var pickerForSide by remember { mutableStateOf<ArenaSide?>(null) }
    var showFullCompareSheet by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showVoteCardAfterAnim by remember(state.roundKey) { mutableStateOf(false) }

    LaunchedEffect(presetModelId) {
        viewModel.prefillLeftModel(presetModelId)
    }

    // One gentle haptic tap when a clear overall speed winner finishes
    LaunchedEffect(state.runId, state.speedVerdict.overallWinner) {
        if (state.runId > 0 && state.speedVerdict.overallWinner != null) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // Show the non-blocking quality vote card only after replies finish AND the speed animation settles
    LaunchedEffect(state.roundKey, state.canVoteCurrentRound, state.speedVerdict.overallWinner, reduceMotion) {
        if (state.canVoteCurrentRound) {
            if (state.speedVerdict.overallWinner != null && !reduceMotion) {
                delay(1100L)
            }
            showVoteCardAfterAnim = true
        } else {
            showVoteCardAfterAnim = false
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
            // Segmented Switch: Compare | My ranking
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = activeTab == ArenaTab.COMPARE,
                    onClick = { activeTab = ArenaTab.COMPARE },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(stringResource(R.string.arena_tab_compare), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = activeTab == ArenaTab.MY_RANKING,
                    onClick = { activeTab = ArenaTab.MY_RANKING },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    val rankLabel = if (state.totalVotesCount > 0) {
                        "${stringResource(R.string.arena_tab_my_ranking)} (${state.totalVotesCount})"
                    } else {
                        stringResource(R.string.arena_tab_my_ranking)
                    }
                    Text(rankLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (activeTab == ArenaTab.MY_RANKING) {
                ArenaPersonalRankingView(
                    rankedModels = state.rankedModels,
                    totalVotesCount = state.totalVotesCount,
                    onRequestReset = { showResetConfirmDialog = true },
                    modifier = Modifier.weight(1f)
                )
            } else if (!state.hasAnyBackend) {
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
                    // Model A & Model B Searchable Pickers (Providers + OpenAI Spaces group)
                    if (isWideScreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ArenaPickerCard(
                                label = stringResource(R.string.arena_model_a),
                                side = state.left,
                                providers = state.providers,
                                openAiSpaces = state.openAiSpaces,
                                onSelectProvider = { viewModel.selectLeft(it) },
                                onSelectSpace = { viewModel.selectLeftSpace(it) },
                                onOpenModelPicker = { pickerForSide = ArenaSide.LEFT },
                                modifier = Modifier.weight(1f)
                            )
                            ArenaPickerCard(
                                label = stringResource(R.string.arena_model_b),
                                side = state.right,
                                providers = state.providers,
                                openAiSpaces = state.openAiSpaces,
                                onSelectProvider = { viewModel.selectRight(it) },
                                onSelectSpace = { viewModel.selectRightSpace(it) },
                                onOpenModelPicker = { pickerForSide = ArenaSide.RIGHT },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        ArenaPickerCard(
                            label = stringResource(R.string.arena_model_a),
                            side = state.left,
                            providers = state.providers,
                            openAiSpaces = state.openAiSpaces,
                            onSelectProvider = { viewModel.selectLeft(it) },
                            onSelectSpace = { viewModel.selectLeftSpace(it) },
                            onOpenModelPicker = { pickerForSide = ArenaSide.LEFT }
                        )
                        ArenaPickerCard(
                            label = stringResource(R.string.arena_model_b),
                            side = state.right,
                            providers = state.providers,
                            openAiSpaces = state.openAiSpaces,
                            onSelectProvider = { viewModel.selectRight(it) },
                            onSelectSpace = { viewModel.selectRightSpace(it) },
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

                        // Task 3: Non-blocking quality vote card (only after both replies succeed & speed animation finishes)
                        AnimatedVisibility(
                            visible = showVoteCardAfterAnim && state.canVoteCurrentRound && !state.currentRoundSkipped
                        ) {
                            ArenaQualityVoteCard(
                                left = state.left,
                                right = state.right,
                                currentVote = state.currentRoundVote,
                                onVote = viewModel::castVote,
                                onSkip = viewModel::skipVote,
                                onOpenFullCompare = { showFullCompareSheet = true }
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

    if (showFullCompareSheet && state.lastPrompt.isNotBlank()) {
        ArenaFullCompareBottomSheet(
            prompt = state.lastPrompt,
            left = state.left,
            right = state.right,
            isWideScreen = isWideScreen,
            canVote = state.canVoteCurrentRound,
            currentVote = state.currentRoundVote,
            onVote = viewModel::castVote,
            onDismiss = { showFullCompareSheet = false }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text(stringResource(R.string.arena_ranking_reset_title)) },
            text = { Text(stringResource(R.string.arena_ranking_reset_body, state.totalVotesCount)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetRanking()
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.arena_ranking_reset_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArenaQualityVoteCard(
    left: ArenaSideState,
    right: ArenaSideState,
    currentVote: ArenaVoteChoice?,
    onVote: (ArenaVoteChoice) -> Unit,
    onSkip: () -> Unit,
    onOpenFullCompare: () -> Unit
) {
    val leftLabel = remember(left.modelId, left.providerName) {
        FriendlyModelName.format(left.modelId).ifBlank { left.providerName }
    }
    val rightLabel = remember(right.modelId, right.providerName) {
        FriendlyModelName.format(right.modelId).ifBlank { right.providerName }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.arena_vote_question),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.arena_vote_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenFullCompare) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.arena_compare_full_replies), maxLines = 1)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = currentVote == ArenaVoteChoice.LEFT,
                    onClick = { onVote(ArenaVoteChoice.LEFT) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (currentVote == ArenaVoteChoice.LEFT) Icons.Rounded.Check else Icons.Rounded.ThumbUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "${stringResource(R.string.arena_model_a)}: $leftLabel",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                FilterChip(
                    selected = currentVote == ArenaVoteChoice.RIGHT,
                    onClick = { onVote(ArenaVoteChoice.RIGHT) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (currentVote == ArenaVoteChoice.RIGHT) Icons.Rounded.Check else Icons.Rounded.ThumbUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "${stringResource(R.string.arena_model_b)}: $rightLabel",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                FilterChip(
                    selected = currentVote == ArenaVoteChoice.TIE,
                    onClick = { onVote(ArenaVoteChoice.TIE) },
                    label = { Text(stringResource(R.string.arena_vote_tie)) }
                )
                FilterChip(
                    selected = currentVote == ArenaVoteChoice.BOTH_BAD,
                    onClick = { onVote(ArenaVoteChoice.BOTH_BAD) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ThumbDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.arena_vote_both_bad)) }
                )
                TextButton(onClick = onSkip) {
                    Text(stringResource(R.string.arena_vote_skip))
                }
            }

            if (currentVote != null) {
                Text(
                    text = stringResource(R.string.arena_vote_recorded_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ArenaFullCompareBottomSheet(
    prompt: String,
    left: ArenaSideState,
    right: ArenaSideState,
    isWideScreen: Boolean,
    canVote: Boolean,
    currentVote: ArenaVoteChoice?,
    onVote: (ArenaVoteChoice) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedSideIdx by remember { mutableIntStateOf(0) }
    val leftName = FriendlyModelName.format(left.modelId).ifBlank { left.providerName }
    val rightName = FriendlyModelName.format(right.modelId).ifBlank { right.providerName }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.arena_full_reply_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(10.dp)
                )
            }

            if (isWideScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FullReplyPane(
                        title = "${stringResource(R.string.arena_model_a)} · $leftName",
                        content = left.content,
                        modifier = Modifier.weight(1f)
                    )
                    FullReplyPane(
                        title = "${stringResource(R.string.arena_model_b)} · $rightName",
                        content = right.content,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedSideIdx == 0,
                        onClick = { selectedSideIdx = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text(
                            text = "${stringResource(R.string.arena_model_a)}: $leftName",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = selectedSideIdx == 1,
                        onClick = { selectedSideIdx = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text(
                            text = "${stringResource(R.string.arena_model_b)}: $rightName",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val activeSide = if (selectedSideIdx == 0) left else right
                val activeTitle = if (selectedSideIdx == 0) leftName else rightName
                FullReplyPane(
                    title = "$activeTitle · ${activeSide.providerName}",
                    content = activeSide.content,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 380.dp)
                )
            }

            if (canVote) {
                HorizontalDivider()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = currentVote == ArenaVoteChoice.LEFT,
                        onClick = { onVote(ArenaVoteChoice.LEFT) },
                        label = { Text("${stringResource(R.string.arena_model_a)}: $leftName", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    FilterChip(
                        selected = currentVote == ArenaVoteChoice.RIGHT,
                        onClick = { onVote(ArenaVoteChoice.RIGHT) },
                        label = { Text("${stringResource(R.string.arena_model_b)}: $rightName", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    FilterChip(
                        selected = currentVote == ArenaVoteChoice.TIE,
                        onClick = { onVote(ArenaVoteChoice.TIE) },
                        label = { Text(stringResource(R.string.arena_vote_tie)) }
                    )
                    FilterChip(
                        selected = currentVote == ArenaVoteChoice.BOTH_BAD,
                        onClick = { onVote(ArenaVoteChoice.BOTH_BAD) },
                        label = { Text(stringResource(R.string.arena_vote_both_bad)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FullReplyPane(
    title: String,
    content: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            MarkdownText(
                markdown = content,
                textColor = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ArenaPersonalRankingView(
    rankedModels: List<ArenaRankedModel>,
    totalVotesCount: Int,
    onRequestReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (rankedModels.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Leaderboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = stringResource(R.string.arena_ranking_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.arena_ranking_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.arena_ranking_votes_summary, totalVotesCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onRequestReset,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.arena_ranking_reset_btn))
                }
            }
        }

        itemsIndexed(rankedModels, key = { _, item -> item.key.normalizedKey }) { index, item ->
            val isSpaceModel = item.key.providerId.startsWith(ChatRepository.SPACE_PROVIDER_PREFIX)
            val speedSummary = buildList {
                item.avgLatencyMs?.let { ms ->
                    add(String.format(Locale.US, "%.1fs", ms / 1000.0))
                }
                item.avgTokensPerSecond?.let { tps ->
                    add(String.format(Locale.US, "%.1f tok/s", tps))
                }
            }.joinToString(" · ")

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
                        Surface(
                            shape = CircleShape,
                            color = if (index == 0 && item.hasEnoughData) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (index == 0 && item.hasEnoughData) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        if (isSpaceModel) {
                            Image(
                                painter = painterResource(R.drawable.ic_brand_huggingface),
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            ModelBrandLogo(
                                modelId = item.key.modelId,
                                providerPreset = ProviderPreset.OPENROUTER,
                                size = 26.dp
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDirection = TextDirection.Content
                                ),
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
                        }

                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (item.hasEnoughData) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.arena_ranking_elo_label, item.eloRating),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (item.hasEnoughData) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    val recordLine = stringResource(
                        R.string.arena_ranking_record_line,
                        item.wins,
                        item.losses,
                        item.ties,
                        item.comparisons
                    ) + if (item.bothBadCount > 0) {
                        stringResource(R.string.arena_ranking_both_bad_suffix, item.bothBadCount)
                    } else {
                        ""
                    }

                    Text(
                        text = recordLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!item.hasEnoughData) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.arena_ranking_not_enough_data),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (speedSummary.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Speed,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.arena_ranking_speed_separate, speedSummary),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
private fun ArenaPickerCard(
    label: String,
    side: ArenaSideState,
    providers: List<ProviderConfig>,
    openAiSpaces: List<SpaceConfig>,
    onSelectProvider: (ProviderConfig) -> Unit,
    onSelectSpace: (SpaceConfig) -> Unit,
    onOpenModelPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val activeProvider = providers.firstOrNull { it.id == side.providerId }
    val friendlyModel = remember(side.modelId, side.isSpace, side.providerName) {
        if (side.isSpace) side.providerName else FriendlyModelName.format(side.modelId)
    }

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
                        if (side.isSpace) {
                            Image(
                                painter = painterResource(R.drawable.ic_brand_huggingface),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        } else if (activeProvider != null) {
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
                        if (openAiSpaces.isNotEmpty()) {
                            if (providers.isNotEmpty()) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            }
                            Text(
                                text = stringResource(R.string.spaces_group_header),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                            openAiSpaces.forEach { sp ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Image(
                                            painter = painterResource(R.drawable.ic_brand_huggingface),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = { Text(sp.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    onClick = {
                                        menuExpanded = false
                                        onSelectSpace(sp)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Searchable Model Picker trigger (replaces free-text model ID box)
            Surface(
                onClick = { if (!side.isSpace) onOpenModelPicker() },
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
                    if (side.isSpace) {
                        Image(
                            painter = painterResource(R.drawable.ic_brand_huggingface),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        ModelBrandLogo(
                            modelId = side.modelId,
                            providerPreset = activeProvider?.preset ?: side.providerPreset,
                            size = 24.dp
                        )
                    }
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
                    if (!side.isSpace) {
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
