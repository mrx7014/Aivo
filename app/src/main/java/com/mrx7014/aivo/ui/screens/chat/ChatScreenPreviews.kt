package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.core.preferences.RecentModelEntry
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.core.voice.VoiceState
import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SearchSource
import com.mrx7014.aivo.ui.theme.AivoTheme

private val sampleProviders = listOf(
    ProviderConfig(
        id = "p-gemini",
        name = "Google Gemini",
        preset = ProviderPreset.GOOGLE,
        baseUrl = ProviderPreset.GOOGLE.defaultBaseUrl,
        defaultModel = "gemini-3.8-flash",
        hasApiKey = true
    ),
    ProviderConfig(
        id = "p-openrouter",
        name = "OpenRouter",
        preset = ProviderPreset.OPENROUTER,
        baseUrl = ProviderPreset.OPENROUTER.defaultBaseUrl,
        defaultModel = "deepseek/deepseek-r1:free",
        hasApiKey = true
    ),
    ProviderConfig(
        id = "p-groq",
        name = "Groq",
        preset = ProviderPreset.GROQ,
        baseUrl = ProviderPreset.GROQ.defaultBaseUrl,
        defaultModel = "llama-3.3-70b-versatile",
        hasApiKey = true
    )
)

private val sampleMessages = listOf(
    ChatMessage(
        id = "m1",
        conversationId = "c1",
        role = MessageRole.USER,
        content = "Explain Jetpack Compose WindowInsets cleanly in Arabic and English.",
        createdAt = 1_700_000_000_000L
    ),
    ChatMessage(
        id = "m2",
        conversationId = "c1",
        role = MessageRole.ASSISTANT,
        content = """
            ### WindowInsets in Compose — التعامل مع حواف الشاشة

            استخدم `WindowInsets.navigationBars.union(WindowInsets.ime)` لمنع تكرار المسافة أسفل لوحة المفاتيح.

            - Handles **gesture** and **3-button** navigation cleanly.
            - Keep `Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0))` when bars handle their own insets.
        """.trimIndent(),
        reasoning = "Checked Material 3 Scaffold vs TopAppBar + bottomBar inset ownership.",
        providerName = "Google Gemini",
        modelId = "gemini-3.8-flash",
        latencyMs = 640L,
        tokenCount = 148,
        tokensPerSecond = 82.4f,
        branchGroupId = "b1",
        branchIndex = 1,
        branchTotal = 2,
        searchSources = listOf(
            SearchSource(
                title = "WindowInsets in Compose | Android Developers",
                url = "https://developer.android.com/develop/ui/compose/layouts/insets"
            )
        ),
        createdAt = 1_700_000_001_000L
    ),
    ChatMessage(
        id = "m3",
        conversationId = "c1",
        role = MessageRole.ASSISTANT,
        content = "Connection timed out while contacting the upstream model endpoint.",
        providerName = "OpenRouter",
        modelId = "deepseek/deepseek-r1-distill-llama-70b-extremely-long-variant-name:free",
        isError = true,
        createdAt = 1_700_000_002_000L
    )
)

@Composable
private fun PreviewChatScaffold(
    themeMode: ThemeMode = ThemeMode.DARK,
    uncensored: Boolean = false,
    fontScale: Float = 1.0f,
    dpiScale: Float = com.mrx7014.aivo.core.preferences.DEFAULT_DPI_SCALE,
    messages: List<ChatMessage> = sampleMessages,
    providers: List<ProviderConfig> = sampleProviders,
    selectedProviderIndex: Int = 1,
    inputText: String = "",
    webSearchEnabled: Boolean = false,
    thinkingEnabled: Boolean = false,
    isGhostMode: Boolean = false
) {
    val activeProvider = providers.getOrNull(selectedProviderIndex) ?: providers.firstOrNull()
    val state = ChatUiState(
        providers = providers,
        selectedProvider = activeProvider,
        selectedModelId = activeProvider?.defaultModel.orEmpty(),
        messages = messages,
        uncensoredMode = uncensored,
        chatWebSearchEnabled = webSearchEnabled,
        chatThinkingEnabled = thinkingEnabled,
        isGhostMode = isGhostMode
    )
    AivoTheme(
        themeMode = themeMode,
        dynamicColor = false,
        uncensoredMode = uncensored,
        fontScale = fontScale,
        dpiScale = dpiScale
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ChatHeader(
                    state = state,
                    isUncensored = uncensored,
                    activeSpace = null,
                    showBackButton = true,
                    canOpenModelPicker = !uncensored && providers.isNotEmpty(),
                    darkCursorVisible = true,
                    searchActive = false,
                    searchQuery = "",
                    searchMatchIndex = 0,
                    searchMatchCount = 0,
                    onSearchQueryChange = {},
                    onSearchPrev = {},
                    onSearchNext = {},
                    onCloseSearch = {},
                    onOpenSearch = {},
                    onOpenUsageOverlay = {},
                    onOpenContextMeter = {},
                    onOpenSavedLibrary = {},
                    onBack = {},
                    onOpenModelPicker = {},
                    onToggleGhostMode = {},
                    onOpenActivitySheet = {},
                    onOpenSettings = {},
                    onDismissSpaceFeedback = {},
                    onShowSpaceKeyDialog = {},
                    onSwitchSpaceToWebView = {},
                    onRedetectSpaceMode = {},
                    onRetrySpaceLastTurn = {},
                    onDismissGeminiGroundingFailure = {},
                    onRetryWithWebViewSearch = {}
                )
            },
            bottomBar = {
                ChatComposer(
                    state = state,
                    voiceState = VoiceState(),
                    voiceErrorText = null,
                    inputText = inputText,
                    onInputTextChange = {},
                    isUncensored = uncensored,
                    activeSpace = null,
                    canSend = providers.isNotEmpty() || uncensored,
                    hasPendingImage = false,
                    slashQuery = null,
                    matchingTemplates = emptyList(),
                    attachMenuExpanded = false,
                    onAttachMenuExpandedChange = {},
                    onSelectTemplate = {},
                    onDeleteTemplate = {},
                    onAddCustomTemplate = {},
                    onStopSpeaking = {},
                    onDismissVoiceError = {},
                    onInstallTtsVoice = {},
                    onOpenTtsSettings = {},
                    onCancelListening = {},
                    onFinishListening = {},
                    onRetryListening = {},
                    onRemoveAttachment = {},
                    onSend = {},
                    onStop = {},
                    onPickPhotos = {},
                    onPickFiles = {},
                    onMicClick = {},
                    onOpenVoiceMode = {},
                    onToggleSearch = {},
                    onToggleThinking = {},
                    onOpenAskThree = {}
                )
            }
        ) { innerPadding ->
            ChatMessageList(
                state = state,
                innerPadding = innerPadding,
                listState = rememberLazyListState(),
                isUncensored = uncensored,
                activeSpace = null,
                canSend = providers.isNotEmpty() || uncensored,
                canSwitchModel = !uncensored && providers.isNotEmpty(),
                autoFollow = true,
                canScrollDown = false,
                speakingMessageId = null,
                expandedActionMessageId = null,
                selectedSetupPreset = ProviderPreset.OPENROUTER,
                onSelectSetupPreset = {},
                onOpenQuickSetup = {},
                onOpenModels = {},
                onOpenSettings = {},
                onSendStarterPrompt = {},
                onToggleMessageActions = { _, _ -> },
                onShowMessageInfo = {},
                onEditUserMessage = {},
                onRegenerateMessage = {},
                onRegenerateWithAnotherModel = {},
                onRetryInterruptedMessage = {},
                onTryAnotherModel = {},
                onSelectBranch = { _, _ -> },
                onToggleSpeak = {},
                onAskAbout = {},
                onToggleBookmark = {},
                onBookmarkCodeBlock = { _, _, _ -> },
                onOpenSources = {},
                onSaveAsMemory = {},
                onApproveMemoryProposal = { _, _, _, _ -> },
                onDismissMemoryProposal = { _, _ -> },
                onRunTermuxProposal = { _, _ -> },
                onDismissTermuxProposal = { _, _ -> },
                onJumpToLatest = {}
            )
        }
    }
}

@Preview(name = "Chat Narrow 360dp Light Active Toggles", widthDp = 360, heightDp = 760)
@Composable
private fun PreviewChatNarrowLight() {
    PreviewChatScaffold(
        themeMode = ThemeMode.LIGHT,
        inputText = "Multi-line message\nto verify composer growth\nwith 360dp width.",
        webSearchEnabled = true,
        thinkingEnabled = true
    )
}

@Preview(name = "Chat Narrow 360dp Dark 1.5x Private", widthDp = 360, heightDp = 760, fontScale = 1.5f)
@Composable
private fun PreviewChatNarrowDarkLargeFont() {
    PreviewChatScaffold(
        themeMode = ThemeMode.DARK,
        fontScale = 1.5f,
        isGhostMode = true,
        webSearchEnabled = true
    )
}

@Preview(name = "Chat Arabic RTL AMOLED", widthDp = 360, heightDp = 760, locale = "ar")
@Composable
private fun PreviewChatArabicAmoled() {
    PreviewChatScaffold(
        themeMode = ThemeMode.AMOLED,
        inputText = "اكتب مثال قصير بلغة Kotlin لإنشاء شاشة Compose متجاوبة",
        thinkingEnabled = true
    )
}

@Preview(name = "Chat Wide 840dp Dark", widthDp = 840, heightDp = 600)
@Composable
private fun PreviewChatWideDark() {
    PreviewChatScaffold(themeMode = ThemeMode.DARK)
}

@Preview(name = "Chat Uncensored Empty", widthDp = 360, heightDp = 760)
@Composable
private fun PreviewChatUncensoredEmpty() {
    PreviewChatScaffold(
        themeMode = ThemeMode.DARK,
        uncensored = true,
        messages = emptyList(),
        webSearchEnabled = true,
        thinkingEnabled = true
    )
}

@Preview(name = "Chat No Provider Empty", widthDp = 360, heightDp = 760)
@Composable
private fun PreviewChatNoProvider() {
    PreviewChatScaffold(
        themeMode = ThemeMode.LIGHT,
        messages = emptyList(),
        providers = emptyList()
    )
}

@Preview(name = "Model Picker Sheet Narrow", widthDp = 360, heightDp = 640)
@Preview(name = "Model Picker Sheet Arabic 1.5x", widthDp = 360, heightDp = 640, locale = "ar", fontScale = 1.5f)
@Composable
private fun PreviewChatModelPickerSheet() {
    AivoTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxSize()) {
            ChatModelPickerSheetContent(
                providers = sampleProviders,
                openAiSpaces = emptyList(),
                favoriteModels = listOf(
                    AiModel(
                        id = "deepseek/deepseek-r1:free",
                        displayName = "DeepSeek R1",
                        providerPreset = ProviderPreset.OPENROUTER,
                        providerId = "p-openrouter",
                        isFavorite = true
                    )
                ),
                recentModels = listOf(
                    RecentModelEntry(
                        providerId = "p-groq",
                        modelId = "llama-3.3-70b-versatile",
                        lastUsedAt = 1_700_000_000_000L
                    )
                ),
                liveModelsByProviderId = emptyMap(),
                selectedProviderId = "p-gemini",
                selectedModelId = "gemini-3.8-flash",
                onSelectModel = { _, _ -> },
                onSelectOpenAiSpace = {},
                onToggleFavorite = { _, _ -> },
                onBrowseAllModels = {}
            )
        }
    }
}
