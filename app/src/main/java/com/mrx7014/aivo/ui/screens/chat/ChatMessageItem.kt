package com.mrx7014.aivo.ui.screens.chat

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MemoryProposal
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.ProposalStatus
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SearchSource
import com.mrx7014.aivo.domain.model.TermuxProposal
import com.mrx7014.aivo.domain.model.ToolCallRecord
import com.mrx7014.aivo.tools.DuckDuckGoSearchProvider
import com.mrx7014.aivo.tools.NewsRssSearchProvider
import com.mrx7014.aivo.tools.WebSearchTool
import com.mrx7014.aivo.tools.WikipediaSearchProvider
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.GeminiSearchSuggestionsView
import com.mrx7014.aivo.ui.components.MarkdownText
import com.mrx7014.aivo.ui.components.ModelBrandLogo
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
 *   reasoning, tool calls, sources, and branch controls visually distinct and crisp.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun ChatMessageBubble(
    message: ChatMessage,
    isUncensored: Boolean,
    isStreaming: Boolean,
    isSpeaking: Boolean,
    actionsExpanded: Boolean,
    onToggleActions: () -> Unit,
    onShowInfo: () -> Unit,
    onEditUserMessage: () -> Unit,
    onRegenerate: () -> Unit,
    onRetryInterrupted: () -> Unit,
    onSelectBranch: (Int) -> Unit,
    onToggleSpeak: () -> Unit,
    onSaveAsMemory: () -> Unit,
    onApproveMemoryProposal: (proposalId: String, content: String, category: String) -> Unit,
    onDismissMemoryProposal: (proposalId: String) -> Unit,
    onRunTermuxProposal: (TermuxProposal) -> Unit,
    onDismissTermuxProposal: (proposalId: String) -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val isUser = message.role == MessageRole.USER
    var reasoningExpanded by remember(message.id) { mutableStateOf(false) }
    var toolsExpanded by remember(message.id) { mutableStateOf(false) }

    val userBubbleShape = if (isUncensored) {
        RoundedCornerShape(8.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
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
                                tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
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
            // User messages remain in a clean bubble aligned to the end
            Surface(
                shape = userBubbleShape,
                border = if (isUncensored) BorderStroke(1.dp, DarkwebCrimson) else null,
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
                            text = message.content,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                textDirection = TextDirection.Content
                            ),
                            color = if (isUncensored) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        } else if (message.isError) {
            // Errors get a clear semantic error surface even in cardless reply mode
            val errorShape = RoundedCornerShape(if (isUncensored) 8.dp else 16.dp)
            Surface(
                shape = errorShape,
                color = MaterialTheme.colorScheme.errorContainer,
                border = if (isUncensored) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .clip(errorShape)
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
                    MarkdownText(
                        markdown = message.content,
                        textColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        } else {
            // Cardless, full-width assistant reply directly on the chat canvas
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        enabled = !message.isStreaming,
                        onClick = onToggleActions,
                        onLongClick = onToggleActions
                    )
                    .padding(vertical = 4.dp),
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
                    }
                }

                if (message.attachments.isNotEmpty()) {
                    MessageAttachmentsGrid(attachments = message.attachments)
                }

                val textColor = if (isUncensored) Color.White else MaterialTheme.colorScheme.onSurface
                if (message.content.isNotEmpty()) {
                    MarkdownText(
                        markdown = message.content,
                        textColor = textColor
                    )
                } else if (message.isStreaming) {
                    Text(
                        text = "…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

        // Message actions & branch controls (clearly separated beneath cardless reply or user bubble)
        val showActionBar = !message.isStreaming && (actionsExpanded || (!isUser && message.branchTotal > 1))
        AnimatedVisibility(visible = showActionBar) {
            val actionTint = if (isUncensored) {
                Color.White.copy(alpha = 0.88f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            FlowRow(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .padding(top = 4.dp),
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
                        IconButton(
                            onClick = onRegenerate,
                            enabled = !isStreaming
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.chat_regenerate),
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

        if (!isUser && message.searchSources.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            SearchSourcesStrip(
                sources = message.searchSources,
                isUncensored = isUncensored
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchSourcesStrip(
    sources: List<SearchSource>,
    isUncensored: Boolean
) {
    val uriHandler = LocalUriHandler.current
    val providerBadgeRes = remember(sources) {
        val tag = sources.firstNotNullOfOrNull { it.providerTag.takeIf { t -> t.isNotBlank() } }
        when {
            tag.equals(DuckDuckGoSearchProvider.VIA_DUCKDUCKGO, ignoreCase = true) -> R.string.chat_sources_via_ddg
            tag.equals(WikipediaSearchProvider.VIA_WIKIPEDIA, ignoreCase = true) -> R.string.chat_sources_via_wikipedia
            tag.equals(NewsRssSearchProvider.VIA_NEWS, ignoreCase = true) -> R.string.chat_sources_via_news
            tag.equals(WebSearchTool.VIA_WEB_SEARCH, ignoreCase = true) -> R.string.chat_sources_via_web
            else -> null
        }
    }
    Column(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(R.string.chat_sources_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (providerBadgeRes != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = stringResource(providerBadgeRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sources.forEach { source ->
                val host = remember(source.url) {
                    runCatching { Uri.parse(source.url).host.orEmpty().removePrefix("www.") }
                        .getOrDefault("")
                }
                val safeUrl = remember(source.url) {
                    source.url.takeIf {
                        it.startsWith("https://", ignoreCase = true) ||
                            it.startsWith("http://", ignoreCase = true)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(if (isUncensored) 6.dp else 12.dp),
                    color = if (isUncensored) DarkwebSurface else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.clickable(enabled = safeUrl != null) {
                        safeUrl?.let { url -> runCatching { uriHandler.openUri(url) } }
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.widthIn(max = 220.dp)) {
                            Text(
                                text = source.title.ifBlank { host.ifBlank { source.url } },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    textDirection = TextDirection.Content
                                ),
                                color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (host.isNotBlank()) {
                                Text(
                                    text = host,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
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
