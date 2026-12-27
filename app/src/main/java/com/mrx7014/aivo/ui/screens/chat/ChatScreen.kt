package com.mrx7014.aivo.ui.screens.chat

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.PromptTemplate
import com.mrx7014.aivo.core.voice.VoiceController
import com.mrx7014.aivo.domain.model.AttachmentType
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MemoryProposal
import com.mrx7014.aivo.domain.model.MessageAttachment
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.ProposalStatus
import com.mrx7014.aivo.domain.model.TermuxProposal
import com.mrx7014.aivo.domain.model.ToolCallRecord
import com.mrx7014.aivo.tools.TermuxCommandPolicy
import com.mrx7014.aivo.tools.TermuxLaunchResult
import com.mrx7014.aivo.ui.components.ActivityBottomSheet
import com.mrx7014.aivo.ui.components.MarkdownText
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebSurfaceLow
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import java.io.File
import java.util.Locale

@Composable
fun ChatScreen(
    conversationId: String?,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenModels: () -> Unit = {},
    onConversationCreated: ((String) -> Unit)? = null,
    isGhostSession: Boolean = false,
    initialSharedText: String? = null,
    initialSharedUri: Uri? = null,
    initialSharedMime: String? = null,
    onSharedContentConsumed: () -> Unit = {},
    viewModel: ChatViewModel = hiltViewModel()
) {
    LaunchedEffect(conversationId, isGhostSession) {
        viewModel.loadConversation(conversationId, ghostMode = isGhostSession)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activityEvents by viewModel.activityEvents.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    var inputText by remember { mutableStateOf("") }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var manualMemoryDraft by remember { mutableStateOf<String?>(null) }
    var providerMenuExpanded by remember { mutableStateOf(false) }
    var attachMenuExpanded by remember { mutableStateOf(false) }
    var showActivitySheet by remember { mutableStateOf(false) }
    var showAddTemplateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialSharedText, initialSharedUri) {
        if (!initialSharedText.isNullOrBlank() || initialSharedUri != null) {
            if (!initialSharedText.isNullOrBlank()) {
                inputText = if (inputText.isBlank()) initialSharedText else "$inputText\n$initialSharedText"
            }
            if (initialSharedUri != null) {
                viewModel.attachSharedUri(initialSharedUri, initialSharedMime)
            }
            onSharedContentConsumed()
        }
    }

    val voiceController = remember(context) {
        VoiceController(context) { transcript ->
            inputText = if (inputText.isBlank()) transcript else "$inputText $transcript"
        }
    }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }
    val voiceState by voiceController.state.collectAsStateWithLifecycle()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.attachImage(uri)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.attachFile(uri)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startListening(state.voiceLanguage, Locale.getDefault())
        }
    }

    val termuxPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Intentional: never auto-run after permission grant; user taps "Run in Termux" explicitly.
    }

    val binaryErrorMsg = stringResource(R.string.attachment_binary_unsupported)
    val readErrorMsg = stringResource(R.string.attachment_read_error)
    val memorySavedMsg = stringResource(R.string.memory_saved_toast)
    val voiceUnavailableMsg = stringResource(R.string.voice_unavailable)
    val voicePermissionMsg = stringResource(R.string.voice_permission_needed)
    val termuxMissingMsg = stringResource(R.string.termux_not_installed_toast)
    val termuxPermMsg = stringResource(R.string.termux_permission_needed)
    val termuxHintMsg = stringResource(R.string.termux_external_apps_hint)

    LaunchedEffect(state.notice, state.customNoticeText) {
        val notice = state.notice ?: return@LaunchedEffect
        val text = when (notice) {
            ChatNotice.ATTACHMENT_BINARY_UNSUPPORTED -> binaryErrorMsg
            ChatNotice.ATTACHMENT_READ_ERROR -> readErrorMsg
            ChatNotice.MEMORY_SAVED -> memorySavedMsg
            ChatNotice.TERMUX_NOT_INSTALLED -> termuxMissingMsg
            ChatNotice.TERMUX_PERMISSION_REQUIRED -> termuxPermMsg
            ChatNotice.TERMUX_EXTERNAL_APPS_HINT -> state.customNoticeText?.let { "$it — $termuxHintMsg" } ?: termuxHintMsg
        }
        snackbarHostState.showSnackbar(text)
        viewModel.consumeNotice()
    }

    LaunchedEffect(voiceState.errorMessage) {
        val err = voiceState.errorMessage ?: return@LaunchedEffect
        val msg = when (err) {
            "UNAVAILABLE" -> voiceUnavailableMsg
            "PERMISSION" -> voicePermissionMsg
            else -> err
        }
        snackbarHostState.showSnackbar(msg)
        voiceController.clearError()
    }

    LaunchedEffect(state.autoSpeakCandidate?.id) {
        val candidate = state.autoSpeakCandidate ?: return@LaunchedEffect
        if (state.autoSpeakReplies) {
            voiceController.speak(candidate.id, candidate.content, state.voiceLanguage)
        }
        viewModel.consumeAutoSpeakCandidate()
    }

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.content?.length) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val hasPendingImage = state.pendingAttachments.any { it.type == AttachmentType.IMAGE }
    val isUncensored = state.uncensoredMode || LocalUncensoredMode.current
    val canSend = state.providers.isNotEmpty() || isUncensored

    val slashQuery = if (inputText.startsWith("/") && !inputText.contains("\n") && !state.isStreaming) {
        inputText.trim().lowercase()
    } else {
        null
    }
    val matchingTemplates = remember(slashQuery, state.promptTemplates) {
        if (slashQuery == null) emptyList()
        else {
            val q = slashQuery.removePrefix("/")
            state.promptTemplates.filter {
                it.normalizedCommand.startsWith(slashQuery) ||
                    it.title.lowercase().contains(q) ||
                    it.titleAr.lowercase().contains(q)
            }
        }
    }

    val darkCursorVisible = if (isUncensored) {
        val infinite = rememberInfiniteTransition(label = "dark_header_cursor")
        val blink by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cursor_alpha"
        )
        blink > 0.5f
    } else {
        false
    }

    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    colors = if (isUncensored) {
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = DarkwebSurface.copy(alpha = 0.92f)
                        )
                    } else {
                        TopAppBarDefaults.topAppBarColors()
                    },
                    navigationIcon = {
                        if (showBackButton) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back)
                                )
                            }
                        }
                    },
                    title = {
                        if (isUncensored) {
                            Column {
                                Text(
                                    text = stringResource(R.string.aivo_dark_title) + if (darkCursorVisible) "_" else " ",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = DarkwebCrimson,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${state.activeUncensoredModel.name} · ${if (state.isGhostMode) stringResource(R.string.ghost_mode_badge) else stringResource(R.string.aivo_dark_mode_on)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkwebCrimsonBright.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.clickable(enabled = state.providers.isNotEmpty()) {
                                    providerMenuExpanded = true
                                }
                            ) {
                                Text(
                                    text = if (state.isGhostMode) {
                                        stringResource(R.string.ghost_mode_title)
                                    } else {
                                        state.conversation?.title ?: stringResource(R.string.app_name)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = if (state.selectedProvider != null) {
                                    "${state.selectedProvider?.name} · ${state.selectedModelId.ifBlank { "—" }}"
                                } else {
                                    stringResource(R.string.chat_no_provider_title)
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                DropdownMenu(
                                    expanded = providerMenuExpanded,
                                    onDismissRequest = { providerMenuExpanded = false }
                                ) {
                                    state.providers.forEach { provider ->
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                ProviderLogoBadge(preset = provider.preset, size = 22.dp)
                                            },
                                            text = {
                                                Column {
                                                    Text(provider.name, style = MaterialTheme.typography.labelLarge)
                                                    Text(
                                                        provider.defaultModel.ifBlank { provider.preset.suggestedDefaultModel },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            },
                                            onClick = {
                                                providerMenuExpanded = false
                                                viewModel.selectProviderAndModel(
                                                    provider.id,
                                                    provider.defaultModel.ifBlank { provider.preset.suggestedDefaultModel }
                                                )
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        text = {
                                            Text(
                                                stringResource(R.string.chat_browse_models),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        onClick = {
                                            providerMenuExpanded = false
                                            onOpenModels()
                                        }
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = viewModel::toggleGhostMode) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = stringResource(R.string.ghost_mode_toggle),
                                tint = when {
                                    state.isGhostMode && isUncensored -> DarkwebCrimsonBright
                                    state.isGhostMode -> MaterialTheme.colorScheme.primary
                                    isUncensored -> DarkwebTextMuted
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(onClick = { showActivitySheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = stringResource(R.string.chat_activity_button),
                                tint = if (isUncensored) DarkwebCrimson else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (isUncensored) {
                            IconButton(onClick = onOpenSettings) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.chat_open_settings),
                                    tint = DarkwebTextMuted
                                )
                            }
                        }
                    }
                )
                AnimatedVisibility(visible = state.isGhostMode) {
                    Surface(
                        color = if (isUncensored) DarkwebBlood.copy(alpha = 0.72f) else MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.ghost_mode_banner),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUncensored) Color.White else MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (isUncensored) {
                    HorizontalDivider(thickness = 1.dp, color = DarkwebBorder)
                    AnimatedVisibility(visible = state.queueStatusText != null) {
                        state.queueStatusText?.let { qStatus ->
                            Surface(
                                color = DarkwebSurfaceLow.copy(alpha = 0.92f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(3.dp),
                                            color = DarkwebBlood,
                                            border = BorderStroke(1.dp, DarkwebCrimson)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.chat_darkweb_queue, qStatus),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = DarkwebCrimsonBright,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = if (isUncensored) DarkwebSurface.copy(alpha = 0.96f) else MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = if (isUncensored) 0.dp else 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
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
                            onSelect = { tpl -> inputText = tpl.promptText },
                            onDelete = { tpl -> viewModel.deletePromptTemplate(tpl.id) },
                            onAddCustom = { showAddTemplateDialog = true }
                        )
                    }

                    AnimatedVisibility(visible = voiceState.isListening) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = voiceState.partialTranscript.ifBlank {
                                        stringResource(R.string.chat_listening)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = voiceController::stopListening) {
                                    Text(stringResource(R.string.chat_stop))
                                }
                            }
                        }
                    }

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
                                    onRemove = { viewModel.removePendingAttachment(att.id) }
                                )
                            }
                        }
                    }

                    if (isUncensored) {
                        // Clean two-row crimson terminal composer with Attach, Mic, Search & Thinking toggles
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.chat_darkweb_placeholder),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DarkwebCrimson,
                                    unfocusedBorderColor = DarkwebBorder,
                                    focusedContainerColor = Color(0xFF0A0103),
                                    unfocusedContainerColor = Color(0xFF0A0103),
                                    cursorColor = DarkwebCrimson,
                                    focusedTextColor = DarkwebTextPrimary,
                                    unfocusedTextColor = DarkwebTextPrimary,
                                    focusedPlaceholderColor = DarkwebTextMuted,
                                    unfocusedPlaceholderColor = DarkwebTextMuted
                                ),
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = DarkwebSurfaceLow,
                                            border = BorderStroke(1.dp, DarkwebBorder),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            IconButton(
                                                onClick = { attachMenuExpanded = true },
                                                enabled = !state.isStreaming && canSend
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AttachFile,
                                                    contentDescription = stringResource(R.string.chat_attach_file),
                                                    tint = DarkwebTextMuted,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = attachMenuExpanded,
                                            onDismissRequest = { attachMenuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.chat_attach_image)) },
                                                leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                                onClick = {
                                                    attachMenuExpanded = false
                                                    imagePickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.chat_attach_file_or_pdf)) },
                                                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                                                onClick = {
                                                    attachMenuExpanded = false
                                                    filePickerLauncher.launch(arrayOf("application/pdf", "text/*", "application/json", "*/*"))
                                                }
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (voiceState.isListening) DarkwebBlood else DarkwebSurfaceLow,
                                        border = BorderStroke(
                                            1.dp,
                                            if (voiceState.isListening) DarkwebCrimson else DarkwebBorder
                                        ),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (voiceState.isListening) {
                                                    voiceController.stopListening()
                                                } else {
                                                    val granted = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.RECORD_AUDIO
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (granted) {
                                                        voiceController.startListening(state.voiceLanguage, Locale.getDefault())
                                                    } else {
                                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    }
                                                }
                                            },
                                            enabled = !state.isStreaming
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Mic,
                                                contentDescription = stringResource(R.string.chat_voice_input),
                                                tint = if (voiceState.isListening) DarkwebCrimsonBright else DarkwebTextMuted,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }

                                    ChatModeToggleChip(
                                        icon = Icons.Rounded.Public,
                                        label = stringResource(R.string.chat_toggle_search),
                                        selected = state.chatWebSearchEnabled,
                                        isUncensored = true,
                                        enabled = !state.isStreaming,
                                        onClick = viewModel::toggleChatWebSearch
                                    )

                                    ChatModeToggleChip(
                                        icon = Icons.Rounded.Psychology,
                                        label = stringResource(R.string.chat_toggle_thinking),
                                        selected = state.chatThinkingEnabled,
                                        isUncensored = true,
                                        enabled = !state.isStreaming,
                                        onClick = viewModel::toggleChatThinking
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                if (state.isStreaming) {
                                    Button(
                                        onClick = viewModel::stopStreaming,
                                        shape = RoundedCornerShape(6.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DarkwebBlood,
                                            contentColor = DarkwebCrimsonBright
                                        ),
                                        border = BorderStroke(1.dp, DarkwebCrimson),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = stringResource(R.string.chat_darkweb_kill),
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                } else {
                                    val sendEnabled = (inputText.isNotBlank() || state.pendingAttachments.isNotEmpty()) && canSend
                                    Button(
                                        onClick = {
                                            val msg = inputText
                                            inputText = ""
                                            voiceController.stopListening()
                                            viewModel.sendMessage(
                                                text = msg,
                                                onConversationCreated = onConversationCreated
                                            )
                                        },
                                        enabled = sendEnabled,
                                        shape = RoundedCornerShape(6.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DarkwebCrimson,
                                            contentColor = DarkwebTextPrimary,
                                            disabledContainerColor = DarkwebBlood.copy(alpha = 0.45f),
                                            disabledContentColor = DarkwebTextMuted.copy(alpha = 0.6f)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = stringResource(R.string.chat_darkweb_run),
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Clean two-row expressive composer with full-width input and Search & Thinking toggles
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.chat_input_placeholder_slash),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                shape = RoundedCornerShape(24.dp),
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box {
                                        IconButton(
                                            onClick = { attachMenuExpanded = true },
                                            enabled = !state.isStreaming && canSend,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AttachFile,
                                                contentDescription = stringResource(R.string.chat_attach_file),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = attachMenuExpanded,
                                            onDismissRequest = { attachMenuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.chat_attach_image)) },
                                                leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                                onClick = {
                                                    attachMenuExpanded = false
                                                    imagePickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.chat_attach_file_or_pdf)) },
                                                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                                                onClick = {
                                                    attachMenuExpanded = false
                                                    filePickerLauncher.launch(arrayOf("application/pdf", "text/*", "application/json", "*/*"))
                                                }
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            if (voiceState.isListening) {
                                                voiceController.stopListening()
                                            } else {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) {
                                                    voiceController.startListening(state.voiceLanguage, Locale.getDefault())
                                                } else {
                                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            }
                                        },
                                        enabled = !state.isStreaming,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = stringResource(R.string.chat_voice_input),
                                            tint = if (voiceState.isListening) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    ChatModeToggleChip(
                                        icon = Icons.Rounded.Public,
                                        label = stringResource(R.string.chat_toggle_search),
                                        selected = state.chatWebSearchEnabled,
                                        isUncensored = false,
                                        enabled = !state.isStreaming,
                                        onClick = viewModel::toggleChatWebSearch
                                    )

                                    ChatModeToggleChip(
                                        icon = Icons.Rounded.Psychology,
                                        label = stringResource(R.string.chat_toggle_thinking),
                                        selected = state.chatThinkingEnabled,
                                        isUncensored = false,
                                        enabled = !state.isStreaming,
                                        onClick = viewModel::toggleChatThinking
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                if (state.isStreaming) {
                                    FilledIconButton(
                                        onClick = viewModel::stopStreaming,
                                        shape = CircleShape,
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        ),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = stringResource(R.string.chat_stop)
                                        )
                                    }
                                } else {
                                    FilledIconButton(
                                        onClick = {
                                            val msg = inputText
                                            inputText = ""
                                            voiceController.stopListening()
                                            viewModel.sendMessage(
                                                text = msg,
                                                onConversationCreated = onConversationCreated
                                            )
                                        },
                                        enabled = (inputText.isNotBlank() || state.pendingAttachments.isNotEmpty()) && canSend,
                                        shape = CircleShape,
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = stringResource(R.string.chat_send)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (!isUncensored && state.providers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = stringResource(R.string.chat_no_provider_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.chat_no_provider_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.chat_open_settings))
                        }
                    }
                }
            }
        } else if (state.messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isUncensored) {
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, DarkwebCrimson),
                        colors = CardDefaults.cardColors(
                            containerColor = DarkwebSurface.copy(alpha = 0.88f)
                        ),
                        modifier = Modifier.widthIn(max = 520.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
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
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        isUncensored = isUncensored,
                        isStreaming = state.isStreaming,
                        isSpeaking = voiceState.speakingMessageId == msg.id,
                        onEditUserMessage = { editingMessage = msg },
                        onRegenerate = { viewModel.regenerateMessage(msg) },
                        onSelectBranch = { targetIdx -> viewModel.selectMessageBranch(msg, targetIdx) },
                        onToggleSpeak = {
                            if (voiceState.speakingMessageId == msg.id) {
                                voiceController.stopSpeaking()
                            } else {
                                voiceController.speak(msg.id, msg.content, state.voiceLanguage)
                            }
                        },
                        onSaveAsMemory = { manualMemoryDraft = msg.content.take(400) },
                        onApproveMemoryProposal = { proposalId, content, category ->
                            viewModel.approveMemoryProposal(msg.id, proposalId, content, category)
                        },
                        onDismissMemoryProposal = { proposalId ->
                            viewModel.dismissMemoryProposal(msg.id, proposalId)
                        },
                        onRunTermuxProposal = { proposal ->
                            val launchResult = viewModel.runTermuxProposalOnUserTap(
                                conversationId = msg.conversationId,
                                messageId = msg.id,
                                proposal = proposal
                            )
                            if (launchResult == TermuxLaunchResult.PermissionRequired) {
                                termuxPermissionLauncher.launch(TermuxCommandPolicy.PERMISSION_RUN_COMMAND)
                            }
                        },
                        onDismissTermuxProposal = { proposalId ->
                            viewModel.dismissTermuxProposal(msg.id, proposalId)
                        }
                    )
                }
            }
        }
    }

    if (showActivitySheet) {
        ActivityBottomSheet(
            events = activityEvents,
            onCopyLog = viewModel::formatSanitizedActivityLog,
            onClear = viewModel::clearActivityLog,
            onDismiss = { showActivitySheet = false }
        )
    }

    editingMessage?.let { msg ->
        var editedText by remember(msg.id) { mutableStateOf(msg.content) }
        AlertDialog(
            onDismissRequest = { editingMessage = null },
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
                    onClick = {
                        viewModel.editUserMessageAndResend(msg, editedText)
                        editingMessage = null
                    },
                    enabled = editedText.isNotBlank()
                ) {
                    Text(stringResource(R.string.chat_send))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    manualMemoryDraft?.let { initialText ->
        var memText by remember(initialText) { mutableStateOf(initialText) }
        var memCategory by remember(initialText) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { manualMemoryDraft = null },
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
                    onClick = {
                        viewModel.saveManualMemory(memText, memCategory)
                        manualMemoryDraft = null
                    },
                    enabled = memText.isNotBlank()
                ) {
                    Text(stringResource(R.string.action_approve))
                }
            },
            dismissButton = {
                TextButton(onClick = { manualMemoryDraft = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showAddTemplateDialog) {
        AddPromptTemplateDialog(
            onDismiss = { showAddTemplateDialog = false },
            onSave = { cmd, title, body ->
                viewModel.addPromptTemplate(cmd, title, body)
                showAddTemplateDialog = false
            }
        )
    }
}

@Composable
private fun SlashTemplatePopup(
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
                    color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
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
                                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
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
                                IconButton(
                                    onClick = { onDelete(tpl) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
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
private fun AddPromptTemplateDialog(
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
                    placeholder = { Text("/email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.slash_templates_name_label)) },
                    placeholder = { Text("Polish Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(stringResource(R.string.slash_templates_prompt_label)) },
                    placeholder = { Text("Rewrite the following email professionally:\n\n") },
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
private fun PendingAttachmentChip(
    attachment: MessageAttachment,
    onRemove: () -> Unit
) {
    val isPdf = attachment.mimeType.equals("application/pdf", ignoreCase = true) ||
        attachment.displayName.endsWith(".pdf", ignoreCase = true)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (attachment.type == AttachmentType.IMAGE && attachment.localPathOrUri.isNotBlank()) {
                AsyncImage(
                    model = File(attachment.localPathOrUri),
                    contentDescription = attachment.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Icon(
                    imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (isPdf) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = attachment.displayName,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 120.dp)
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.attachment_remove),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isUncensored: Boolean,
    isStreaming: Boolean,
    isSpeaking: Boolean,
    onEditUserMessage: () -> Unit,
    onRegenerate: () -> Unit,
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

    val telemetryLabel = remember(message.latencyMs, message.tokensPerSecond, message.tokenCount) {
        buildList {
            message.latencyMs?.takeIf { it > 0L }?.let { add("${it}ms") }
            message.tokensPerSecond?.takeIf { it > 0f }?.let { add(String.format(Locale.US, "%.1f tok/s", it)) }
            message.tokenCount?.takeIf { it > 0 }?.let { add("$it tok") }
        }.joinToString(" · ")
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        message.fallbackNotice?.let { fb ->
            Surface(
                shape = if (isUncensored) RoundedCornerShape(4.dp) else RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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

        if (!isUser && !message.reasoning.isNullOrBlank()) {
            Surface(
                shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(18.dp),
                color = if (isUncensored) DarkwebSurface.copy(alpha = 0.88f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = if (isUncensored) BorderStroke(1.dp, DarkwebBorder) else null,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clickable { reasoningExpanded = !reasoningExpanded }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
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
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isUncensored) DarkwebTextPrimary.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        if (!isUser && message.toolCalls.isNotEmpty()) {
            Surface(
                shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(16.dp),
                color = if (isUncensored) DarkwebSurface.copy(alpha = 0.88f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = if (isUncensored) BorderStroke(1.dp, DarkwebBorder) else null,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clickable { toolsExpanded = !toolsExpanded }
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.chat_tools_used, message.toolCalls.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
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

        Surface(
            shape = when {
                isUncensored -> RoundedCornerShape(4.dp)
                isUser -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 24.dp, bottomEnd = 6.dp)
                else -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 24.dp)
            },
            border = if (isUncensored) {
                BorderStroke(
                    width = 1.dp,
                    color = when {
                        message.isError -> MaterialTheme.colorScheme.error
                        isUser -> DarkwebCrimson
                        else -> DarkwebBorder
                    }
                )
            } else {
                null
            },
            color = when {
                message.isError -> MaterialTheme.colorScheme.errorContainer
                isUncensored && isUser -> DarkwebBlood.copy(alpha = 0.65f)
                isUncensored -> DarkwebSurface.copy(alpha = 0.90f)
                isUser -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            },
            modifier = Modifier.widthIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isUncensored) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isUser) "root@aivo:~$" else "${message.modelId?.substringBefore('+')?.lowercase()?.replace(" ", "-")?.ifBlank { "aivo-dark" } ?: "aivo-dark"}@aivo:~#",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isUser) DarkwebCrimsonBright else DarkwebCrimson
                            )
                            if (!isUser && telemetryLabel.isNotBlank()) {
                                Text(
                                    text = "[$telemetryLabel]",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = DarkwebTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (message.attachments.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        message.attachments.forEach { att ->
                            if (att.type == AttachmentType.IMAGE && att.localPathOrUri.isNotBlank()) {
                                AsyncImage(
                                    model = File(att.localPathOrUri),
                                    contentDescription = att.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(140.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            } else {
                                val isPdf = att.mimeType.equals("application/pdf", ignoreCase = true) ||
                                    att.displayName.endsWith(".pdf", ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = if (isPdf) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = att.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val textColor = when {
                    message.isError -> MaterialTheme.colorScheme.onErrorContainer
                    isUncensored -> Color.White
                    isUser -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }

                if (message.content.isNotEmpty()) {
                    if (isUser) {
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor
                        )
                    } else {
                        MarkdownText(
                            markdown = message.content,
                            textColor = textColor
                        )
                    }
                } else if (message.isStreaming) {
                    Text(
                        text = "…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (message.isStreaming && !isUser && telemetryLabel.isNotBlank() && !isUncensored) {
                    Text(
                        text = telemetryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (!message.isStreaming) {
                    val actionTint = if (isUncensored) {
                        Color.White
                    } else if (isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (!isUser && (!message.modelId.isNullOrBlank() || telemetryLabel.isNotBlank())) {
                            Text(
                                text = buildList {
                                    message.modelId?.takeIf { it.isNotBlank() }?.let { add(it) }
                                    if (telemetryLabel.isNotBlank()) add(telemetryLabel)
                                }.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUncensored) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (!isUser && message.branchTotal > 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                IconButton(
                                    onClick = { onSelectBranch(message.branchIndex - 1) },
                                    enabled = !isStreaming && message.branchIndex > 0,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronLeft,
                                        contentDescription = stringResource(R.string.branch_previous),
                                        tint = actionTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "${message.branchIndex + 1}/${message.branchTotal}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = actionTint
                                )
                                IconButton(
                                    onClick = { onSelectBranch(message.branchIndex + 1) },
                                    enabled = !isStreaming && message.branchIndex + 1 < message.branchTotal,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = stringResource(R.string.branch_next),
                                        tint = actionTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (!isUser && message.content.isNotBlank()) {
                            IconButton(
                                onClick = onToggleSpeak,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(
                                        if (isSpeaking) R.string.chat_stop_speaking else R.string.chat_speak
                                    ),
                                    tint = actionTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (message.content.isNotBlank()) {
                            IconButton(
                                onClick = onSaveAsMemory,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = stringResource(R.string.chat_save_as_memory),
                                    tint = actionTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { clipboard.setText(AnnotatedString(message.content)) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.action_copy),
                                tint = actionTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (isUser) {
                            IconButton(
                                onClick = onEditUserMessage,
                                enabled = !isStreaming,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.chat_edit_message),
                                    tint = actionTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onRegenerate,
                                enabled = !isStreaming,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.chat_regenerate),
                                    tint = actionTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (message.memoryProposals.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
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
            Spacer(modifier = Modifier.height(6.dp))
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

@Composable
private fun ToolCallItem(record: ToolCallRecord) {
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
private fun TermuxProposalCard(
    proposal: TermuxProposal,
    onRun: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier
            .widthIn(max = 680.dp)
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

            // Always show the FULL exact command in LTR monospace terminal styling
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
private fun MemoryProposalCard(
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
            .widthIn(max = 680.dp)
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

@Composable
private fun ChatModeToggleChip(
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
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = when {
        isUncensored && selected -> DarkwebCrimsonBright
        isUncensored -> DarkwebBorder
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }
    val contentColor = when {
        isUncensored && selected -> DarkwebCrimsonBright
        isUncensored -> DarkwebTextMuted
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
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

