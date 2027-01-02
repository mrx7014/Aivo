package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SearchSource
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.domain.model.TermuxProposal
import com.mrx7014.aivo.ui.components.AivoMotion
import com.mrx7014.aivo.ui.components.LocalReduceMotion
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import com.mrx7014.aivo.ui.components.animateMessageEntrance
import com.mrx7014.aivo.ui.screens.spaces.SpaceModeBadge
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChatMessageList(
    state: ChatUiState,
    innerPadding: PaddingValues,
    listState: LazyListState,
    isUncensored: Boolean,
    activeSpace: SpaceConfig?,
    canSend: Boolean,
    canSwitchModel: Boolean,
    autoFollow: Boolean,
    canScrollDown: Boolean,
    speakingMessageId: String?,
    expandedActionMessageId: String?,
    highlightQuery: String = "",
    activeSearchMatchMessageId: String? = null,
    selectedSetupPreset: ProviderPreset,
    onSelectSetupPreset: (ProviderPreset) -> Unit,
    onOpenQuickSetup: (ProviderPreset) -> Unit,
    onOpenModels: () -> Unit,
    onOpenSettings: () -> Unit,
    onSendStarterPrompt: (String) -> Unit,
    onToggleMessageActions: (ChatMessage, isLastReply: Boolean) -> Unit,
    onShowMessageInfo: (ChatMessage) -> Unit,
    onEditUserMessage: (ChatMessage) -> Unit,
    onRegenerateMessage: (ChatMessage) -> Unit,
    onRegenerateWithAnotherModel: (ChatMessage) -> Unit,
    onRetryInterruptedMessage: (ChatMessage) -> Unit,
    onContinueTruncatedMessage: (ChatMessage) -> Unit = {},
    onToggleMessagePinned: (ChatMessage) -> Unit = {},
    onOpenStudyMode: (ChatMessage) -> Unit = {},
    onSaveCodeBlock: ((language: String, code: String) -> Unit)? = null,
    onDiffCodeBlock: ((message: ChatMessage, language: String, code: String) -> Unit)? = null,
    onSaveAllCodeZip: ((ChatMessage) -> Unit)? = null,
    onTryAnotherModel: () -> Unit,
    onSelectBranch: (ChatMessage, Int) -> Unit,
    onChooseContinueWithReply: (ChatMessage) -> Unit = {},
    onToggleSpeak: (ChatMessage) -> Unit,
    onAskAbout: (ChatMessage) -> Unit,
    onToggleBookmark: (ChatMessage) -> Unit,
    onBookmarkCodeBlock: (ChatMessage, language: String, code: String) -> Unit,
    onOpenSources: (List<SearchSource>) -> Unit,
    onSaveAsMemory: (ChatMessage) -> Unit,
    onApproveMemoryProposal: (messageId: String, proposalId: String, content: String, category: String) -> Unit,
    onDismissMemoryProposal: (messageId: String, proposalId: String) -> Unit,
    onRunTermuxProposal: (ChatMessage, TermuxProposal) -> Unit,
    onDismissTermuxProposal: (messageId: String, proposalId: String) -> Unit,
    onJumpToLatest: () -> Unit
) {
    if (!isUncensored && state.providers.isEmpty() && activeSpace == null) {
        val quickPresets = listOf(
            ProviderPreset.OPENROUTER,
            ProviderPreset.GROQ,
            ProviderPreset.GOOGLE,
            ProviderPreset.HUGGINGFACE
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.chat_no_provider_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.chat_no_provider_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Step 1: Pick a free provider
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.chat_setup_step_1),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickPresets.forEach { preset ->
                                FilterChip(
                                    selected = selectedSetupPreset == preset,
                                    onClick = { onSelectSetupPreset(preset) },
                                    leadingIcon = {
                                        ProviderLogoBadge(preset = preset, size = 18.dp)
                                    },
                                    label = { Text(preset.displayName) }
                                )
                            }
                        }
                    }

                    // Step 2: Paste your API key (opens in-place setup sheet)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.chat_setup_step_2),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Button(
                            onClick = { onOpenQuickSetup(selectedSetupPreset) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.chat_setup_continue_btn, selectedSetupPreset.displayName))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onOpenModels) {
                            Text(stringResource(R.string.chat_setup_or_browse))
                        }
                        TextButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.chat_open_settings))
                        }
                    }
                }
            }
        }
    } else if (state.messages.isEmpty()) {
        val starterPrompts = listOf(
            stringResource(R.string.chat_starter_1_title) to stringResource(R.string.chat_starter_1_prompt),
            stringResource(R.string.chat_starter_2_title) to stringResource(R.string.chat_starter_2_prompt),
            stringResource(R.string.chat_starter_3_title) to stringResource(R.string.chat_starter_3_prompt),
            stringResource(R.string.chat_starter_4_title) to stringResource(R.string.chat_starter_4_prompt)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (isUncensored) {
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DarkwebCrimson),
                        colors = CardDefaults.cardColors(
                            containerColor = DarkwebSurface.copy(alpha = 0.88f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.aivo_dark_title),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp
                                ),
                                color = DarkwebCrimson,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(
                                    R.string.chat_darkweb_hero_subtitle,
                                    state.activeUncensoredModel.name
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkwebTextPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (activeSpace != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(R.drawable.ic_brand_huggingface),
                                    contentDescription = null,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Text(
                            text = activeSpace.name,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                textDirection = TextDirection.Content
                            ),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        SpaceModeBadge(mode = activeSpace.effectiveMode)
                        if (activeSpace.description.isNotBlank() && activeSpace.description != activeSpace.name) {
                            Text(
                                text = activeSpace.description,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDirection = TextDirection.Content
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = state.selectedPersona?.avatar ?: "✦",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Text(
                            text = state.selectedPersona?.name ?: stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Tappable example prompts
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.chat_empty_try_asking),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    starterPrompts.forEach { (title, prompt) ->
                        Surface(
                            onClick = {
                                if (!state.isStreaming && canSend) {
                                    onSendStarterPrompt(prompt)
                                }
                            },
                            shape = RoundedCornerShape(if (isUncensored) 8.dp else 16.dp),
                            color = if (isUncensored) DarkwebSurface.copy(alpha = 0.85f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        val lastAssistantId = remember(state.messages) {
            state.messages.lastOrNull { it.role == MessageRole.ASSISTANT }?.id
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 72.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    val reduceMotion = LocalReduceMotion.current
                    val isLastReply = msg.id == lastAssistantId
                    val actionsVisible = isLastReply || expandedActionMessageId == msg.id
                    val replyFollowUps = if (isLastReply && !state.isStreaming && !msg.isError && !msg.isInterrupted) {
                        state.followUpSuggestions
                    } else {
                        emptyList()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = AivoMotion.shortTween(reduceMotion),
                                placementSpec = AivoMotion.listPlacementSpec(reduceMotion),
                                fadeOutSpec = AivoMotion.shortTween(reduceMotion)
                            )
                            .animateMessageEntrance(messageKey = msg.id, reduceMotion = reduceMotion)
                    ) {
                        ChatMessageBubble(
                            message = msg,
                            isUncensored = isUncensored,
                            isGhostMode = state.isGhostMode,
                            isStreaming = state.isStreaming,
                            isSpeaking = speakingMessageId == msg.id,
                            isBookmarked = msg.id in state.bookmarkedMessageIds,
                            actionsExpanded = actionsVisible,
                            highlightQuery = highlightQuery,
                            isActiveSearchMatch = activeSearchMatchMessageId == msg.id,
                            canSwitchModel = canSwitchModel,
                            isAskThreeGroup = msg.branchGroupId != null && msg.branchGroupId == state.askThreeActiveGroupId && msg.branchTotal >= 3,
                            onChooseContinueWithReply = { onChooseContinueWithReply(msg) },
                            followUpSuggestions = replyFollowUps,
                            onSelectFollowUp = onSendStarterPrompt,
                            onToggleActions = { onToggleMessageActions(msg, isLastReply) },
                            onShowInfo = { onShowMessageInfo(msg) },
                            onEditUserMessage = { onEditUserMessage(msg) },
                            onRegenerate = { onRegenerateMessage(msg) },
                            onRegenerateWithAnotherModel = { onRegenerateWithAnotherModel(msg) },
                            onRetryInterrupted = { onRetryInterruptedMessage(msg) },
                            onContinueTruncated = { onContinueTruncatedMessage(msg) },
                            onTogglePinned = { onToggleMessagePinned(msg) },
                            onOpenStudyMode = { onOpenStudyMode(msg) },
                            onSaveCodeBlock = onSaveCodeBlock,
                            onDiffCodeBlock = onDiffCodeBlock?.let { cb ->
                                val hasPriorCode = state.messages
                                    .takeWhile { it.id != msg.id }
                                    .any { prev ->
                                        com.mrx7014.aivo.core.export.CodeFileSaver.extractCodeFiles(prev.content).isNotEmpty()
                                    }
                                if (hasPriorCode) { lang, code -> cb(msg, lang, code) } else null
                            },
                            onSaveAllCodeZip = onSaveAllCodeZip?.let { cb -> { cb(msg) } },
                            onTryAnotherModel = onTryAnotherModel,
                            onOpenProviderSettings = onOpenSettings,
                            onSelectBranch = { targetIdx -> onSelectBranch(msg, targetIdx) },
                            onToggleSpeak = { onToggleSpeak(msg) },
                            onAskAbout = { onAskAbout(msg) },
                            onToggleBookmark = { onToggleBookmark(msg) },
                            onBookmarkCodeBlock = { lang, code -> onBookmarkCodeBlock(msg, lang, code) },
                            onOpenSources = onOpenSources,
                            onSaveAsMemory = { onSaveAsMemory(msg) },
                            onApproveMemoryProposal = { proposalId, content, category ->
                                onApproveMemoryProposal(msg.id, proposalId, content, category)
                            },
                            onDismissMemoryProposal = { proposalId ->
                                onDismissMemoryProposal(msg.id, proposalId)
                            },
                            onRunTermuxProposal = { proposal -> onRunTermuxProposal(msg, proposal) },
                            onDismissTermuxProposal = { proposalId ->
                                onDismissTermuxProposal(msg.id, proposalId)
                            }
                        )
                    }
                }
            }

            // Floating "Jump to latest" pill whenever auto-follow is paused away from bottom
            val reduceMotion = com.mrx7014.aivo.ui.components.LocalReduceMotion.current
            AnimatedVisibility(
                visible = !autoFollow && canScrollDown,
                enter = com.mrx7014.aivo.ui.components.AivoMotion.floatingPillEnter(reduceMotion),
                exit = com.mrx7014.aivo.ui.components.AivoMotion.floatingPillExit(reduceMotion),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Surface(
                    onClick = onJumpToLatest,
                    shape = RoundedCornerShape(if (isUncensored) 8.dp else 99.dp),
                    color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSecondaryContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isUncensored) DarkwebCrimson else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.chat_jump_to_latest),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

/**
 * Scrolls to the very bottom edge of the last list item rather than its top,
 * so long streaming replies always keep their newest lines visible.
 */
internal suspend fun LazyListState.scrollToBottomOfLastItem() {
    val total = layoutInfo.totalItemsCount
    if (total <= 0) return
    val lastIdx = total - 1
    val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()
    if (lastVisible == null || lastVisible.index < lastIdx) {
        scrollToItem(lastIdx)
    }
    val updatedLast = layoutInfo.visibleItemsInfo.lastOrNull()
    if (updatedLast != null && updatedLast.index == lastIdx) {
        val overflow = (updatedLast.offset + updatedLast.size) -
            layoutInfo.viewportEndOffset + layoutInfo.afterContentPadding
        if (overflow > 0) {
            scrollBy(overflow.toFloat())
        }
    }
}
