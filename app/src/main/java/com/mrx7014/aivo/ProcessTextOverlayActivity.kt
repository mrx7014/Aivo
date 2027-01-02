package com.mrx7014.aivo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.core.chat.ChatTitleGenerator
import com.mrx7014.aivo.core.network.ReadableErrorMapper
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.UserSettings
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.ProviderRepository
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.MarkdownText
import com.mrx7014.aivo.ui.theme.AivoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * Translucent floating panel launched via Android's standard `ACTION_PROCESS_TEXT` text-selection
 * menu from ANY app — uses zero accessibility services.
 *
 * Allows explaining, summarizing, translating, improving, or asking custom questions about the
 * selected text right over the current app, with Copy, optional Replace (when editable), and
 * "Open in Aivo" handoff. Never exposes Uncensored mode or locked chats.
 */
@AndroidEntryPoint
class ProcessTextOverlayActivity : ComponentActivity() {

    @Inject
    lateinit var preferences: AppPreferences

    @Inject
    lateinit var providerRepository: ProviderRepository

    @Inject
    lateinit var chatRepository: ChatRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val selectedText = intent?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
            ?.toString()
            ?.trim()
            .orEmpty()
        val isReadOnly = intent?.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true) ?: true

        if (selectedText.isBlank()) {
            finish()
            return
        }

        setContent {
            val settings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
            val providers by providerRepository.observeProviders().collectAsStateWithLifecycle(initialValue = emptyList())
            val activeProvider = remember(providers, settings.activeProviderId) {
                providers.firstOrNull { it.id == settings.activeProviderId } ?: providers.firstOrNull()
            }
            val activeModelId = remember(activeProvider) {
                activeProvider?.defaultModel?.takeIf { it.isNotBlank() }
                    ?: activeProvider?.preset?.suggestedDefaultModel.orEmpty()
            }

            // Never expose Uncensored theme/vault from an external overlay
            AivoTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                colorPalette = settings.colorPalette,
                uncensoredMode = false,
                fontScale = settings.fontScale,
                dpiScale = settings.dpiScale
            ) {
                FloatingAskPanel(
                    selectedText = selectedText,
                    isReadOnly = isReadOnly,
                    providerId = activeProvider?.id,
                    providerName = activeProvider?.name,
                    modelId = activeModelId,
                    chatRepository = chatRepository,
                    onReplaceText = { replacement ->
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, replacement)
                        )
                        finish()
                    },
                    onOpenInApp = { convId ->
                        val openIntent = Intent(this, MainActivity::class.java).apply {
                            if (convId != null) {
                                action = MainActivity.ACTION_OPEN_CONVERSATION
                                putExtra(MainActivity.EXTRA_CONVERSATION_ID, convId)
                            } else {
                                action = MainActivity.ACTION_SHORTCUT_NEW_CHAT
                            }
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        startActivity(openIntent)
                        finish()
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }
}

@Composable
private fun FloatingAskPanel(
    selectedText: String,
    isReadOnly: Boolean,
    providerId: String?,
    providerName: String?,
    modelId: String,
    chatRepository: ChatRepository,
    onReplaceText: (String) -> Unit,
    onOpenInApp: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    var question by remember { mutableStateOf("") }
    var lastUserPrompt by remember { mutableStateOf("") }
    var replyText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isStreaming by remember { mutableStateOf(false) }
    var streamJob by remember { mutableStateOf<Job?>(null) }

    val explainPrompt = stringResource(R.string.floating_ask_prompt_explain)
    val summarizePrompt = stringResource(R.string.floating_ask_prompt_summarize)
    val translatePrompt = stringResource(R.string.floating_ask_prompt_translate)
    val improvePrompt = stringResource(R.string.floating_ask_prompt_improve)

    val runPrompt: (String) -> Unit = { instruction ->
        if (providerId != null && modelId.isNotBlank()) {
            streamJob?.cancel()
            val fullPrompt = "$instruction\n\n\"\"\"\n${selectedText.take(4000)}\n\"\"\""
            lastUserPrompt = fullPrompt
            replyText = ""
            errorText = null
            isStreaming = true
            streamJob = coroutineScope.launch {
                val res = chatRepository.streamQuickOverlayPrompt(
                    providerId = providerId,
                    modelId = modelId,
                    prompt = fullPrompt,
                    onDelta = { accumulated -> replyText = accumulated }
                )
                res.onFailure { err ->
                    errorText = ReadableErrorMapper.redactTechnicalDetails(err.message ?: "Request failed")
                }
                isStreaming = false
            }
        }
    }

    LaunchedEffect(Unit) {
        // Keep panel lightweight until user taps a quick action or enters a question.
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.floating_ask_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (modelId.isNotBlank()) {
                                Text(
                                    text = FriendlyModelName.format(modelId),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                }

                // Selected text quote preview
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.floating_ask_selected_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = selectedText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDirection = TextDirection.Content
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (providerId == null || modelId.isBlank()) {
                    Text(
                        text = stringResource(R.string.floating_ask_no_provider),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = { onOpenInApp(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.floating_ask_open_app_btn))
                    }
                } else {
                    // Quick action chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = { runPrompt(explainPrompt) },
                            label = { Text(stringResource(R.string.floating_ask_chip_explain)) }
                        )
                        AssistChip(
                            onClick = { runPrompt(summarizePrompt) },
                            label = { Text(stringResource(R.string.floating_ask_chip_summarize)) }
                        )
                        AssistChip(
                            onClick = { runPrompt(translatePrompt) },
                            label = { Text(stringResource(R.string.floating_ask_chip_translate)) }
                        )
                        AssistChip(
                            onClick = { runPrompt(improvePrompt) },
                            label = { Text(stringResource(R.string.floating_ask_chip_improve)) }
                        )
                    }

                    if (isStreaming) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    if (errorText != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (replyText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                MarkdownText(
                                    markdown = replyText
                                )
                            }
                        }

                        if (!isStreaming) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(replyText))
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_copy))
                                }
                                if (!isReadOnly) {
                                    Button(onClick = { onReplaceText(replyText) }) {
                                        Icon(Icons.Rounded.FindReplace, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.floating_ask_replace_btn))
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            val title = ChatTitleGenerator.draftTitle(
                                                userPrompt = selectedText,
                                                attachmentName = null
                                            )
                                            val conv = chatRepository.createConversation(
                                                title = title,
                                                providerId = providerId,
                                                modelId = modelId,
                                                personaId = null,
                                                isUncensored = false,
                                                providerName = providerName
                                            )
                                            val now = System.currentTimeMillis()
                                            chatRepository.saveMessage(
                                                ChatMessage(
                                                    id = UUID.randomUUID().toString(),
                                                    conversationId = conv.id,
                                                    role = MessageRole.USER,
                                                    content = lastUserPrompt.ifBlank { selectedText },
                                                    createdAt = now
                                                )
                                            )
                                            chatRepository.saveMessage(
                                                ChatMessage(
                                                    id = UUID.randomUUID().toString(),
                                                    conversationId = conv.id,
                                                    role = MessageRole.ASSISTANT,
                                                    content = replyText,
                                                    providerName = providerName,
                                                    modelId = modelId,
                                                    createdAt = now + 1L
                                                )
                                            )
                                            onOpenInApp(conv.id)
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.floating_ask_open_app_btn))
                                }
                            }
                        }
                    }

                    // Custom question input with inline send/stop button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = question,
                            onValueChange = { question = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.floating_ask_input_hint),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilledIconButton(
                            onClick = {
                                if (isStreaming) {
                                    streamJob?.cancel()
                                    isStreaming = false
                                } else if (question.isNotBlank()) {
                                    val q = question.trim()
                                    question = ""
                                    runPrompt(q)
                                }
                            },
                            enabled = isStreaming || question.isNotBlank(),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isStreaming) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(
                                    if (isStreaming) R.string.chat_stop else R.string.chat_send
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
