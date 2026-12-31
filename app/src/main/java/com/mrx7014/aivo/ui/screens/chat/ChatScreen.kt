package com.mrx7014.aivo.ui.screens.chat

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.attachments.DocumentExtractors
import com.mrx7014.aivo.core.preferences.PromptTemplate
import com.mrx7014.aivo.core.voice.VoiceController
import com.mrx7014.aivo.core.voice.VoiceErrorType
import com.mrx7014.aivo.core.voice.VoiceListeningPhase
import com.mrx7014.aivo.domain.model.AttachmentType
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MemoryProposal
import com.mrx7014.aivo.domain.model.MessageAttachment
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.ProposalStatus
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SearchSource
import com.mrx7014.aivo.domain.model.SpaceErrorKind
import com.mrx7014.aivo.domain.model.TermuxProposal
import com.mrx7014.aivo.domain.model.ToolCallRecord
import com.mrx7014.aivo.tools.DuckDuckGoSearchProvider
import com.mrx7014.aivo.tools.NewsRssSearchProvider
import com.mrx7014.aivo.tools.WebSearchTool
import com.mrx7014.aivo.tools.WikipediaSearchProvider
import com.mrx7014.aivo.tools.TermuxCommandPolicy
import com.mrx7014.aivo.tools.TermuxLaunchResult
import com.mrx7014.aivo.ui.components.ActivityBottomSheet
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.GeminiSearchSuggestionsView
import com.mrx7014.aivo.ui.components.MarkdownText
import com.mrx7014.aivo.ui.components.ProviderEditorDialog
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import com.mrx7014.aivo.ui.components.VoiceListeningOverlay
import com.mrx7014.aivo.ui.screens.spaces.SpaceModeBadge
import com.mrx7014.aivo.ui.screens.spaces.SpacePerSpaceKeyDialog
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebSurfaceLow
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversationId: String?,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenModels: () -> Unit = {},
    onOpenSpaceWebView: (spaceId: String, conversationId: String) -> Unit = { _, _ -> },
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
    val appLocale = LocalLocale.current.platformLocale
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var inputText by remember { mutableStateOf("") }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var manualMemoryDraft by remember { mutableStateOf<String?>(null) }
    var providerMenuExpanded by remember { mutableStateOf(false) }
    var attachMenuExpanded by remember { mutableStateOf(false) }
    var showActivitySheet by remember { mutableStateOf(false) }
    var showAddTemplateDialog by remember { mutableStateOf(false) }
    var autoFollow by remember(conversationId, isGhostSession) { mutableStateOf(true) }
    var requestedNotificationPermission by remember { mutableStateOf(false) }
    var expandedActionMessageId by remember(conversationId, isGhostSession) { mutableStateOf<String?>(null) }
    var infoSheetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedSetupPreset by remember { mutableStateOf(ProviderPreset.OPENROUTER) }
    var quickSetupDialogPreset by remember { mutableStateOf<ProviderPreset?>(null) }
    var showSpaceKeyDialog by remember { mutableStateOf(false) }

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
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.attachImages(uris)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.attachFiles(uris)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startListening(
                voiceLanguageSetting = state.voiceLanguage,
                appLocale = appLocale,
                preferredEngineComponent = state.voiceEngineComponent
            )
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Background generation runs safely even if notifications are denied.
    }

    val requestNotificationsIfNeeded = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !requestedNotificationPermission) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestedNotificationPermission = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val termuxPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Intentional: never auto-run after permission grant; user taps "Run in Termux" explicitly.
    }

    val binaryErrorMsg = stringResource(R.string.attachment_binary_unsupported)
    val metadataOnlyTemplate = stringResource(R.string.attachment_metadata_only_notice)
    val fileTooLargeMsg = stringResource(R.string.attachment_too_large)
    val readErrorMsg = stringResource(R.string.attachment_read_error)
    val memorySavedMsg = stringResource(R.string.memory_saved_toast)
    val voiceUnavailableMsg = stringResource(R.string.voice_unavailable)
    val voicePermissionMsg = stringResource(R.string.voice_permission_needed)
    val voiceNoMatchMsg = stringResource(R.string.voice_error_no_match)
    val voiceAudioErrMsg = stringResource(R.string.voice_error_audio)
    val voiceNetworkErrMsg = stringResource(R.string.voice_error_network)
    val voiceServerErrMsg = stringResource(R.string.voice_error_server)
    val voiceBusyErrMsg = stringResource(R.string.voice_error_busy)
    val voiceUnknownErrMsg = stringResource(R.string.voice_error_unknown)
    val ttsInitFailedMsg = stringResource(R.string.tts_error_init_failed)
    val ttsSpeakFailedMsg = stringResource(R.string.tts_error_speak_failed)
    val ttsSettingsUnavailableMsg = stringResource(R.string.tts_settings_unavailable)
    val termuxMissingMsg = stringResource(R.string.termux_not_installed_toast)
    val termuxPermMsg = stringResource(R.string.termux_permission_needed)
    val termuxHintMsg = stringResource(R.string.termux_external_apps_hint)

    val voiceErrorText = when (voiceState.errorType) {
        VoiceErrorType.SPEECH_UNAVAILABLE -> voiceUnavailableMsg
        VoiceErrorType.PERMISSION_REQUIRED -> voicePermissionMsg
        VoiceErrorType.NO_MATCH -> voiceNoMatchMsg
        VoiceErrorType.AUDIO_ERROR -> voiceAudioErrMsg
        VoiceErrorType.NETWORK_ERROR -> voiceNetworkErrMsg
        VoiceErrorType.SERVER_ERROR -> voiceServerErrMsg
        VoiceErrorType.RECOGNIZER_BUSY -> voiceBusyErrMsg
        VoiceErrorType.TTS_INIT_FAILED -> ttsInitFailedMsg
        VoiceErrorType.TTS_SPEAK_FAILED -> ttsSpeakFailedMsg
        VoiceErrorType.UNKNOWN -> voiceUnknownErrMsg
        VoiceErrorType.TTS_ARABIC_VOICE_MISSING,
        VoiceErrorType.TTS_LANGUAGE_MISSING,
        null -> null
    }

    LaunchedEffect(state.notice, state.customNoticeText) {
        val notice = state.notice ?: return@LaunchedEffect
        val text = when (notice) {
            ChatNotice.ATTACHMENT_BINARY_UNSUPPORTED -> binaryErrorMsg
            ChatNotice.ATTACHMENT_METADATA_ONLY -> String.format(
                metadataOnlyTemplate,
                state.customNoticeText.orEmpty().ifBlank { "file" }
            )
            ChatNotice.ATTACHMENT_TOO_LARGE -> fileTooLargeMsg
            ChatNotice.ATTACHMENT_READ_ERROR -> readErrorMsg
            ChatNotice.MEMORY_SAVED -> memorySavedMsg
            ChatNotice.TERMUX_NOT_INSTALLED -> termuxMissingMsg
            ChatNotice.TERMUX_PERMISSION_REQUIRED -> termuxPermMsg
            ChatNotice.TERMUX_EXTERNAL_APPS_HINT -> state.customNoticeText?.let { "$it — $termuxHintMsg" } ?: termuxHintMsg
        }
        snackbarHostState.showSnackbar(text)
        viewModel.consumeNotice()
    }

    LaunchedEffect(voiceState.errorType, voiceState.phase) {
        val err = voiceState.errorType ?: return@LaunchedEffect
        // STT errors render inside VoiceListeningOverlay; missing TTS renders in the install banner.
        if (voiceState.phase == VoiceListeningPhase.ERROR) return@LaunchedEffect
        if (err == VoiceErrorType.TTS_ARABIC_VOICE_MISSING || err == VoiceErrorType.TTS_LANGUAGE_MISSING) {
            return@LaunchedEffect
        }
        val msg = voiceErrorText ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        voiceController.clearError()
    }

    LaunchedEffect(state.autoSpeakCandidate?.id) {
        val candidate = state.autoSpeakCandidate ?: return@LaunchedEffect
        if (state.autoSpeakReplies) {
            voiceController.speak(candidate.id, candidate.content)
        }
        viewModel.consumeAutoSpeakCandidate()
    }

    // 1.1 Smart streaming scroll: pause auto-follow immediately on any user drag
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                autoFollow = false
            }
        }
    }

    // Resume auto-follow automatically once the user manually scrolls back to the bottom
    val canScrollDown by remember {
        derivedStateOf { listState.canScrollForward }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress to listState.canScrollForward }
            .collect { (scrolling, hasMoreBelow) ->
                if (!scrolling && !hasMoreBelow) {
                    autoFollow = true
                }
            }
    }

    // Keep the END (bottom edge) of the latest/streaming message visible only while autoFollow is active
    val lastMsg = state.messages.lastOrNull()
    LaunchedEffect(
        state.messages.size,
        lastMsg?.id,
        lastMsg?.content?.length,
        lastMsg?.reasoning?.length,
        autoFollow
    ) {
        if (autoFollow && state.messages.isNotEmpty() && !listState.isScrollInProgress) {
            listState.scrollToBottomOfLastItem()
        }
    }

    val hasPendingImage = state.pendingAttachments.any { it.type == AttachmentType.IMAGE }
    val isUncensored = state.uncensoredMode || LocalUncensoredMode.current
    val activeSpace = if (isUncensored) null else state.activeSpace
    val canSend = state.providers.isNotEmpty() || activeSpace != null || isUncensored
    val canOpenPicker = state.providers.isNotEmpty() || state.openAiSpaces.isNotEmpty()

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
                                modifier = Modifier.clickable(enabled = canOpenPicker) {
                                    providerMenuExpanded = true
                                }
                            ) {
                                if (activeSpace != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.ic_brand_huggingface),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = activeSpace.name,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                textDirection = TextDirection.Content
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SpaceModeBadge(mode = activeSpace.effectiveMode)
                                        Text(
                                            text = stringResource(R.string.spaces_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (canOpenPicker) {
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = stringResource(R.string.chat_switch_model_cd),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = if (state.isGhostMode) {
                                            stringResource(R.string.ghost_mode_title)
                                        } else {
                                            state.conversation?.title ?: stringResource(R.string.app_name)
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val shortModelName = remember(state.selectedModelId, state.selectedProvider?.name) {
                                        when {
                                            state.selectedModelId.isNotBlank() -> FriendlyModelName.format(state.selectedModelId)
                                            state.selectedProvider != null -> state.selectedProvider?.name.orEmpty()
                                            else -> ""
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = shortModelName.ifBlank { stringResource(R.string.chat_no_provider_title) },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (canOpenPicker) {
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = stringResource(R.string.chat_switch_model_cd),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                DropdownMenu(
                                    expanded = providerMenuExpanded,
                                    onDismissRequest = { providerMenuExpanded = false }
                                ) {
                                    state.providers.forEach { provider ->
                                        val modelId = provider.defaultModel.ifBlank { provider.preset.suggestedDefaultModel }
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                ProviderLogoBadge(preset = provider.preset, size = 22.dp)
                                            },
                                            text = {
                                                Column {
                                                    Text(provider.name, style = MaterialTheme.typography.labelLarge)
                                                    Text(
                                                        FriendlyModelName.format(modelId),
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
                                                    modelId
                                                )
                                            }
                                        )
                                    }
                                    if (state.openAiSpaces.isNotEmpty()) {
                                        if (state.providers.isNotEmpty()) {
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        }
                                        Text(
                                            text = stringResource(R.string.spaces_group_header),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                        )
                                        state.openAiSpaces.forEach { space ->
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Image(
                                                        painter = painterResource(R.drawable.ic_brand_huggingface),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                },
                                                text = {
                                                    Column {
                                                        Text(
                                                            text = space.name,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = space.openaiModelId?.takeIf { it.isNotBlank() } ?: space.repoId,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    providerMenuExpanded = false
                                                    viewModel.selectOpenAiSpace(space, onConversationCreated)
                                                }
                                            )
                                        }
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
                        // 3.6 Labelled Private / Ghost mode control replacing unclear crossed-eye icon
                        Surface(
                            onClick = viewModel::toggleGhostMode,
                            shape = RoundedCornerShape(if (isUncensored) 8.dp else 99.dp),
                            color = when {
                                state.isGhostMode && isUncensored -> DarkwebBlood
                                state.isGhostMode -> MaterialTheme.colorScheme.tertiaryContainer
                                isUncensored -> DarkwebSurfaceLow
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = when {
                                state.isGhostMode && isUncensored -> DarkwebCrimsonBright
                                state.isGhostMode -> MaterialTheme.colorScheme.onTertiaryContainer
                                isUncensored -> DarkwebTextMuted
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    state.isGhostMode && isUncensored -> DarkwebCrimson
                                    state.isGhostMode -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                                    isUncensored -> DarkwebBorder
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = stringResource(R.string.ghost_mode_toggle),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (state.isGhostMode) R.string.ghost_mode_pill_active
                                        else R.string.ghost_mode_pill_label
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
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
                // 2.7 First-message privacy disclosure for native Hugging Face Space chats
                AnimatedVisibility(
                    visible = activeSpace != null && (!activeSpace.hasShownPrivacyNotice || state.messages.isEmpty())
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.spaces_privacy_banner),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                // 2.1 / 2.5 Space runtime banners (incompatibility, auth token, sleeping/quota, expired Gradio session)
                val spaceFb = if (activeSpace != null) state.spaceFeedback else null
                AnimatedVisibility(visible = spaceFb != null) {
                    spaceFb?.let { fb ->
                        val isErrorBanner = fb.errorKind != SpaceErrorKind.NONE
                        Surface(
                            color = if (isErrorBanner) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = if (isErrorBanner) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    val bannerMsg = when {
                                        fb.errorKind == SpaceErrorKind.OPENAI_INCOMPATIBLE ->
                                            stringResource(R.string.spaces_openai_incompatible_banner)
                                        fb.sessionExpiredNotice != null && !isErrorBanner ->
                                            stringResource(R.string.spaces_session_expired_banner)
                                        fb.message.isNotBlank() -> fb.message
                                        else -> stringResource(R.string.spaces_webview_error)
                                    }
                                    Text(
                                        text = bannerMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isErrorBanner) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = viewModel::dismissSpaceFeedback,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.action_dismiss),
                                            tint = if (isErrorBanner) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (isErrorBanner) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (fb.errorKind == SpaceErrorKind.AUTH_REQUIRED) {
                                            FilledTonalButton(onClick = { showSpaceKeyDialog = true }) {
                                                Text(stringResource(R.string.spaces_add_token_action))
                                            }
                                        }
                                        if (fb.errorKind == SpaceErrorKind.OPENAI_INCOMPATIBLE) {
                                            FilledTonalButton(
                                                onClick = { viewModel.switchActiveSpaceToWebView(onOpenSpaceWebView) }
                                            ) {
                                                Text(stringResource(R.string.spaces_switch_to_webview))
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.redetectActiveSpaceMode(onOpenSpaceWebView) }
                                            ) {
                                                Text(stringResource(R.string.spaces_action_redetect))
                                            }
                                        } else {
                                            FilledTonalButton(onClick = viewModel::retrySpaceLastTurn) {
                                                Text(stringResource(R.string.action_retry))
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.switchActiveSpaceToWebView(onOpenSpaceWebView) }
                                            ) {
                                                Text(stringResource(R.string.spaces_switch_to_webview))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // Task 4: Explicit Gemini Grounding failure banner — NEVER switches silently to WebView
                val geminiErr = if (!isUncensored) state.geminiGroundingFailure else null
                AnimatedVisibility(visible = geminiErr != null) {
                    geminiErr?.let { err ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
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
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.gemini_grounding_failed_title),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        if (err.message.isNotBlank()) {
                                            Text(
                                                text = err.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = viewModel::dismissGeminiGroundingFailure,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.action_dismiss),
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                FilledTonalButton(
                                    onClick = viewModel::retryWithWebViewSearch,
                                    enabled = !state.isStreaming
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.gemini_grounding_retry_webview))
                                }
                            }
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

                    // 1.2 Reading aloud indicator with prominent Stop button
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
                                TextButton(onClick = voiceController::stopSpeaking) {
                                    Text(stringResource(R.string.chat_stop))
                                }
                            }
                        }
                    }

                    // 1.2 Missing TTS voice data prompt (e.g. Arabic TTS not installed)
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
                                    IconButton(
                                        onClick = voiceController::clearError
                                    ) {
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
                                    FilledTonalButton(
                                        onClick = {
                                            val launched = runCatching {
                                                context.startActivity(VoiceController.openInstallTtsDataIntent())
                                                true
                                            }.getOrElse {
                                                runCatching {
                                                    context.startActivity(VoiceController.openTtsSettingsIntent())
                                                    true
                                                }.getOrDefault(false)
                                            }
                                            if (!launched) {
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(ttsSettingsUnavailableMsg)
                                                }
                                            }
                                            voiceController.clearError()
                                        }
                                    ) {
                                        Text(stringResource(R.string.tts_install_voice_btn))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val launched = runCatching {
                                                context.startActivity(VoiceController.openTtsSettingsIntent())
                                                true
                                            }.getOrDefault(false)
                                            if (!launched) {
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(ttsSettingsUnavailableMsg)
                                                }
                                            }
                                            voiceController.clearError()
                                        }
                                    ) {
                                        Text(stringResource(R.string.tts_open_settings_btn))
                                    }
                                }
                            }
                        }
                    }

                    // 2.6 Modern RMS-driven voice overlay with Listening, Processing, and Error states
                    VoiceListeningOverlay(
                        voiceState = voiceState,
                        errorMessage = voiceErrorText,
                        isUncensored = isUncensored,
                        onCancel = voiceController::cancelListening,
                        onDone = voiceController::finishListening,
                        onRetry = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                voiceController.startListening(
                                    voiceLanguageSetting = state.voiceLanguage,
                                    appLocale = appLocale,
                                    preferredEngineComponent = state.voiceEngineComponent
                                )
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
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
                                    onRemove = { viewModel.removePendingAttachment(att.id) }
                                )
                            }
                        }
                    }

                    // Task 4: Billing disclosure when Search is active on a direct Gemini API model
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
                                tint = MaterialTheme.colorScheme.primary,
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

                    // Unified composer for Normal & Uncensored modes:
                    // Send/Stop icon-only control anchored at bottom-end inside the text box,
                    // while Attach, Mic, Search, and Thinking stay in the action row below.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val sendEnabled = (inputText.isNotBlank() || state.pendingAttachments.isNotEmpty()) && canSend
                        InlineSendStopInputBox(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = stringResource(
                                if (isUncensored) R.string.chat_darkweb_placeholder
                                else R.string.chat_input_placeholder_slash
                            ),
                            isUncensored = isUncensored,
                            isStreaming = state.isStreaming,
                            sendEnabled = sendEnabled,
                            onSend = {
                                val msg = inputText
                                inputText = ""
                                voiceController.cancelListening()
                                autoFollow = true
                                requestNotificationsIfNeeded()
                                viewModel.sendMessage(
                                    text = msg,
                                    onConversationCreated = onConversationCreated
                                )
                                coroutineScope.launch { listState.scrollToBottomOfLastItem() }
                            },
                            onStop = viewModel::stopStreaming
                        )

                        val showAttachControl = activeSpace == null || activeSpace.supportsAttachments
                        val showSearchControl = activeSpace == null || activeSpace.supportsSearch
                        val showThinkingControl = activeSpace == null || activeSpace.supportsThinking

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showAttachControl) {
                                Box {
                                    if (isUncensored) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = DarkwebSurfaceLow,
                                            border = BorderStroke(1.dp, DarkwebBorder),
                                            modifier = Modifier.size(48.dp)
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
                                    } else {
                                        IconButton(
                                            onClick = { attachMenuExpanded = true },
                                            enabled = !state.isStreaming && canSend,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AttachFile,
                                                contentDescription = stringResource(R.string.chat_attach_file),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = attachMenuExpanded,
                                        onDismissRequest = { attachMenuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.chat_attach_photos)) },
                                            leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                            onClick = {
                                                attachMenuExpanded = false
                                                imagePickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.chat_attach_files)) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.InsertDriveFile, contentDescription = null) },
                                            onClick = {
                                                attachMenuExpanded = false
                                                filePickerLauncher.launch(arrayOf("*/*"))
                                            }
                                        )
                                    }
                                }
                            }

                            val onMicClick: () -> Unit = {
                                if (voiceState.isListening) {
                                    voiceController.finishListening()
                                } else if (!voiceState.isProcessing) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        voiceController.startListening(
                                            voiceLanguageSetting = state.voiceLanguage,
                                            appLocale = appLocale,
                                            preferredEngineComponent = state.voiceEngineComponent
                                        )
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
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

                            if (showSearchControl) {
                                ChatModeToggleChip(
                                    icon = Icons.Rounded.Public,
                                    label = stringResource(R.string.chat_toggle_search),
                                    selected = state.chatWebSearchEnabled,
                                    isUncensored = isUncensored,
                                    enabled = !state.isStreaming,
                                    onClick = viewModel::toggleChatWebSearch
                                )
                            }

                            if (showThinkingControl) {
                                ChatModeToggleChip(
                                    icon = Icons.Rounded.Psychology,
                                    label = stringResource(R.string.chat_toggle_thinking),
                                    selected = state.chatThinkingEnabled,
                                    isUncensored = isUncensored,
                                    enabled = !state.isStreaming,
                                    onClick = viewModel::toggleChatThinking
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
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
                                        onClick = { selectedSetupPreset = preset },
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
                                onClick = { quickSetupDialogPreset = selectedSetupPreset },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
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

                    // 3.4 Tappable example prompts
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
                                        voiceController.cancelListening()
                                        autoFollow = true
                                        requestNotificationsIfNeeded()
                                        viewModel.sendMessage(
                                            text = prompt,
                                            onConversationCreated = onConversationCreated
                                        )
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
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.messages, key = { it.id }) { msg ->
                        val isLastReply = msg.id == lastAssistantId
                        val actionsVisible = isLastReply || expandedActionMessageId == msg.id
                        ChatMessageBubble(
                            message = msg,
                            isUncensored = isUncensored,
                            isStreaming = state.isStreaming,
                            isSpeaking = voiceState.speakingMessageId == msg.id,
                            actionsExpanded = actionsVisible,
                            onToggleActions = {
                                if (!isLastReply && !msg.isStreaming) {
                                    expandedActionMessageId = if (expandedActionMessageId == msg.id) null else msg.id
                                }
                            },
                            onShowInfo = { infoSheetMessage = msg },
                            onEditUserMessage = { editingMessage = msg },
                            onRegenerate = { viewModel.regenerateMessage(msg) },
                            onRetryInterrupted = {
                                autoFollow = true
                                requestNotificationsIfNeeded()
                                viewModel.retryInterruptedMessage(msg)
                            },
                            onSelectBranch = { targetIdx -> viewModel.selectMessageBranch(msg, targetIdx) },
                            onToggleSpeak = {
                                if (voiceState.speakingMessageId == msg.id) {
                                    voiceController.stopSpeaking()
                                } else {
                                    voiceController.speak(msg.id, msg.content)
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

                // 1.1 Floating "Jump to latest" pill whenever auto-follow is paused away from bottom
                AnimatedVisibility(
                    visible = !autoFollow && canScrollDown,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                ) {
                    Surface(
                        onClick = {
                            autoFollow = true
                            coroutineScope.launch { listState.scrollToBottomOfLastItem() }
                        },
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

    if (showActivitySheet) {
        ActivityBottomSheet(
            events = activityEvents,
            onCopyLog = viewModel::formatSanitizedActivityLog,
            onClear = viewModel::clearActivityLog,
            onDismiss = { showActivitySheet = false }
        )
    }

    // 3.3 Message info sheet (model ID, provider, latency, tok/s, tokens)
    infoSheetMessage?.let { msg ->
        MessageInfoBottomSheet(
            message = msg,
            isUncensored = isUncensored,
            onDismiss = { infoSheetMessage = null }
        )
    }

    // 3.4 In-place provider quick setup dialog directly from empty chat
    quickSetupDialogPreset?.let { preset ->
        ProviderEditorDialog(
            initial = null,
            initialPreset = preset,
            defaultPriority = state.providers.size,
            quickSetupModelId = preset.suggestedDefaultModel,
            quickSetupModelName = FriendlyModelName.format(preset.suggestedDefaultModel),
            onDismiss = { quickSetupDialogPreset = null },
            onTest = { testPreset, rawUrl, modelId, apiKeyInput, _, customName, cb ->
                viewModel.testProviderConnection(
                    preset = testPreset,
                    rawUrl = rawUrl,
                    modelId = modelId,
                    apiKeyInput = apiKeyInput,
                    customName = customName,
                    onResult = cb
                )
            },
            onSave = { name, savedPreset, baseUrl, newKey, defaultModel, fallbackEnabled, priority ->
                quickSetupDialogPreset = null
                viewModel.saveQuickProvider(
                    name = name,
                    preset = savedPreset,
                    baseUrl = baseUrl,
                    newApiKey = newKey,
                    defaultModel = defaultModel,
                    fallbackEnabled = fallbackEnabled,
                    priority = priority
                )
            }
        )
    }

    if (showSpaceKeyDialog && activeSpace != null) {
        SpacePerSpaceKeyDialog(
            spaceName = activeSpace.name,
            hasExistingKey = activeSpace.hasApiKey,
            onDismiss = { showSpaceKeyDialog = false },
            onSave = { token ->
                viewModel.savePerSpaceToken(activeSpace.id, token)
                showSpaceKeyDialog = false
            }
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

private fun attachmentIconFor(attachment: MessageAttachment): ImageVector {
    val name = attachment.displayName.lowercase(Locale.ROOT)
    val mime = attachment.mimeType.lowercase(Locale.ROOT)
    return when {
        mime == "application/pdf" || name.endsWith(".pdf") -> Icons.Rounded.PictureAsPdf
        mime.startsWith("audio/") || name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".m4a") || name.endsWith(".ogg") -> Icons.Rounded.AudioFile
        mime.startsWith("video/") || name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".webm") || name.endsWith(".mov") -> Icons.Rounded.VideoFile
        mime.contains("zip") || mime.contains("android.package-archive") || name.endsWith(".zip") || name.endsWith(".apk") || name.endsWith(".jar") -> Icons.Rounded.FolderZip
        name.endsWith(".kt") || name.endsWith(".java") || name.endsWith(".py") || name.endsWith(".js") || name.endsWith(".ts") ||
            name.endsWith(".json") || name.endsWith(".xml") || name.endsWith(".html") || name.endsWith(".css") || name.endsWith(".sh") ||
            name.endsWith(".c") || name.endsWith(".cpp") || name.endsWith(".rs") || name.endsWith(".go") || name.endsWith(".sql") -> Icons.Rounded.Code
        mime.startsWith("text/") || name.endsWith(".docx") || name.endsWith(".xlsx") || name.endsWith(".pptx") || name.endsWith(".md") -> Icons.Rounded.Description
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile
    }
}

@Composable
private fun PendingAttachmentChip(
    attachment: MessageAttachment,
    onRemove: () -> Unit
) {
    val isPdf = attachment.mimeType.equals("application/pdf", ignoreCase = true) ||
        attachment.displayName.endsWith(".pdf", ignoreCase = true)
    val formattedSize = remember(attachment.sizeBytes) {
        DocumentExtractors.formatFileSize(attachment.sizeBytes)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    imageVector = attachmentIconFor(attachment),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = when {
                        isPdf -> MaterialTheme.colorScheme.error
                        attachment.isMetadataOnly -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            }
            Column(modifier = Modifier.widthIn(max = 156.dp)) {
                Text(
                    text = attachment.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildList {
                    if (formattedSize.isNotBlank()) add(formattedSize)
                    if (attachment.isMetadataOnly) add(stringResource(R.string.attachment_metadata_only_tag))
                }.joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (attachment.isMetadataOnly) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.attachment_remove),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubble(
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

    val bubbleShape = when {
        isUncensored -> RoundedCornerShape(6.dp)
        isUser -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
        else -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        message.fallbackNotice?.let { fb ->
            Surface(
                shape = if (isUncensored) RoundedCornerShape(4.dp) else RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.padding(bottom = 8.dp)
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
                shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(16.dp),
                color = if (isUncensored) DarkwebSurface.copy(alpha = 0.88f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = if (isUncensored) BorderStroke(1.dp, DarkwebBorder) else null,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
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

        if (!isUser && message.toolCalls.isNotEmpty()) {
            Surface(
                shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(16.dp),
                color = if (isUncensored) DarkwebSurface.copy(alpha = 0.88f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = if (isUncensored) BorderStroke(1.dp, DarkwebBorder) else null,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clickable { toolsExpanded = !toolsExpanded }
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                modifier = Modifier.size(16.dp),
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
            shape = bubbleShape,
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
            modifier = Modifier
                .widthIn(max = 680.dp)
                .clip(bubbleShape)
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
                            text = if (isUser) "root@aivo:~$" else "${message.modelId?.substringBefore('+')?.lowercase()?.replace(" ", "-")?.ifBlank { "aivo-dark" } ?: "aivo-dark"}@aivo:~#",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isUser) DarkwebCrimsonBright else DarkwebCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                                val formattedSize = remember(att.sizeBytes) {
                                    DocumentExtractors.formatFileSize(att.sizeBytes)
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = attachmentIconFor(att),
                                            contentDescription = null,
                                            tint = when {
                                                isPdf -> MaterialTheme.colorScheme.error
                                                att.isMetadataOnly -> MaterialTheme.colorScheme.tertiary
                                                else -> MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.widthIn(max = 200.dp)) {
                                            Text(
                                                text = att.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = buildList {
                                                if (formattedSize.isNotBlank()) add(formattedSize)
                                                if (att.isMetadataOnly) add(stringResource(R.string.attachment_metadata_only_tag))
                                            }.joinToString(" · ")
                                            if (meta.isNotBlank()) {
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (att.isMetadataOnly) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                            style = MaterialTheme.typography.bodyLarge.copy(
                                textDirection = TextDirection.Content
                            ),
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

                if (!isUser && message.isInterrupted && !message.isStreaming) {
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

        // 3.3 Show message actions for the last reply, and on tap/long-press for earlier messages
        val showActionBar = !message.isStreaming && (actionsExpanded || (!isUser && message.branchTotal > 1))
        AnimatedVisibility(visible = showActionBar) {
            val actionTint = if (isUncensored) {
                Color.White.copy(alpha = 0.88f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            FlowRow(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalArrangement = Arrangement.Center
            ) {
                if (!isUser && message.branchTotal > 1) {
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
            Spacer(modifier = Modifier.height(6.dp))
            SearchSourcesStrip(
                sources = message.searchSources,
                isUncensored = isUncensored
            )
        }

        if (!isUser && !message.geminiSearchSuggestionsHtml.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            val isDarkSurface = isUncensored || MaterialTheme.colorScheme.background.luminance() < 0.5f
            GeminiSearchSuggestionsView(
                renderedContent = message.geminiSearchSuggestionsHtml,
                isDarkTheme = isDarkSurface,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
            )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageInfoBottomSheet(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchSourcesStrip(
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
            .widthIn(max = 680.dp)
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

/**
 * Text input box with an icon-only Send/Stop button embedded at the bottom end.
 *
 * Uses a bottom-aligned Row inside the bordered field container so multiline text can never
 * flow behind the 48dp control at any font scale and mirrors natively in RTL layouts.
 */
@Composable
private fun InlineSendStopInputBox(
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
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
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
        isFocused -> MaterialTheme.colorScheme.primary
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
                    onClick = { if (isStreaming) onStop() else onSend() },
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

/**
 * Scrolls to the very bottom edge of the last list item rather than its top,
 * so long streaming replies always keep their newest lines visible.
 */
private suspend fun LazyListState.scrollToBottomOfLastItem() {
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

