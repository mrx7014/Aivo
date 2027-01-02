package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebSurfaceLow
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AddPromptTemplateDialog(
    onDismiss: () -> Unit,
    onSave: (command: String, title: String, content: String) -> Unit
) {
    var command by remember { mutableStateOf("/") }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.slash_templates_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text(stringResource(R.string.slash_templates_cmd_label)) },
                    placeholder = { Text(stringResource(R.string.slash_templates_cmd_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.slash_templates_name_label)) },
                    placeholder = { Text(stringResource(R.string.slash_templates_name_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(stringResource(R.string.slash_templates_prompt_label)) },
                    placeholder = { Text(stringResource(R.string.slash_templates_prompt_placeholder)) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(command, title, content) },
                enabled = command.trim().removePrefix("/").isNotBlank() && content.isNotBlank()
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
internal fun EditMessageDialog(
    message: ChatMessage,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var editedText by remember(message.id) { mutableStateOf(message.content) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chat_edit_message)) },
        text = {
            OutlinedTextField(
                value = editedText,
                onValueChange = { editedText = it },
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(editedText) },
                enabled = editedText.isNotBlank()
            ) {
                Text(stringResource(R.string.chat_send))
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
internal fun ManualMemoryDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (content: String, category: String) -> Unit
) {
    var memText by remember(initialText) { mutableStateOf(initialText) }
    var memCategory by remember(initialText) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.memory_approval_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.memory_approval_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = memText,
                    onValueChange = { memText = it },
                    label = { Text(stringResource(R.string.memory_hint)) },
                    minLines = 2,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memCategory,
                    onValueChange = { memCategory = it },
                    label = { Text(stringResource(R.string.memory_category)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(memText, memCategory) },
                enabled = memText.isNotBlank()
            ) {
                Text(stringResource(R.string.action_approve))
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
internal fun MessageInfoBottomSheet(
    message: ChatMessage,
    isUncensored: Boolean,
    onDismiss: () -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timestampText = remember(message.createdAt) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(message.createdAt))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (isUncensored) DarkwebSurface else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.chat_message_info_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurface
            )

            if (!message.modelId.isNullOrBlank()) {
                MessageInfoRow(
                    label = stringResource(R.string.chat_message_info_model),
                    value = FriendlyModelName.format(message.modelId),
                    isUncensored = isUncensored
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isUncensored) DarkwebSurfaceLow else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.chat_message_info_model_id),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = message.modelId,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { clipboard.setText(AnnotatedString(message.modelId)) }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.action_copy),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (!message.providerName.isNullOrBlank()) {
                MessageInfoRow(
                    label = stringResource(R.string.chat_message_info_provider),
                    value = message.providerName,
                    isUncensored = isUncensored
                )
            }

            message.latencyMs?.takeIf { it > 0L }?.let { ms ->
                val formatted = if (ms >= 1000L) String.format(Locale.US, "%.2fs (%d ms)", ms / 1000.0, ms) else "${ms} ms"
                MessageInfoRow(
                    label = stringResource(R.string.chat_message_info_latency),
                    value = formatted,
                    isUncensored = isUncensored
                )
            }

            message.tokensPerSecond?.takeIf { it > 0f }?.let { tps ->
                MessageInfoRow(
                    label = stringResource(R.string.chat_message_info_speed),
                    value = String.format(Locale.US, "%.1f tok/s", tps),
                    isUncensored = isUncensored
                )
            }

            message.tokenCount?.takeIf { it > 0 }?.let { tokens ->
                MessageInfoRow(
                    label = stringResource(R.string.chat_message_info_tokens),
                    value = tokens.toString(),
                    isUncensored = isUncensored
                )
            }

            if (message.searchSources.isNotEmpty()) {
                MessageInfoRow(
                    label = stringResource(R.string.chat_message_info_sources),
                    value = message.searchSources.size.toString(),
                    isUncensored = isUncensored
                )
            }

            if (message.toolCalls.isNotEmpty()) {
                MessageInfoRow(
                    label = stringResource(R.string.chat_message_info_tools),
                    value = message.toolCalls.size.toString(),
                    isUncensored = isUncensored
                )
            }

            HorizontalDivider(
                color = if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant
            )

            Text(
                text = timestampText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MessageInfoRow(
    label: String,
    value: String,
    isUncensored: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PinnedMessagesBottomSheet(
    pinnedMessages: List<ChatMessage>,
    isUncensored: Boolean,
    onJumpToMessage: (String) -> Unit,
    onUnpinMessage: (ChatMessage) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (isUncensored) DarkwebSurface else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.chat_pinned_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(
                color = if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant
            )
            pinnedMessages.forEach { msg ->
                val preview = remember(msg.content) {
                    com.mrx7014.aivo.core.markdown.MarkdownPlainText.toPlainPreview(msg.content, maxLen = 140)
                }
                Surface(
                    onClick = {
                        onJumpToMessage(msg.id)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isUncensored) DarkwebSurfaceLow else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = preview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onUnpinMessage(msg) }) {
                            Text(stringResource(R.string.chat_unpin_message_cd))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact fill-in form for prompt templates containing `{variable}` placeholders (Item 21).
 */
@Composable
internal fun TemplateVariablesDialog(
    template: com.mrx7014.aivo.core.preferences.PromptTemplate,
    onInsert: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val variables = remember(template.promptText) {
        com.mrx7014.aivo.core.templates.TemplateVariableParser.extractVariables(template.promptText)
    }
    val valuesMap = remember(template.id, variables) {
        androidx.compose.runtime.mutableStateMapOf<String, String>().apply {
            variables.forEach { put(it, "") }
        }
    }
    val renderedPreview = remember(template.promptText, valuesMap.toMap()) {
        com.mrx7014.aivo.core.templates.TemplateVariableParser.render(template.promptText, valuesMap)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.template_vars_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = template.normalizedCommand,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                variables.forEach { varName ->
                    OutlinedTextField(
                        value = valuesMap[varName].orEmpty(),
                        onValueChange = { valuesMap[varName] = it },
                        label = { Text(varName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.template_vars_preview),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = renderedPreview,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDirection = androidx.compose.ui.text.style.TextDirection.Content
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onInsert(renderedPreview) }) {
                Text(stringResource(R.string.template_vars_insert))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

