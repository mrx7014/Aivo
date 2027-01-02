package com.mrx7014.aivo.ui.screens.chat

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.chat.ChatSearchMatcher
import com.mrx7014.aivo.core.network.ReadableErrorCategory
import com.mrx7014.aivo.core.network.ReadableErrorMapper
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MemoryProposal
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.ProposalStatus
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SearchSource
import com.mrx7014.aivo.domain.model.TermuxProposal
import com.mrx7014.aivo.domain.model.ToolCallRecord
import com.mrx7014.aivo.ui.components.CodePreviewDialog
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.GeminiSearchSuggestionsView
import com.mrx7014.aivo.ui.components.MarkdownText
import com.mrx7014.aivo.ui.components.ModelBrandLogo
import com.mrx7014.aivo.ui.components.extractStandalonePreviewableReply
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary

/**
 * Renders a single conversation message:
 * - User messages stay inside a clean end-aligned bubble.
 * - Assistant replies are **cardless and full-width** for airy reading, keeping actions,
 *   reasoning, tool calls, sources pill, branch controls (tap or swipe), readable errors,
 *   isolated HTML/SVG preview, and optional follow-up suggestion chips crisp and clear.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun ChatMessageBubble(
    message: ChatMessage,
    isUncensored: Boolean,
    isGhostMode: Boolean,
    isStreaming: Boolean,
    isSpeaking: Boolean,
    isBookmarked: Boolean,
    actionsExpanded: Boolean,
    highlightQuery: String = "",
    isActiveSearchMatch: Boolean = false,
    canSwitchModel: Boolean = false,
    isAskThreeGroup: Boolean = false,
    onChooseContinueWithReply: () -> Unit = {},
    followUpSuggestions: List<String> = emptyList(),
    onSelectFollowUp: (String) -> Unit = {},
    onToggleActions: () -> Unit,
    onShowInfo: () -> Unit,
    onEditUserMessage: () -> Unit,
    onRegenerate: () -> Unit,
    onRegenerateWithAnotherModel: () -> Unit,
    onRetryInterrupted: () -> Unit,
    onContinueTruncated: () -> Unit = {},
    onTogglePinned: () -> Unit = {},
    onOpenStudyMode: () -> Unit = {},
    onSaveCodeBlock: ((language: String, code: String) -> Unit)? = null,
    onDiffCodeBlock: ((language: String, code: String) -> Unit)? = null,
    onSaveAllCodeZip: (() -> Unit)? = null,
    onTryAnotherModel: () -> Unit,
    onOpenProviderSettings: () -> Unit,
    onSelectBranch: (Int) -> Unit,
    onToggleSpeak: () -> Unit,
    onAskAbout: () -> Unit,
    onToggleBookmark: () -> Unit,
    onBookmarkCodeBlock: (language: String, code: String) -> Unit,
    onOpenSources: (List<SearchSource>) -> Unit,
    onSaveAsMemory: () -> Unit,
    onApproveMemoryProposal: (proposalId: String, content: String, category: String) -> Unit,
    onDismissMemoryProposal: (proposalId: String) -> Unit,
    onRunTermuxProposal: (TermuxProposal) -> Unit,
    onDismissTermuxProposal: (proposalId: String) -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val isUser = message.role == MessageRole.USER
    var reasoningExpanded by remember(message.id) { mutableStateOf(false) }
    var toolsExpanded by remember(message.id) { mutableStateOf(false) }

    val userBubbleShape = if (isUncensored) {
        RoundedCornerShape(8.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
    }

    val activeMatchBorder = if (isActiveSearchMatch) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
    } else {
        null
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        // Fallback notice banner (if provider failed over)
        message.fallbackNotice?.let { fb ->
            Surface(
                shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = stringResource(
                            R.string.chat_fallback_banner,
                            fb.fromProviderName,
                            fb.toProviderName,
                            fb.reason
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        // Collapsible reasoning block (clearly framed above cardless reply)
        if (!isUser && !message.reasoning.isNullOrBlank()) {
            Surface(
                shape = if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(14.dp),
                color = if (isUncensored) DarkwebSurface.copy(alpha = 0.88f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(14.dp))
                    .clickable { reasoningExpanded = !reasoningExpanded }
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 28.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.chat_reasoning_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (reasoningExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = reasoningExpanded) {
                        Text(
                            text = message.reasoning,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDirection = TextDirection.Content
                            ),
                            color = if (isUncensored) DarkwebTextPrimary.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // Collapsible tool calls block
        if (!isUser && message.toolCalls.isNotEmpty()) {
            Surface(
                shape = if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(14.dp),
                color = if (isUncensored) DarkwebSurface.copy(alpha = 0.88f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(14.dp))
                    .clickable { toolsExpanded = !toolsExpanded }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.chat_tools_used, message.toolCalls.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (toolsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = toolsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            message.toolCalls.forEach { tc ->
                                ToolCallItem(tc)
                            }
                        }
                    }
                }
            }
        }

        if (isUser) {
            val highlightBg = MaterialTheme.colorScheme.tertiaryContainer
            val highlightFg = MaterialTheme.colorScheme.onTertiaryContainer
            val userDisplayText = remember(message.content, highlightQuery, highlightBg, highlightFg) {
                ChatSearchMatcher.highlightAnnotatedString(
                    source = AnnotatedString(message.content),
                    query = highlightQuery,
                    highlightBg = highlightBg,
                    highlightFg = highlightFg
                )
            }
            // User messages remain in a clean bubble aligned to the end
            Surface(
                shape = userBubbleShape,
                border = activeMatchBorder ?: if (isUncensored) BorderStroke(1.dp, DarkwebCrimson) else null,
                color = if (isUncensored) DarkwebBlood.copy(alpha = 0.65f) else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .clip(userBubbleShape)
                    .combinedClickable(
                        enabled = !message.isStreaming,
                        onClick = onToggleActions,
                        onLongClick = onToggleActions
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isUncensored) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "root@aivo:~$",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = DarkwebCrimsonBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (message.attachments.isNotEmpty()) {
                        MessageAttachmentsGrid(attachments = message.attachments)
                    }
                    if (message.content.isNotEmpty()) {
                        Text(
                            text = userDisplayText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                textDirection = TextDirection.Content
                            ),
                            color = if (isUncensored) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (message.isPendingOffline || message.isPinned) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (message.isPendingOffline) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.chat_pending_offline_chip),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    )
                                }
                            }
                            if (message.isPinned) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.chat_pinned_message_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (message.isError) {
            // Item 11: Readable Error Card with Retry, Try another model, Open provider settings,
            // and collapsible redacted technical details
            ReadableErrorCard(
                rawErrorText = message.content,
                isUncensored = isUncensored,
                isStreaming = isStreaming,
                canSwitchModel = canSwitchModel,
                onRetry = onRegenerate,
                onTryAnotherModel = onTryAnotherModel,
                onOpenProviderSettings = onOpenProviderSettings
            )
        } else {
            // Horizontal swipe between branch versions when branchTotal > 1
            val swipeThresholdPx = with(density) { 64.dp.toPx() }
            var dragAccumulator by remember(message.id, message.branchIndex) { mutableFloatStateOf(0f) }
            val branchSwipeModifier = if (message.branchTotal > 1 && !isStreaming) {
                Modifier.pointerInput(message.id, message.branchIndex, message.branchTotal, layoutDirection) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulator = 0f },
                        onDragCancel = { dragAccumulator = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
                        onDragEnd = {
                            val dirSign = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                            val effective = dragAccumulator * dirSign
                            if (effective <= -swipeThresholdPx && message.branchIndex + 1 < message.branchTotal) {
                                onSelectBranch(message.branchIndex + 1)
                            } else if (effective >= swipeThresholdPx && message.branchIndex > 0) {
                                onSelectBranch(message.branchIndex - 1)
                            }
                            dragAccumulator = 0f
                        }
                    )
                }
            } else {
                Modifier
            }

            // Cardless, full-width assistant reply directly on the chat canvas
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(12.dp),
                border = activeMatchBorder,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .then(branchSwipeModifier)
                        .combinedClickable(
                            enabled = !message.isStreaming,
                            onClick = onToggleActions,
                            onLongClick = onToggleActions
                        )
                        .padding(
                            horizontal = if (isActiveSearchMatch) 8.dp else 0.dp,
                            vertical = 4.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isUncensored) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${message.modelId?.substringBefore('+')?.lowercase()?.replace(" ", "-")?.ifBlank { "aivo-dark" } ?: "aivo-dark"}@aivo:~#",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = DarkwebCrimson,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (!message.modelId.isNullOrBlank()) {
                        val friendly = remember(message.modelId) { FriendlyModelName.format(message.modelId) }
                        val inferredPreset = remember(message.providerName) {
                            inferPresetFromProviderName(message.providerName)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ModelBrandLogo(
                                modelId = message.modelId,
                                providerPreset = inferredPreset,
                                size = 18.dp
                            )
                            Text(
                                text = friendly,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (message.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = stringResource(R.string.chat_pinned_message_badge),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    if (message.attachments.isNotEmpty()) {
                        MessageAttachmentsGrid(attachments = message.attachments)
                    }

                    val textColor = if (isUncensored) Color.White else MaterialTheme.colorScheme.onSurface
                    if (message.content.isNotEmpty()) {
                        MarkdownText(
                            markdown = message.content,
                            textColor = textColor,
                            highlightQuery = highlightQuery,
                            onBookmarkCodeBlock = if (!isGhostMode) onBookmarkCodeBlock else null,
                            onSaveCodeBlock = onSaveCodeBlock,
                            onDiffCodeBlock = onDiffCodeBlock
                        )
                    } else if (message.isStreaming) {
                        com.mrx7014.aivo.ui.components.MessageStreamingSkeleton()
                    }

                    // Cut-off reply Continue action (Item 15)
                    if (message.isTruncated && !message.isStreaming && !message.isError) {
                        Surface(
                            shape = RoundedCornerShape(if (isUncensored) 6.dp else 12.dp),
                            color = if (isUncensored) DarkwebSurface else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                            border = BorderStroke(
                                1.dp,
                                if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_truncated_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                FilledTonalButton(
                                    onClick = onContinueTruncated,
                                    enabled = !isStreaming,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.chat_continue_btn),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }

                    if (message.isInterrupted && !message.isStreaming) {
                        Surface(
                            shape = RoundedCornerShape(if (isUncensored) 6.dp else 12.dp),
                            color = if (isUncensored) DarkwebBlood.copy(alpha = 0.72f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                            border = if (isUncensored) BorderStroke(1.dp, DarkwebCrimson) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.chat_interrupted_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isUncensored) Color.White else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                FilledTonalButton(
                                    onClick = onRetryInterrupted,
                                    enabled = !isStreaming,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.chat_retry),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Message actions & branch controls (clearly separated beneath cardless reply or user bubble)
        val showActionBar = !message.isStreaming && !message.isError &&
            (actionsExpanded || (!isUser && message.branchTotal > 1))
        AnimatedVisibility(visible = showActionBar) {
            val actionTint = if (isUncensored) {
                Color.White.copy(alpha = 0.88f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val regenerateCd = stringResource(R.string.chat_regenerate_hint_long_press)
            val standalonePreview = remember(message.content) {
                if (!isUser && !message.isStreaming && !message.isError) {
                    extractStandalonePreviewableReply(message.content)
                } else {
                    null
                }
            }
            val codeBlockCount = remember(message.content) {
                if (!isUser && !message.isStreaming && !message.isError) {
                    com.mrx7014.aivo.core.export.CodeFileSaver.extractCodeFiles(message.content).size
                } else {
                    0
                }
            }
            var showStandalonePreview by remember(message.id) { mutableStateOf(false) }
            if (showStandalonePreview && standalonePreview != null) {
                CodePreviewDialog(
                    language = standalonePreview.first,
                    code = standalonePreview.second,
                    onDismiss = { showStandalonePreview = false }
                )
            }

            Column(
                modifier = Modifier.widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isUser && isAskThreeGroup && message.branchTotal >= 3 && !message.isStreaming) {
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onChooseContinueWithReply,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.ask_three_choose_continue),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                if (standalonePreview != null || (codeBlockCount >= 2 && onSaveAllCodeZip != null)) {
                    FlowRow(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (standalonePreview != null) {
                            OutlinedButton(
                                onClick = { showStandalonePreview = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.code_preview_reply_btn),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        if (codeBlockCount >= 2 && onSaveAllCodeZip != null) {
                            OutlinedButton(
                                onClick = onSaveAllCodeZip,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderZip,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.code_save_zip_btn),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                if (!isUser && message.branchTotal > 1) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (isUncensored) DarkwebSurface else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            IconButton(
                                onClick = { onSelectBranch(message.branchIndex - 1) },
                                enabled = !isStreaming && message.branchIndex > 0
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = stringResource(R.string.branch_previous),
                                    tint = actionTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "${message.branchIndex + 1}/${message.branchTotal}",
                                style = MaterialTheme.typography.labelSmall,
                                color = actionTint
                            )
                            IconButton(
                                onClick = { onSelectBranch(message.branchIndex + 1) },
                                enabled = !isStreaming && message.branchIndex + 1 < message.branchTotal
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = stringResource(R.string.branch_next),
                                    tint = actionTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                if (actionsExpanded) {
                    if (!isUser && message.content.isNotBlank()) {
                        IconButton(onClick = onToggleSpeak) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(
                                    if (isSpeaking) R.string.chat_stop_speaking else R.string.chat_speak
                                ),
                                tint = actionTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        // Ask about this (quote part of reply into composer)
                        IconButton(onClick = onAskAbout) {
                            Icon(
                                imageVector = Icons.Rounded.FormatQuote,
                                contentDescription = stringResource(R.string.chat_quote_action),
                                tint = actionTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        // Study mode: flashcards & quiz from this reply (Item 26)
                        if (!isUncensored) {
                            IconButton(
                                onClick = onOpenStudyMode,
                                enabled = !isStreaming
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = stringResource(R.string.study_mode_action_cd),
                                    tint = actionTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        // Bookmark reply into Saved Library (never in Private/Ghost mode)
                        if (!isGhostMode) {
                            IconButton(onClick = onToggleBookmark) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = stringResource(
                                        if (isBookmarked) R.string.saved_library_bookmark_remove
                                        else R.string.saved_library_bookmark_add
                                    ),
                                    tint = if (isBookmarked) {
                                        if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurface
                                    } else {
                                        actionTint
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    // Pin / Unpin message inside this chat (Item 19)
                    IconButton(onClick = onTogglePinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = stringResource(
                                if (message.isPinned) R.string.chat_unpin_message_cd
                                else R.string.chat_pin_message_cd
                            ),
                            tint = if (message.isPinned) {
                                if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
                            } else {
                                actionTint
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (message.content.isNotBlank()) {
                        IconButton(onClick = onSaveAsMemory) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = stringResource(R.string.chat_save_as_memory),
                                tint = actionTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(message.content)) }) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy),
                            tint = actionTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (isUser) {
                        IconButton(
                            onClick = onEditUserMessage,
                            enabled = !isStreaming
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.chat_edit_message),
                                tint = actionTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        val regenView = androidx.compose.ui.platform.LocalView.current
                        // Tap to regenerate, long-press to pick another model (48dp target + light haptic)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    enabled = !isStreaming,
                                    onClick = onRegenerate,
                                    onLongClick = {
                                        com.mrx7014.aivo.ui.components.AivoHaptics.perform(
                                            regenView,
                                            com.mrx7014.aivo.ui.components.AivoHapticKind.LONG_PRESS
                                        )
                                        if (canSwitchModel) onRegenerateWithAnotherModel()
                                        else onRegenerate()
                                    }
                                )
                                .semantics {
                                    role = Role.Button
                                    contentDescription = regenerateCd
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = actionTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onShowInfo) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = stringResource(R.string.chat_message_info_cd),
                                tint = actionTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            }
        }

        // Item 9: Compact Sources pill with first 3 overlapped favicons + "+N" opening SourcesBottomSheet
        if (!isUser && message.searchSources.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            SourcesPill(
                sources = message.searchSources,
                isUncensored = isUncensored,
                onClick = { onOpenSources(message.searchSources) }
            )
        }

        if (!isUser && !message.geminiSearchSuggestionsHtml.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            val isDarkSurface = isUncensored || MaterialTheme.colorScheme.background.luminance() < 0.5f
            GeminiSearchSuggestionsView(
                renderedContent = message.geminiSearchSuggestionsHtml,
                isDarkTheme = isDarkSurface,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
            )
        }

        // Item 17: 2–3 Follow-up suggestion chips under the last reply (setting OFF by default)
        if (!isUser && !message.isStreaming && !message.isError && followUpSuggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.chat_followups_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    followUpSuggestions.forEach { suggestion ->
                        Surface(
                            onClick = { onSelectFollowUp(suggestion) },
                            enabled = !isStreaming,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (message.memoryProposals.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            message.memoryProposals.forEach { proposal ->
                MemoryProposalCard(
                    proposal = proposal,
                    onApprove = { content, category ->
                        onApproveMemoryProposal(proposal.id, content, category)
                    },
                    onDismiss = { onDismissMemoryProposal(proposal.id) }
                )
            }
        }

        if (message.termuxProposals.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            message.termuxProposals.forEach { proposal ->
                TermuxProposalCard(
                    proposal = proposal,
                    onRun = { onRunTermuxProposal(proposal) },
                    onDismiss = { onDismissTermuxProposal(proposal.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReadableErrorCard(
    rawErrorText: String,
    isUncensored: Boolean,
    isStreaming: Boolean,
    canSwitchModel: Boolean,
    onRetry: () -> Unit,
    onTryAnotherModel: () -> Unit,
    onOpenProviderSettings: () -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val info = remember(rawErrorText) { ReadableErrorMapper.classify(rawErrorText) }
    var detailsExpanded by remember(rawErrorText) { mutableStateOf(false) }

    val (titleRes, bodyRes) = when (info.category) {
        ReadableErrorCategory.AUTH -> R.string.error_title_auth to R.string.error_body_auth
        ReadableErrorCategory.RATE_LIMIT -> R.string.error_title_rate_limit to R.string.error_body_rate_limit
        ReadableErrorCategory.QUOTA -> R.string.error_title_quota to R.string.error_body_quota
        ReadableErrorCategory.MODEL_NOT_FOUND -> R.string.error_title_model_not_found to R.string.error_body_model_not_found
        ReadableErrorCategory.CONTEXT_LENGTH -> R.string.error_title_context_length to R.string.error_body_context_length
        ReadableErrorCategory.NETWORK -> R.string.error_title_network to R.string.error_body_network
        ReadableErrorCategory.TIMEOUT -> R.string.error_title_timeout to R.string.error_body_timeout
        ReadableErrorCategory.SERVER -> R.string.error_title_server to R.string.error_body_server
        ReadableErrorCategory.GENERIC -> R.string.error_title_generic to R.string.error_body_generic
    }

    val errorShape = RoundedCornerShape(if (isUncensored) 8.dp else 18.dp)
    Surface(
        shape = errorShape,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Text(
                text = stringResource(bodyRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onRetry,
                    enabled = !isStreaming,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_retry))
                }
                if (canSwitchModel) {
                    OutlinedButton(
                        onClick = onTryAnotherModel,
                        enabled = !isStreaming,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.error_action_try_another_model))
                    }
                }
                OutlinedButton(
                    onClick = onOpenProviderSettings,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.error_action_provider_settings))
                }
            }

            if (info.redactedTechnicalDetails.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { detailsExpanded = !detailsExpanded }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.error_technical_details),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Icon(
                        imageVector = if (detailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                AnimatedVisibility(visible = detailsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.error_details_redacted_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.78f)
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = info.redactedTechnicalDetails.take(1200),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        TextButton(
                            onClick = { clipboard.setText(AnnotatedString(info.redactedTechnicalDetails)) }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_copy))
                        }
                    }
                }
            }
        }
    }
}

private fun inferPresetFromProviderName(providerName: String?): ProviderPreset {
    val lower = providerName.orEmpty().lowercase()
    return when {
        lower.contains("openrouter") -> ProviderPreset.OPENROUTER
        lower.contains("groq") -> ProviderPreset.GROQ
        lower.contains("gemini") || lower.contains("google") -> ProviderPreset.GOOGLE
        lower.contains("nvidia") -> ProviderPreset.NVIDIA
        lower.contains("hugging") -> ProviderPreset.HUGGINGFACE
        else -> ProviderPreset.CUSTOM
    }
}

@Composable
internal fun ToolCallItem(record: ToolCallRecord) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${record.name} · ${record.durationMs}ms" + if (record.isError) " [ERR]" else "",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = if (record.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = record.argumentsJson.take(240),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (record.resultSummary.isNotBlank()) {
                    Text(
                        text = record.resultSummary.take(240),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun TermuxProposalCard(
    proposal: TermuxProposal,
    onRun: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.termux_card_title),
                    style = MaterialTheme.typography.titleSmall
                )
            }

            Text(
                text = stringResource(R.string.termux_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0E1515),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$ ${proposal.fullCommandLine()}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        ),
                        color = Color(0xFF8FF2E8),
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            }

            if (proposal.workdir.isNotBlank()) {
                Text(
                    text = stringResource(R.string.termux_card_workdir, proposal.workdir),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (proposal.reason.isNotBlank()) {
                Text(
                    text = stringResource(R.string.termux_card_reason, proposal.reason),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (proposal.isHighRisk) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.termux_card_warning),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            if (proposal.status == ProposalStatus.DISMISSED) {
                Text(
                    text = stringResource(R.string.termux_dismissed_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onRun,
                        colors = if (proposal.isHighRisk) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        }
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(
                                if (proposal.status == ProposalStatus.PENDING) R.string.termux_run_button
                                else R.string.termux_run_again_button
                            )
                        )
                    }
                    if (proposal.status == ProposalStatus.PENDING) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.action_dismiss))
                        }
                    }
                }
            }

            if (proposal.status == ProposalStatus.APPROVED) {
                Text(
                    text = stringResource(R.string.termux_executed_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            proposal.exitCode?.let { code ->
                Text(
                    text = stringResource(R.string.termux_result_exit, code),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = if (code == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

            if (proposal.stdout.isNotBlank() || proposal.stderr.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0E1515),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (proposal.stdout.isNotBlank()) {
                                Text(
                                    text = proposal.stdout.take(2500),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    ),
                                    color = Color(0xFFDCE6E4)
                                )
                            }
                            if (proposal.stderr.isNotBlank()) {
                                Text(
                                    text = proposal.stderr.take(1500),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    ),
                                    color = Color(0xFFFF8A80)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MemoryProposalCard(
    proposal: MemoryProposal,
    onApprove: (content: String, category: String) -> Unit,
    onDismiss: () -> Unit
) {
    var editedContent by remember(proposal.id, proposal.content) { mutableStateOf(proposal.content) }
    var editedCategory by remember(proposal.id, proposal.category) { mutableStateOf(proposal.category) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.memory_approval_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            when (proposal.status) {
                ProposalStatus.PENDING -> {
                    Text(
                        text = stringResource(R.string.memory_approval_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    OutlinedTextField(
                        value = editedContent,
                        onValueChange = { editedContent = it },
                        minLines = 1,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editedCategory,
                        onValueChange = { editedCategory = it },
                        label = { Text(stringResource(R.string.memory_category)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onApprove(editedContent, editedCategory) },
                            enabled = editedContent.isNotBlank()
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_approve))
                        }
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.action_dismiss))
                        }
                    }
                }
                ProposalStatus.APPROVED -> {
                    Text(
                        text = proposal.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = stringResource(R.string.memory_approved_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                else -> {
                    Text(
                        text = stringResource(R.string.memory_dismissed_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
