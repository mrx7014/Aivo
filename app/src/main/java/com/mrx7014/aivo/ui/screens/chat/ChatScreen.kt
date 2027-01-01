package com.mrx7014.aivo.ui.screens.chat

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.voice.VoiceController
import com.mrx7014.aivo.core.voice.VoiceErrorType
import com.mrx7014.aivo.core.voice.VoiceListeningPhase
import com.mrx7014.aivo.domain.model.AttachmentType
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.tools.TermuxCommandPolicy
import com.mrx7014.aivo.tools.TermuxLaunchResult
import com.mrx7014.aivo.ui.components.ActivityBottomSheet
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.ProviderEditorDialog
import com.mrx7014.aivo.ui.screens.spaces.SpacePerSpaceKeyDialog
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    conversationId: String?,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenModels: () -> Unit = {},
    onOpenVoiceMode: (() -> Unit)? = null,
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
    var showModelPickerSheet by remember { mutableStateOf(false) }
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
        VoiceController(
            context = context,
            onFinalTranscript = { transcript ->
                inputText = if (inputText.isBlank()) transcript else "$inputText $transcript"
            }
        )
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

    // Smart streaming scroll: pause auto-follow immediately on any user drag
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
    val canOpenModelPicker = !isUncensored && activeSpace == null && (state.providers.isNotEmpty() || state.openAiSpaces.isNotEmpty())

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

    val startVoiceListening: () -> Unit = {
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

    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ChatHeader(
                state = state,
                isUncensored = isUncensored,
                activeSpace = activeSpace,
                showBackButton = showBackButton,
                canOpenModelPicker = canOpenModelPicker,
                darkCursorVisible = darkCursorVisible,
                onBack = onBack,
                onOpenModelPicker = {
                    showModelPickerSheet = true
                    viewModel.refreshProviderCatalogsForPicker()
                },
                onToggleGhostMode = viewModel::toggleGhostMode,
                onOpenActivitySheet = { showActivitySheet = true },
                onOpenSettings = onOpenSettings,
                onDismissSpaceFeedback = viewModel::dismissSpaceFeedback,
                onShowSpaceKeyDialog = { showSpaceKeyDialog = true },
                onSwitchSpaceToWebView = { viewModel.switchActiveSpaceToWebView(onOpenSpaceWebView) },
                onRedetectSpaceMode = { viewModel.redetectActiveSpaceMode(onOpenSpaceWebView) },
                onRetrySpaceLastTurn = viewModel::retrySpaceLastTurn,
                onDismissGeminiGroundingFailure = viewModel::dismissGeminiGroundingFailure,
                onRetryWithWebViewSearch = viewModel::retryWithWebViewSearch
            )
        },
        bottomBar = {
            ChatComposer(
                state = state,
                voiceState = voiceState,
                voiceErrorText = voiceErrorText,
                inputText = inputText,
                onInputTextChange = { inputText = it },
                isUncensored = isUncensored,
                activeSpace = activeSpace,
                canSend = canSend,
                hasPendingImage = hasPendingImage,
                slashQuery = slashQuery,
                matchingTemplates = matchingTemplates,
                attachMenuExpanded = attachMenuExpanded,
                onAttachMenuExpandedChange = { attachMenuExpanded = it },
                onSelectTemplate = { tpl -> inputText = tpl.promptText },
                onDeleteTemplate = { tpl -> viewModel.deletePromptTemplate(tpl.id) },
                onAddCustomTemplate = { showAddTemplateDialog = true },
                onStopSpeaking = voiceController::stopSpeaking,
                onDismissVoiceError = voiceController::clearError,
                onInstallTtsVoice = {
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
                        coroutineScope.launch { snackbarHostState.showSnackbar(ttsSettingsUnavailableMsg) }
                    }
                    voiceController.clearError()
                },
                onOpenTtsSettings = {
                    val launched = runCatching {
                        context.startActivity(VoiceController.openTtsSettingsIntent())
                        true
                    }.getOrDefault(false)
                    if (!launched) {
                        coroutineScope.launch { snackbarHostState.showSnackbar(ttsSettingsUnavailableMsg) }
                    }
                    voiceController.clearError()
                },
                onCancelListening = voiceController::cancelListening,
                onFinishListening = voiceController::finishListening,
                onRetryListening = startVoiceListening,
                onRemoveAttachment = viewModel::removePendingAttachment,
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
                onStop = viewModel::stopStreaming,
                onPickPhotos = {
                    imagePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickFiles = { filePickerLauncher.launch(arrayOf("*/*")) },
                onMicClick = {
                    if (voiceState.isListening) {
                        voiceController.finishListening()
                    } else if (!voiceState.isProcessing) {
                        startVoiceListening()
                    }
                },
                onOpenVoiceMode = onOpenVoiceMode?.let { openVoice ->
                    {
                        voiceController.cancelListening()
                        voiceController.stopSpeaking()
                        openVoice()
                    }
                },
                onToggleSearch = viewModel::toggleChatWebSearch,
                onToggleThinking = viewModel::toggleChatThinking
            )
        }
    ) { innerPadding ->
        ChatMessageList(
            state = state,
            innerPadding = innerPadding,
            listState = listState,
            isUncensored = isUncensored,
            activeSpace = activeSpace,
            canSend = canSend,
            autoFollow = autoFollow,
            canScrollDown = canScrollDown,
            speakingMessageId = voiceState.speakingMessageId,
            expandedActionMessageId = expandedActionMessageId,
            selectedSetupPreset = selectedSetupPreset,
            onSelectSetupPreset = { selectedSetupPreset = it },
            onOpenQuickSetup = { quickSetupDialogPreset = it },
            onOpenModels = onOpenModels,
            onOpenSettings = onOpenSettings,
            onSendStarterPrompt = { prompt ->
                voiceController.cancelListening()
                autoFollow = true
                requestNotificationsIfNeeded()
                viewModel.sendMessage(
                    text = prompt,
                    onConversationCreated = onConversationCreated
                )
            },
            onToggleMessageActions = { msg, isLastReply ->
                if (!isLastReply && !msg.isStreaming) {
                    expandedActionMessageId = if (expandedActionMessageId == msg.id) null else msg.id
                }
            },
            onShowMessageInfo = { infoSheetMessage = it },
            onEditUserMessage = { editingMessage = it },
            onRegenerateMessage = viewModel::regenerateMessage,
            onRetryInterruptedMessage = { msg ->
                autoFollow = true
                requestNotificationsIfNeeded()
                viewModel.retryInterruptedMessage(msg)
            },
            onSelectBranch = viewModel::selectMessageBranch,
            onToggleSpeak = { msg ->
                if (voiceState.speakingMessageId == msg.id) {
                    voiceController.stopSpeaking()
                } else {
                    voiceController.speak(msg.id, msg.content)
                }
            },
            onSaveAsMemory = { msg -> manualMemoryDraft = msg.content.take(400) },
            onApproveMemoryProposal = viewModel::approveMemoryProposal,
            onDismissMemoryProposal = viewModel::dismissMemoryProposal,
            onRunTermuxProposal = { msg, proposal ->
                val launchResult = viewModel.runTermuxProposalOnUserTap(
                    conversationId = msg.conversationId,
                    messageId = msg.id,
                    proposal = proposal
                )
                if (launchResult == TermuxLaunchResult.PermissionRequired) {
                    termuxPermissionLauncher.launch(TermuxCommandPolicy.PERMISSION_RUN_COMMAND)
                }
            },
            onDismissTermuxProposal = viewModel::dismissTermuxProposal,
            onJumpToLatest = {
                autoFollow = true
                coroutineScope.launch { listState.scrollToBottomOfLastItem() }
            }
        )
    }

    if (showActivitySheet) {
        ActivityBottomSheet(
            events = activityEvents,
            onCopyLog = viewModel::formatSanitizedActivityLog,
            onClear = viewModel::clearActivityLog,
            onDismiss = { showActivitySheet = false }
        )
    }

    infoSheetMessage?.let { msg ->
        MessageInfoBottomSheet(
            message = msg,
            isUncensored = isUncensored,
            onDismiss = { infoSheetMessage = null }
        )
    }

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
        EditMessageDialog(
            message = msg,
            onDismiss = { editingMessage = null },
            onConfirm = { editedText ->
                viewModel.editUserMessageAndResend(msg, editedText)
                editingMessage = null
            }
        )
    }

    manualMemoryDraft?.let { initialText ->
        ManualMemoryDialog(
            initialText = initialText,
            onDismiss = { manualMemoryDraft = null },
            onSave = { content, category ->
                viewModel.saveManualMemory(content, category)
                manualMemoryDraft = null
            }
        )
    }

    if (showModelPickerSheet && canOpenModelPicker) {
        ChatModelPickerSheet(
            providers = state.providers,
            openAiSpaces = state.openAiSpaces,
            favoriteModels = state.favoriteModels,
            recentModels = state.recentModels,
            liveModelsByProviderId = state.liveModelsByProviderId,
            selectedProviderId = state.selectedProvider?.id,
            selectedModelId = state.selectedModelId,
            onSelectModel = { providerId, modelId ->
                showModelPickerSheet = false
                viewModel.selectProviderAndModel(providerId, modelId)
            },
            onSelectOpenAiSpace = { space ->
                showModelPickerSheet = false
                viewModel.selectOpenAiSpace(space, onConversationCreated)
            },
            onToggleFavorite = viewModel::toggleFavoriteModel,
            onBrowseAllModels = {
                showModelPickerSheet = false
                onOpenModels()
            },
            onDismiss = { showModelPickerSheet = false }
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
