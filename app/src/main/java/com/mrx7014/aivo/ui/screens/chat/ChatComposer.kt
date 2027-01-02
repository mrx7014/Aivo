package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.PromptTemplate
import com.mrx7014.aivo.core.voice.VoiceState
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.ui.components.VoiceListeningOverlay
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebSurfaceLow
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ChatComposer(
    state: ChatUiState,
    voiceState: VoiceState,
    voiceErrorText: String?,
    inputText: String,
    onInputTextChange: (String) -> Unit,
    isUncensored: Boolean,
    activeSpace: SpaceConfig?,
    canSend: Boolean,
    hasPendingImage: Boolean,
    slashQuery: String?,
    matchingTemplates: List<PromptTemplate>,
    attachMenuExpanded: Boolean,
    onAttachMenuExpandedChange: (Boolean) -> Unit,
    onSelectTemplate: (PromptTemplate) -> Unit,
    onDeleteTemplate: (PromptTemplate) -> Unit,
    onAddCustomTemplate: () -> Unit,
    onStopSpeaking: () -> Unit,
    onDismissVoiceError: () -> Unit,
    onInstallTtsVoice: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onCancelListening: () -> Unit,
    onFinishListening: () -> Unit,
    onRetryListening: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onClearQuote: () -> Unit = {},
    onSend: () -> Unit,
    onStop: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onMicClick: () -> Unit,
    onOpenVoiceMode: (() -> Unit)? = null,
    onToggleSearch: () -> Unit,
    onToggleThinking: () -> Unit,
    onOpenAskThree: () -> Unit = {}
) {
    Surface(
        color = if (isUncensored) DarkwebSurface.copy(alpha = 0.96f) else MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (isUncensored) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.navigationBars
                        .union(WindowInsets.ime)
                        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                )
        ) {
            if (isUncensored) {
                HorizontalDivider(thickness = 1.dp, color = DarkwebBorder)
            }
            if (state.isStreaming || state.isProcessingAttachment) {
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }

            // Slash-command `/` prompt templates picker
            AnimatedVisibility(visible = slashQuery != null) {
                SlashTemplatePopup(
                    templates = matchingTemplates,
                    isUncensored = isUncensored,
                    onSelect = onSelectTemplate,
                    onDelete = onDeleteTemplate,
                    onAddCustom = onAddCustomTemplate
                )
            }

            // Reading aloud indicator with prominent Stop button
            AnimatedVisibility(visible = voiceState.speakingMessageId != null) {
                Surface(
                    color = if (isUncensored) DarkwebBlood.copy(alpha = 0.78f) else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.voice_speaking_banner),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isUncensored) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onStopSpeaking) {
                            Text(stringResource(R.string.chat_stop))
                        }
                    }
                }
            }

            // Missing TTS voice data prompt (e.g. Arabic TTS not installed)
            AnimatedVisibility(visible = voiceState.missingTtsLanguage != null) {
                val missingAr = voiceState.missingTtsLanguage == "ar"
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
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
                                text = stringResource(
                                    if (missingAr) R.string.tts_arabic_missing_title
                                    else R.string.tts_language_missing_title
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissVoiceError) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_dismiss),
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(
                                if (missingAr) R.string.tts_arabic_missing_body
                                else R.string.tts_language_missing_body
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilledTonalButton(onClick = onInstallTtsVoice) {
                                Text(stringResource(R.string.tts_install_voice_btn))
                            }
                            OutlinedButton(onClick = onOpenTtsSettings) {
                                Text(stringResource(R.string.tts_open_settings_btn))
                            }
                        }
                    }
                }
            }

            // Modern RMS-driven voice overlay with Listening, Processing, and Error states
            VoiceListeningOverlay(
                voiceState = voiceState,
                errorMessage = voiceErrorText,
                isUncensored = isUncensored,
                onCancel = onCancelListening,
                onDone = onFinishListening,
                onRetry = onRetryListening
            )

            AnimatedVisibility(visible = hasPendingImage && !state.selectedModelSupportsVision) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                            text = stringResource(R.string.chat_vision_unsupported_warning),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            AnimatedVisibility(visible = state.pendingAttachments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.pendingAttachments.forEach { att ->
                        PendingAttachmentChip(
                            attachment = att,
                            onRemove = { onRemoveAttachment(att.id) }
                        )
                    }
                }
            }

            // Billing disclosure when Search is active on a direct Gemini API model
            AnimatedVisibility(
                visible = !isUncensored && activeSpace == null && state.chatWebSearchEnabled && state.isDirectGeminiActive
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.gemini_grounding_active_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quoted excerpt banner ("Ask about this") above the composer input
            AnimatedVisibility(visible = !state.quotedText.isNullOrBlank()) {
                state.quotedText?.let { quote ->
                    Surface(
                        shape = RoundedCornerShape(if (isUncensored) 8.dp else 14.dp),
                        color = if (isUncensored) DarkwebSurfaceLow else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (isUncensored) DarkwebCrimson.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_quote_banner_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = quote,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onClearQuote,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.chat_quote_clear_cd),
                                    tint = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Unified composer for Normal & Uncensored modes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sendEnabled = (
                    inputText.isNotBlank() ||
                        state.pendingAttachments.isNotEmpty() ||
                        !state.quotedText.isNullOrBlank()
                    ) && canSend
                InlineSendStopInputBox(
                    value = inputText,
                    onValueChange = onInputTextChange,
                    placeholder = stringResource(
                        if (isUncensored) R.string.chat_darkweb_placeholder
                        else R.string.chat_input_placeholder_slash
                    ),
                    isUncensored = isUncensored,
                    isStreaming = state.isStreaming,
                    sendEnabled = sendEnabled,
                    onSend = onSend,
                    onStop = onStop
                )

                val showAttachControl = activeSpace == null || activeSpace.supportsAttachments
                val showSearchControl = activeSpace == null || activeSpace.supportsSearch
                val showThinkingControl = activeSpace == null || activeSpace.supportsThinking
                val showAddMenuControl = showAttachControl || showSearchControl || showThinkingControl

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showAddMenuControl) {
                        if (isUncensored) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = DarkwebSurfaceLow,
                                border = BorderStroke(1.dp, DarkwebBorder),
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = { onAttachMenuExpandedChange(true) },
                                    enabled = !state.isStreaming && canSend
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.composer_add_menu_desc),
                                        tint = DarkwebTextPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = { onAttachMenuExpandedChange(true) },
                                    enabled = !state.isStreaming && canSend
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.composer_add_menu_desc),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Active options shown as compact removable chips (scrollable so icons never clip)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showSearchControl && state.chatWebSearchEnabled) {
                            RemovableActiveOptionChip(
                                icon = Icons.Rounded.Public,
                                label = stringResource(R.string.chat_toggle_search),
                                isUncensored = isUncensored,
                                enabled = !state.isStreaming,
                                onRemove = onToggleSearch
                            )
                        }
                        if (showThinkingControl && state.chatThinkingEnabled) {
                            RemovableActiveOptionChip(
                                icon = Icons.Rounded.Psychology,
                                label = stringResource(R.string.chat_toggle_thinking),
                                isUncensored = isUncensored,
                                enabled = !state.isStreaming,
                                onRemove = onToggleThinking
                            )
                        }
                    }

                    if (isUncensored) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (voiceState.isListening || voiceState.isProcessing) DarkwebBlood else DarkwebSurfaceLow,
                            border = BorderStroke(
                                1.dp,
                                if (voiceState.isListening || voiceState.isProcessing) DarkwebCrimson else DarkwebBorder
                            ),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = onMicClick,
                                enabled = !state.isStreaming && !voiceState.isProcessing
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = stringResource(R.string.chat_voice_input),
                                    tint = if (voiceState.isListening || voiceState.isProcessing) DarkwebCrimsonBright else DarkwebTextMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = onMicClick,
                            enabled = !state.isStreaming && !voiceState.isProcessing,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.chat_voice_input),
                                tint = if (voiceState.isListening || voiceState.isProcessing) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (onOpenVoiceMode != null && !isUncensored && activeSpace == null) {
                        IconButton(
                            onClick = onOpenVoiceMode,
                            enabled = !state.isStreaming && canSend,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = stringResource(R.string.voice_mode_open_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Item 28: One-hand thumb-reachable bottom sheet for the + composer menu
    val showAttachControl = activeSpace == null || activeSpace.supportsAttachments
    val showSearchControl = activeSpace == null || activeSpace.supportsSearch
    val showThinkingControl = activeSpace == null || activeSpace.supportsThinking
    if (attachMenuExpanded) {
        ComposerActionsBottomSheet(
            isUncensored = isUncensored,
            showAttachControl = showAttachControl,
            showSearchControl = showSearchControl,
            showThinkingControl = showThinkingControl,
            showAskThreeControl = !isUncensored && activeSpace == null && !state.isGhostMode && state.providers.isNotEmpty(),
            webSearchEnabled = state.chatWebSearchEnabled,
            thinkingEnabled = state.chatThinkingEnabled,
            onDismiss = { onAttachMenuExpandedChange(false) },
            onPickPhotos = {
                onAttachMenuExpandedChange(false)
                onPickPhotos()
            },
            onPickFiles = {
                onAttachMenuExpandedChange(false)
                onPickFiles()
            },
            onToggleSearch = {
                onAttachMenuExpandedChange(false)
                onToggleSearch()
            },
            onToggleThinking = {
                onAttachMenuExpandedChange(false)
                onToggleThinking()
            },
            onOpenAskThree = {
                onAttachMenuExpandedChange(false)
                onOpenAskThree()
            }
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ComposerActionsBottomSheet(
    isUncensored: Boolean,
    showAttachControl: Boolean,
    showSearchControl: Boolean,
    showThinkingControl: Boolean,
    showAskThreeControl: Boolean,
    webSearchEnabled: Boolean,
    thinkingEnabled: Boolean,
    onDismiss: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickFiles: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleThinking: () -> Unit,
    onOpenAskThree: () -> Unit
) {
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.composer_actions_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            HorizontalDivider(modifier = Modifier.padding(bottom = 4.dp))

            if (showAttachControl) {
                ComposerSheetActionRow(
                    icon = Icons.Rounded.Image,
                    label = stringResource(R.string.chat_attach_photos),
                    onClick = onPickPhotos
                )
                ComposerSheetActionRow(
                    icon = Icons.AutoMirrored.Rounded.InsertDriveFile,
                    label = stringResource(R.string.chat_attach_files),
                    onClick = onPickFiles
                )
            }
            if (showAttachControl && (showSearchControl || showThinkingControl)) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
            if (showSearchControl) {
                ComposerSheetActionRow(
                    icon = Icons.Rounded.Public,
                    label = stringResource(R.string.composer_menu_web_search),
                    active = webSearchEnabled,
                    isUncensored = isUncensored,
                    onClick = onToggleSearch
                )
            }
            if (showThinkingControl) {
                ComposerSheetActionRow(
                    icon = Icons.Rounded.Psychology,
                    label = stringResource(R.string.composer_menu_thinking),
                    active = thinkingEnabled,
                    isUncensored = isUncensored,
                    onClick = onToggleThinking
                )
            }
            if (showAskThreeControl) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                ComposerSheetActionRow(
                    icon = Icons.Rounded.AutoAwesome,
                    label = stringResource(R.string.ask_three_menu_label),
                    onClick = onOpenAskThree
                )
            }
        }
    }
}

@Composable
private fun ComposerSheetActionRow(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    isUncensored: Boolean = false,
    onClick: () -> Unit
) {
    val activeTint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSecondaryContainer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) activeTint else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (active) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = stringResource(R.string.composer_active_on),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = activeTint,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
internal fun RemovableActiveOptionChip(
    icon: ImageVector,
    label: String,
    isUncensored: Boolean,
    enabled: Boolean,
    onRemove: () -> Unit
) {
    val shape = RoundedCornerShape(if (isUncensored) 8.dp else 99.dp)
    val containerColor = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.secondaryContainer
    val borderColor = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.outlineVariant
    val contentColor = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSecondaryContainer

    Surface(
        onClick = onRemove,
        enabled = enabled,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.heightIn(min = 38.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = if (isUncensored) FontFamily.Monospace else FontFamily.Default
                ),
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.composer_chip_remove_desc, label),
                tint = contentColor.copy(alpha = 0.85f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
internal fun SlashTemplatePopup(
    templates: List<PromptTemplate>,
    isUncensored: Boolean,
    onSelect: (PromptTemplate) -> Unit,
    onDelete: (PromptTemplate) -> Unit,
    onAddCustom: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(if (isUncensored) 8.dp else 18.dp),
        color = if (isUncensored) DarkwebSurfaceLow else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (isUncensored) DarkwebCrimson.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .heightIn(max = 220.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.slash_templates_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onAddCustom,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.slash_templates_new), style = MaterialTheme.typography.labelMedium)
                }
            }
            if (templates.isEmpty()) {
                Text(
                    text = stringResource(R.string.slash_templates_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(templates, key = { it.id }) { tpl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(tpl) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = tpl.normalizedCommand,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurface
                            )
                            val isArabicLocale = LocalLocale.current.platformLocale.language == "ar"
                            Text(
                                text = if (isArabicLocale && tpl.titleAr.isNotBlank()) tpl.titleAr else tpl.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!tpl.isBuiltIn) {
                                IconButton(onClick = { onDelete(tpl) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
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
internal fun ChatModeToggleChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    isUncensored: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(if (isUncensored) 6.dp else 99.dp)
    val containerColor = when {
        isUncensored && selected -> DarkwebBlood
        isUncensored -> DarkwebSurfaceLow
        selected -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = when {
        isUncensored && selected -> DarkwebCrimsonBright
        isUncensored -> DarkwebBorder
        selected -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }
    val contentColor = when {
        isUncensored && selected -> DarkwebCrimsonBright
        isUncensored -> DarkwebTextMuted
        selected -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.heightIn(min = 36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = if (isUncensored) FontFamily.Monospace else FontFamily.Default
                ),
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Text input box with an icon-only Send/Stop button embedded at the bottom end.
 *
 * Uses a bottom-aligned Row inside the bordered field container so multiline text can never
 * flow behind the 48dp control at any font scale and mirrors natively in RTL layouts.
 */
@Composable
internal fun InlineSendStopInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isUncensored: Boolean,
    isStreaming: Boolean,
    sendEnabled: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = androidx.compose.ui.platform.LocalView.current
    val reduceMotion = com.mrx7014.aivo.ui.components.LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }

    val shape = RoundedCornerShape(if (isUncensored) 10.dp else 24.dp)
    val containerColor = if (isUncensored) {
        Color(0xFF0A0103)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = when {
        isUncensored && isFocused -> DarkwebCrimson
        isUncensored -> DarkwebBorder
        isFocused -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val borderWidth = if (isFocused) 1.5.dp else 1.dp
    val textColor = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurface
    val placeholderColor = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant
    val cursorColor = if (isUncensored) DarkwebCrimson else MaterialTheme.colorScheme.primary

    val actionButtonShape = if (isUncensored) RoundedCornerShape(8.dp) else CircleShape
    val actionButtonColors = when {
        isUncensored && isStreaming -> IconButtonDefaults.filledIconButtonColors(
            containerColor = DarkwebBlood,
            contentColor = DarkwebCrimsonBright
        )
        isUncensored -> IconButtonDefaults.filledIconButtonColors(
            containerColor = DarkwebCrimson,
            contentColor = DarkwebTextPrimary,
            disabledContainerColor = DarkwebBlood.copy(alpha = 0.45f),
            disabledContentColor = DarkwebTextMuted.copy(alpha = 0.55f)
        )
        isStreaming -> IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
        else -> IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        )
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .padding(vertical = 8.dp)
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    maxLines = if (isUncensored) 5 else 6,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = textColor,
                        textDirection = TextDirection.Content
                    ),
                    cursorBrush = SolidColor(cursorColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused },
                    decorationBox = { innerTextField ->
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    textDirection = TextDirection.Content
                                ),
                                color = placeholderColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        innerTextField()
                    }
                )
            }

            val buttonBorder = if (isUncensored && isStreaming) {
                BorderStroke(1.dp, DarkwebCrimson)
            } else {
                null
            }

            Surface(
                shape = actionButtonShape,
                color = Color.Transparent,
                border = buttonBorder,
                modifier = Modifier.size(48.dp)
            ) {
                FilledIconButton(
                    onClick = {
                        if (isStreaming) {
                            onStop()
                        } else {
                            com.mrx7014.aivo.ui.components.AivoHaptics.perform(
                                view,
                                com.mrx7014.aivo.ui.components.AivoHapticKind.SEND
                            )
                            onSend()
                        }
                    },
                    enabled = isStreaming || sendEnabled,
                    shape = actionButtonShape,
                    colors = actionButtonColors,
                    modifier = Modifier.size(48.dp)
                ) {
                    AnimatedContent(
                        targetState = isStreaming,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                (fadeIn(tween(150)) + scaleIn(initialScale = 0.78f, animationSpec = tween(150)))
                                    .togetherWith(
                                        fadeOut(tween(120)) + scaleOut(targetScale = 0.78f, animationSpec = tween(120))
                                    )
                            }
                        },
                        label = "inline_send_stop_swap"
                    ) { streaming ->
                        if (streaming) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = stringResource(R.string.chat_stop),
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.chat_send),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
