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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.mrx7014.aivo.core.chat.ChatSearchMatcher
import com.mrx7014.aivo.core.preferences.ChatScrollPosition
import com.mrx7014.aivo.core.voice.VoiceController
import com.mrx7014.aivo.core.voice.VoiceErrorType
import com.mrx7014.aivo.core.voice.VoiceListeningPhase
import com.mrx7014.aivo.domain.model.AttachmentType
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SearchSource
import com.mrx7014.aivo.tools.TermuxCommandPolicy
import com.mrx7014.aivo.tools.TermuxLaunchResult
import com.mrx7014.aivo.ui.components.ActivityBottomSheet
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.ProviderEditorDialog
import com.mrx7014.aivo.ui.screens.personas.PersonasSheet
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
    onOpenSavedLibrary: () -> Unit = {},
    onOpenVoiceMode: (() -> Unit)? = null,
    onOpenSpaceWebView: (spaceId: String, conversationId: String) -> Unit = { _, _ -> },
    onConversationCreated: ((String) -> Unit)? = null,
    isGhostSession: Boolean = false,
    onGhostModeChanged: (isGhost: Boolean, restoredConversationId: String?) -> Unit = { _, _ -> },
    initialSharedText: String? = null,
    initialSharedUri: Uri? = null,
    initialSharedUris: List<Uri> = emptyList(),
    initialSharedMime: String? = null,
    onSharedContentConsumed: () -> Unit = {},
    viewModel: ChatViewModel = hiltViewModel()
) {
    LaunchedEffect(conversationId, isGhostSession) {
        viewModel.loadConversation(conversationId, ghostMode = isGhostSession)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activityEvents by viewModel.activityEvents.collectAsStateWithLifecycle()
    val usageSummary by viewModel.usageSummary.collectAsStateWithLifecycle()
    val selectedUsageRange by viewModel.selectedUsageRange.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appLocale = LocalLocale.current.platformLocale
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Synchronized per-chat draft text (restored on chat switch & Private toggle, zero cursor jump)
    var inputText by remember(state.activeDraftKey) { mutableStateOf(state.draftText) }
    var userEditedDraft by remember(state.activeDraftKey) { mutableStateOf(false) }
    LaunchedEffect(state.activeDraftKey, state.draftText) {
        if (!userEditedDraft && inputText != state.draftText) {
            inputText = state.draftText
        }
    }
    val updateInputDraft: (String) -> Unit = { updated ->
        userEditedDraft = true
        inputText = updated
        viewModel.updateDraftText(updated)
    }

    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var manualMemoryDraft by remember { mutableStateOf<String?>(null) }
    var showModelPickerSheet by remember { mutableStateOf(false) }
    var regenerateModelTargetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var attachMenuExpanded by remember { mutableStateOf(false) }
    var showActivitySheet by remember { mutableStateOf(false) }
    var showAddTemplateDialog by remember { mutableStateOf(false) }
    var showUsageOverlay by remember { mutableStateOf(false) }
    var showContextMeterSheet by remember { mutableStateOf(false) }
    var showPersonasSheet by remember { mutableStateOf(false) }
    var showAskThreeSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showPinnedMessagesSheet by remember { mutableStateOf(false) }
    var codeDiffState by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var pendingCodeSave by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingZipSave by remember { mutableStateOf<Pair<String, ByteArray>?>(null) }
    var sourcesSheetList by remember { mutableStateOf<List<SearchSource>?>(null) }
    var askAboutMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var searchActive by remember(state.activeDraftKey) { mutableStateOf(false) }
    var searchQuery by remember(state.activeDraftKey) { mutableStateOf("") }
    var searchMatchCursor by remember(state.activeDraftKey, searchQuery) { mutableIntStateOf(0) }
    var autoFollow by remember(state.activeDraftKey) {
        mutableStateOf(viewModel.getSavedScrollPosition(state.activeDraftKey)?.autoFollow ?: true)
    }
    var scrollRestoredForKey by remember(state.activeDraftKey) { mutableStateOf(false) }
    var requestedNotificationPermission by remember { mutableStateOf(false) }
    var expandedActionMessageId by remember(state.activeDraftKey) { mutableStateOf<String?>(null) }
    var infoSheetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedSetupPreset by remember { mutableStateOf(ProviderPreset.OPENROUTER) }
    var quickSetupDialogPreset by remember { mutableStateOf<ProviderPreset?>(null) }
    var showSpaceKeyDialog by remember { mutableStateOf(false) }
    var pendingVariableTemplate by remember { mutableStateOf<com.mrx7014.aivo.core.preferences.PromptTemplate?>(null) }
    var showGitHubSheet by remember { mutableStateOf(false) }
    var githubInitialUrl by remember { mutableStateOf("") }

    LaunchedEffect(
        state.conversation?.id,
        state.conversation?.folderId,
        state.conversation?.title,
        state.messages.size
    ) {
        if (!state.isGhostMode && !state.uncensoredMode && state.conversation?.folderId == null && state.messages.isNotEmpty()) {
            viewModel.evaluateFolderSuggestion()
        }
    }

    val searchHits = remember(state.messages, searchQuery, searchActive) {
        if (!searchActive || searchQuery.isBlank()) emptyList()
        else ChatSearchMatcher.findHits(state.messages, searchQuery)
    }
    val safeSearchIndex = if (searchHits.isEmpty()) 0 else searchMatchCursor.coerceIn(0, searchHits.lastIndex)
    val activeSearchHit = searchHits.getOrNull(safeSearchIndex)

    LaunchedEffect(activeSearchHit?.messageId, activeSearchHit?.messageIndex, searchActive) {
        val hit = activeSearchHit ?: return@LaunchedEffect
        if (searchActive && hit.messageIndex in state.messages.indices) {
            autoFollow = false
            listState.animateScrollToItem(hit.messageIndex)
        }
    }

    LaunchedEffect(initialSharedText, initialSharedUri, initialSharedUris) {
        val effectiveUris = initialSharedUris.ifEmpty { listOfNotNull(initialSharedUri) }
        if (!initialSharedText.isNullOrBlank() || effectiveUris.isNotEmpty()) {
            if (!initialSharedText.isNullOrBlank()) {
                val merged = if (inputText.isBlank()) initialSharedText else "$inputText\n$initialSharedText"
                updateInputDraft(merged)
            }
            if (effectiveUris.isNotEmpty()) {
                viewModel.attachSharedUris(effectiveUris, initialSharedMime)
            }
            onSharedContentConsumed()
        }
    }

    val voiceController = remember(context) {
        VoiceController(
            context = context,
            onFinalTranscript = { transcript ->
                val merged = if (inputText.isBlank()) transcript else "$inputText $transcript"
                updateInputDraft(merged)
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

    val ocrImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.runOnDeviceOcr(uri) { extracted ->
                val merged = if (inputText.isBlank()) extracted else "$inputText\n$extracted"
                updateInputDraft(merged)
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.attachFiles(uris)
    }

    val codeSaveSuccessTemplate = stringResource(R.string.code_save_success)
    val codeSaveFailedMsg = stringResource(R.string.code_save_failed)
    val offlinePendingMsg = stringResource(R.string.chat_offline_saved_pending)
    val ocrInsertedMsg = stringResource(R.string.ocr_inserted)
    val ocrEmptyMsg = stringResource(R.string.ocr_empty)
    val ocrFailedMsg = stringResource(R.string.ocr_failed)
    val folderMovedTemplate = stringResource(R.string.folder_moved_toast)

    val singleCodeSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val pending = pendingCodeSave
        pendingCodeSave = null
        if (uri != null && pending != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(pending.second.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    if (ok) String.format(codeSaveSuccessTemplate, pending.first) else codeSaveFailedMsg
                )
            }
        }
    }

    val zipCodeSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val pending = pendingZipSave
        pendingZipSave = null
        if (uri != null && pending != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pending.second) }
                true
            }.getOrDefault(false)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    if (ok) String.format(codeSaveSuccessTemplate, pending.first) else codeSaveFailedMsg
                )
            }
        }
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
    val bookmarkSavedMsg = stringResource(R.string.saved_library_saved_toast)
    val bookmarkRemovedMsg = stringResource(R.string.saved_library_removed_toast)
    val summaryFailedMsg = stringResource(R.string.context_meter_summary_failed)
    val continuedTitleTemplate = stringResource(R.string.context_meter_continued_title)
    val handoffPrefix = stringResource(R.string.context_meter_handoff_prefix)
    val personaSwitchedTemplate = stringResource(R.string.personas_switched_toast)
    val askThreeChosenTemplate = stringResource(R.string.ask_three_chosen_toast)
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
            ChatNotice.OFFLINE_SAVED_PENDING -> offlinePendingMsg
            ChatNotice.OCR_INSERTED -> ocrInsertedMsg
            ChatNotice.OCR_EMPTY -> ocrEmptyMsg
            ChatNotice.OCR_FAILED -> ocrFailedMsg
            ChatNotice.FOLDER_MOVED -> String.format(
                folderMovedTemplate,
                state.customNoticeText.orEmpty()
            )
            ChatNotice.MEMORY_SAVED -> memorySavedMsg
            ChatNotice.BOOKMARK_SAVED -> bookmarkSavedMsg
            ChatNotice.BOOKMARK_REMOVED -> bookmarkRemovedMsg
            ChatNotice.SUMMARY_FAILED -> summaryFailedMsg
            ChatNotice.PERSONA_SWITCHED -> String.format(
                personaSwitchedTemplate,
                state.customNoticeText.orEmpty().ifBlank { "Aivo" }
            )
            ChatNotice.ASK_THREE_CHOSEN -> String.format(
                askThreeChosenTemplate,
                state.customNoticeText.orEmpty()
            )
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

    // Restore saved scroll position when entering a conversation or returning from Private mode
    LaunchedEffect(state.activeDraftKey, state.messages.size) {
        if (!scrollRestoredForKey && state.messages.isNotEmpty()) {
            val saved = viewModel.getSavedScrollPosition(state.activeDraftKey)
            if (saved != null) {
                autoFollow = saved.autoFollow
                if (!saved.autoFollow) {
                    val safeIndex = saved.firstVisibleItemIndex
                        .coerceIn(0, (state.messages.size - 1).coerceAtLeast(0))
                    listState.scrollToItem(
                        index = safeIndex,
                        scrollOffset = saved.firstVisibleItemScrollOffset.coerceAtLeast(0)
                    )
                } else {
                    listState.scrollToBottomOfLastItem()
                }
            }
            scrollRestoredForKey = true
        }
    }

    // Track scroll position continuously per chat key once restored
    LaunchedEffect(state.activeDraftKey, scrollRestoredForKey) {
        if (!scrollRestoredForKey) return@LaunchedEffect
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                autoFollow
            )
        }.collect { (idx, offset, follow) ->
            if (state.messages.isNotEmpty()) {
                viewModel.saveScrollPosition(
                    state.activeDraftKey,
                    ChatScrollPosition(
                        firstVisibleItemIndex = idx,
                        firstVisibleItemScrollOffset = offset,
                        autoFollow = follow
                    )
                )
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
        autoFollow,
        scrollRestoredForKey
    ) {
        if (scrollRestoredForKey && autoFollow && state.messages.isNotEmpty() && !listState.isScrollInProgress) {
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

    val view = androidx.compose.ui.platform.LocalView.current
    val reduceMotion = com.mrx7014.aivo.ui.components.LocalReduceMotion.current

    // Item 29: Light haptic when an assistant reply completes (respects system haptic settings)
    var wasStreaming by remember(state.activeDraftKey) { mutableStateOf(false) }
    LaunchedEffect(state.isStreaming) {
        if (wasStreaming && !state.isStreaming) {
            val latest = state.messages.lastOrNull()
            if (latest != null && latest.role == com.mrx7014.aivo.domain.model.MessageRole.ASSISTANT && !latest.isError && latest.content.isNotBlank()) {
                com.mrx7014.aivo.ui.components.AivoHaptics.perform(
                    view,
                    com.mrx7014.aivo.ui.components.AivoHapticKind.REPLY_FINISHED
                )
            }
        }
        wasStreaming = state.isStreaming
    }

    val darkCursorVisible = if (isUncensored && !reduceMotion) {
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

    Box(modifier = Modifier.fillMaxSize()) {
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
                    isSimpleMode = state.isSimpleMode,
                    showOneTimeHint = com.mrx7014.aivo.ui.components.ScreenHintId.CHAT_BASICS !in state.dismissedHintIds &&
                        !isUncensored && state.providers.isNotEmpty(),
                    onDismissOneTimeHint = {
                        viewModel.dismissHint(com.mrx7014.aivo.ui.components.ScreenHintId.CHAT_BASICS)
                    },
                    darkCursorVisible = darkCursorVisible,
                    searchActive = searchActive,
                    searchQuery = searchQuery,
                    searchMatchIndex = safeSearchIndex,
                    searchMatchCount = searchHits.size,
                    onSearchQueryChange = { q ->
                        searchQuery = q
                        searchMatchCursor = 0
                    },
                    onSearchPrev = {
                        if (searchHits.isNotEmpty()) {
                            searchMatchCursor = (safeSearchIndex - 1 + searchHits.size) % searchHits.size
                        }
                    },
                    onSearchNext = {
                        if (searchHits.isNotEmpty()) {
                            searchMatchCursor = (safeSearchIndex + 1) % searchHits.size
                        }
                    },
                    onCloseSearch = {
                        searchActive = false
                        searchQuery = ""
                        searchMatchCursor = 0
                    },
                    onOpenSearch = {
                        searchActive = true
                    },
                    onOpenUsageOverlay = { showUsageOverlay = true },
                    onOpenContextMeter = { showContextMeterSheet = true },
                    onOpenSavedLibrary = onOpenSavedLibrary,
                    onOpenPersonas = { showPersonasSheet = true },
                    onOpenExportChat = { showExportSheet = true },
                    onJumpToPinnedMessage = { targetId ->
                        val idx = state.messages.indexOfFirst { it.id == targetId }
                        if (idx >= 0) {
                            autoFollow = false
                            coroutineScope.launch { listState.animateScrollToItem(idx) }
                        }
                    },
                    onOpenPinnedMessagesSheet = { showPinnedMessagesSheet = true },
                    onSendPendingOffline = {
                        autoFollow = true
                        requestNotificationsIfNeeded()
                        viewModel.sendPendingOfflineMessages()
                    },
                    onDismissOfflinePending = viewModel::dismissOfflinePendingBanner,
                    onApproveSuggestedFolder = viewModel::approveSuggestedFolder,
                    onDismissSuggestedFolder = viewModel::dismissSuggestedFolder,
                    onBack = onBack,
                    onOpenModelPicker = {
                        regenerateModelTargetMessage = null
                        showModelPickerSheet = true
                        viewModel.refreshProviderCatalogsForPicker()
                    },
                    onToggleGhostMode = {
                        if (state.messages.isNotEmpty()) {
                            viewModel.saveScrollPosition(
                                state.activeDraftKey,
                                ChatScrollPosition(
                                    firstVisibleItemIndex = listState.firstVisibleItemIndex,
                                    firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                                    autoFollow = autoFollow
                                )
                            )
                        }
                        val (nowGhost, restoredConvId) = viewModel.toggleGhostMode()
                        onGhostModeChanged(nowGhost, restoredConvId)
                    },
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
                    onInputTextChange = updateInputDraft,
                    isUncensored = isUncensored,
                    activeSpace = activeSpace,
                    canSend = canSend,
                    hasPendingImage = hasPendingImage,
                    isSimpleMode = state.isSimpleMode,
                    slashQuery = slashQuery,
                    matchingTemplates = matchingTemplates,
                    attachMenuExpanded = attachMenuExpanded,
                    onAttachMenuExpandedChange = { attachMenuExpanded = it },
                    onSelectTemplate = { tpl ->
                        if (com.mrx7014.aivo.core.templates.TemplateVariableParser.hasVariables(tpl.promptText)) {
                            pendingVariableTemplate = tpl
                        } else {
                            updateInputDraft(tpl.promptText)
                        }
                    },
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
                    onClearQuote = { viewModel.setQuotedText(null) },
                    onSend = {
                        val msg = inputText
                        inputText = ""
                        userEditedDraft = false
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
                    onPickOcrImage = {
                        ocrImagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onOpenGitHubFetch = { url ->
                        githubInitialUrl = url
                        viewModel.clearGitHubPreview()
                        showGitHubSheet = true
                    },
                    onOcrAttachment = { att ->
                        if (att.type == AttachmentType.IMAGE && att.localPathOrUri.isNotBlank()) {
                            val fileUri = Uri.fromFile(java.io.File(att.localPathOrUri))
                            viewModel.runOnDeviceOcr(fileUri) { extracted ->
                                val merged = if (inputText.isBlank()) extracted else "$inputText\n$extracted"
                                updateInputDraft(merged)
                            }
                        }
                    },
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
                    onToggleThinking = viewModel::toggleChatThinking,
                    onOpenAskThree = {
                        showAskThreeSheet = true
                        viewModel.refreshProviderCatalogsForPicker()
                    }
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
                canSwitchModel = canOpenModelPicker,
                autoFollow = autoFollow,
                canScrollDown = canScrollDown,
                speakingMessageId = voiceState.speakingMessageId,
                expandedActionMessageId = expandedActionMessageId,
                highlightQuery = if (searchActive) searchQuery else "",
                activeSearchMatchMessageId = if (searchActive) activeSearchHit?.messageId else null,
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
                onRegenerateMessage = { msg -> viewModel.regenerateMessage(msg) },
                onRegenerateWithAnotherModel = { msg ->
                    if (canOpenModelPicker) {
                        regenerateModelTargetMessage = msg
                        showModelPickerSheet = true
                        viewModel.refreshProviderCatalogsForPicker()
                    }
                },
                onRetryInterruptedMessage = { msg ->
                    autoFollow = true
                    requestNotificationsIfNeeded()
                    viewModel.retryInterruptedMessage(msg)
                },
                onContinueTruncatedMessage = { msg ->
                    autoFollow = true
                    requestNotificationsIfNeeded()
                    viewModel.continueTruncatedMessage(msg)
                },
                onToggleMessagePinned = viewModel::toggleMessagePinned,
                onOpenStudyMode = viewModel::generateStudyMode,
                onSaveCodeBlock = { lang, code ->
                    val suggested = com.mrx7014.aivo.core.export.CodeFileSaver.suggestFileName(lang, code)
                    pendingCodeSave = suggested to code
                    singleCodeSaveLauncher.launch(suggested)
                },
                onDiffCodeBlock = { targetMsg, lang, newCode ->
                    val priorBlocks = state.messages
                        .takeWhile { it.id != targetMsg.id }
                        .flatMap { prev ->
                            com.mrx7014.aivo.core.export.CodeFileSaver.extractCodeFiles(prev.content)
                        }
                    val previousMatch = priorBlocks.lastOrNull {
                        lang.isNotBlank() && it.language.equals(lang, ignoreCase = true)
                    } ?: priorBlocks.lastOrNull()
                    if (previousMatch != null) {
                        codeDiffState = Triple(lang.ifBlank { previousMatch.language }, previousMatch.content, newCode)
                    }
                },
                onSaveAllCodeZip = { targetMsg ->
                    val files = com.mrx7014.aivo.core.export.CodeFileSaver.extractCodeFiles(targetMsg.content)
                    if (files.isNotEmpty()) {
                        val zipBytes = com.mrx7014.aivo.core.export.CodeFileSaver.buildZipBytes(files)
                        val zipName = "aivo_code_${System.currentTimeMillis()}.zip"
                        pendingZipSave = zipName to zipBytes
                        zipCodeSaveLauncher.launch(zipName)
                    }
                },
                onTryAnotherModel = {
                    if (canOpenModelPicker) {
                        regenerateModelTargetMessage = null
                        showModelPickerSheet = true
                        viewModel.refreshProviderCatalogsForPicker()
                    }
                },
                onSelectBranch = viewModel::selectMessageBranch,
                onChooseContinueWithReply = viewModel::chooseThreeModelReply,
                onToggleSpeak = { msg ->
                    if (voiceState.speakingMessageId == msg.id) {
                        voiceController.stopSpeaking()
                    } else {
                        voiceController.speak(msg.id, msg.content)
                    }
                },
                onAskAbout = { msg -> askAboutMessage = msg },
                onToggleBookmark = viewModel::toggleReplyBookmark,
                onBookmarkCodeBlock = viewModel::bookmarkCodeBlock,
                onOpenSources = { sources -> sourcesSheetList = sources },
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

        if (!isUncensored && activeSpace == null) {
            ChatUsageTopOverlayCard(
                visible = showUsageOverlay,
                summary = usageSummary,
                selectedRange = selectedUsageRange,
                providers = state.providers,
                onSelectRange = viewModel::selectUsageRange,
                onSaveDailyLimit = viewModel::saveProviderDailyLimit,
                onResetUsage = viewModel::resetUsageCounters,
                onDismiss = { showUsageOverlay = false }
            )
        }
    }

    if (showPersonasSheet && !isUncensored) {
        PersonasSheet(
            personas = state.personas,
            activePersonaId = state.selectedPersona?.id,
            providers = state.providers,
            onSelectPersona = { persona ->
                viewModel.selectPersona(persona)
                showPersonasSheet = false
            },
            onSavePersona = viewModel::savePersona,
            onDeletePersona = viewModel::deletePersona,
            onDismiss = { showPersonasSheet = false }
        )
    }

    if (showAskThreeSheet && !isUncensored && activeSpace == null) {
        AskThreeModelsSheet(
            providers = state.providers,
            favoriteModels = state.favoriteModels,
            recentModels = state.recentModels,
            liveModelsByProviderId = state.liveModelsByProviderId,
            initialPrompt = inputText,
            selectedProviderId = state.selectedProvider?.id,
            selectedModelId = state.selectedModelId,
            onToggleFavorite = viewModel::toggleFavoriteModel,
            onOpenModels = {
                showAskThreeSheet = false
                onOpenModels()
            },
            onSubmit = { promptText, choices ->
                showAskThreeSheet = false
                inputText = ""
                userEditedDraft = false
                autoFollow = true
                requestNotificationsIfNeeded()
                viewModel.askThreeModels(
                    prompt = promptText,
                    choices = choices,
                    onConversationCreated = onConversationCreated
                )
            },
            onDismiss = { showAskThreeSheet = false }
        )
    }

    if (showExportSheet && !isUncensored && !state.isGhostMode) {
        ChatExportSheet(
            chatTitle = state.conversation?.title ?: stringResource(R.string.app_name),
            modelLabel = state.selectedModelId.takeIf { it.isNotBlank() }?.let { FriendlyModelName.format(it) },
            messages = state.messages,
            onDismiss = { showExportSheet = false }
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

    sourcesSheetList?.let { sources ->
        SourcesBottomSheet(
            sources = sources,
            isUncensored = isUncensored,
            onDismiss = { sourcesSheetList = null }
        )
    }

    askAboutMessage?.let { msg ->
        AskAboutReplySheet(
            replyContent = msg.content,
            onQuoteSelected = { excerpt ->
                viewModel.setQuotedText(excerpt)
                askAboutMessage = null
            },
            onDismiss = { askAboutMessage = null }
        )
    }

    if (showContextMeterSheet) {
        ContextMeterBottomSheet(
            estimate = state.contextEstimate,
            canSummarize = !state.isGhostMode && !isUncensored && activeSpace == null &&
                state.conversation != null && state.messages.isNotEmpty() && !state.isStreaming,
            isSummarizing = state.isSummarizingForNewChat,
            onSummarizeAndContinue = {
                viewModel.summarizeAndContinueInNewChat(
                    continuedTitleTemplate = continuedTitleTemplate,
                    handoffPrefix = handoffPrefix,
                    onConversationCreated = { newId ->
                        showContextMeterSheet = false
                        onConversationCreated?.invoke(newId)
                    }
                )
            },
            onDismiss = { showContextMeterSheet = false }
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
        val regenTarget = regenerateModelTargetMessage
        ChatModelPickerSheet(
            providers = state.providers,
            openAiSpaces = if (regenTarget != null) emptyList() else state.openAiSpaces,
            favoriteModels = state.favoriteModels,
            recentModels = state.recentModels,
            liveModelsByProviderId = state.liveModelsByProviderId,
            selectedProviderId = state.selectedProvider?.id,
            selectedModelId = state.selectedModelId,
            titleOverride = if (regenTarget != null) {
                stringResource(R.string.chat_regenerate_pick_model_title)
            } else {
                null
            },
            onSelectModel = { providerId, modelId ->
                showModelPickerSheet = false
                if (regenTarget != null) {
                    regenerateModelTargetMessage = null
                    autoFollow = true
                    requestNotificationsIfNeeded()
                    viewModel.regenerateMessage(
                        assistantMessage = regenTarget,
                        overrideProviderId = providerId,
                        overrideModelId = modelId
                    )
                } else {
                    viewModel.selectProviderAndModel(providerId, modelId)
                }
            },
            onSelectOpenAiSpace = { space ->
                showModelPickerSheet = false
                regenerateModelTargetMessage = null
                viewModel.selectOpenAiSpace(space, onConversationCreated)
            },
            onToggleFavorite = viewModel::toggleFavoriteModel,
            onBrowseAllModels = {
                showModelPickerSheet = false
                regenerateModelTargetMessage = null
                onOpenModels()
            },
            onDismiss = {
                showModelPickerSheet = false
                regenerateModelTargetMessage = null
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

    if (showPinnedMessagesSheet && state.pinnedMessages.isNotEmpty()) {
        PinnedMessagesBottomSheet(
            pinnedMessages = state.pinnedMessages,
            isUncensored = isUncensored,
            onJumpToMessage = { targetId ->
                val idx = state.messages.indexOfFirst { it.id == targetId }
                if (idx >= 0) {
                    autoFollow = false
                    coroutineScope.launch { listState.animateScrollToItem(idx) }
                }
            },
            onUnpinMessage = viewModel::toggleMessagePinned,
            onDismiss = { showPinnedMessagesSheet = false }
        )
    }

    codeDiffState?.let { (lang, oldCode, newCode) ->
        com.mrx7014.aivo.ui.components.CodeDiffSheet(
            language = lang,
            oldCode = oldCode,
            newCode = newCode,
            onDismiss = { codeDiffState = null }
        )
    }

    pendingVariableTemplate?.let { tpl ->
        TemplateVariablesDialog(
            template = tpl,
            onInsert = { rendered ->
                pendingVariableTemplate = null
                updateInputDraft(rendered)
            },
            onDismiss = { pendingVariableTemplate = null }
        )
    }

    if (showGitHubSheet) {
        GitHubLinkPreviewSheet(
            initialUrl = githubInitialUrl,
            isLoading = state.githubFetchLoading,
            preview = state.githubPreview,
            errorKey = state.githubErrorKey,
            onFetch = viewModel::fetchGitHubPreview,
            onAttach = { preview ->
                viewModel.attachGitHubPreview(preview)
                showGitHubSheet = false
            },
            onDismiss = {
                viewModel.clearGitHubPreview()
                showGitHubSheet = false
            }
        )
    }

    StudyModeSheet(
        state = state.studyModeState,
        onRetry = viewModel::retryStudyMode,
        onDismiss = viewModel::dismissStudyMode
    )
}
