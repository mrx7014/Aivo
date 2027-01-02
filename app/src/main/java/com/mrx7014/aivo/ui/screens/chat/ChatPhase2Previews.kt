package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.data.remote.UsageLimitEvaluation
import com.mrx7014.aivo.data.remote.UsageLimitMetric
import com.mrx7014.aivo.data.remote.UsageLimitSeverity
import com.mrx7014.aivo.data.remote.UsageLimitSource
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.SearchSource
import com.mrx7014.aivo.ui.theme.AivoTheme

private val sampleSources = listOf(
    SearchSource(title = "Kotlin Coroutines Guide", url = "https://kotlinlang.org/docs/coroutines-overview.html"),
    SearchSource(title = "Android Developers — Compose", url = "https://developer.android.com/compose"),
    SearchSource(title = "GitHub — mrx7014/Aivo", url = "https://github.com/mrx7014/Aivo"),
    SearchSource(title = "Material 3 Design System", url = "https://m3.material.io/"),
    SearchSource(title = "Wikipedia — Android", url = "https://en.wikipedia.org/wiki/Android")
)

private val sampleErrorMsg = ChatMessage(
    id = "err-1",
    conversationId = "conv-1",
    role = MessageRole.ASSISTANT,
    content = "HTTP 429 Too Many Requests: rate_limit exceeded for key sk-or-v1-secret1234567890",
    isError = true,
    createdAt = 1L
)

private val sampleWarningEval = UsageLimitEvaluation(
    providerId = "p1",
    providerName = "OpenRouter",
    severity = UsageLimitSeverity.WARNING_80,
    source = UsageLimitSource.API_HEADER,
    metric = UsageLimitMetric.REQUESTS,
    used = 42,
    limit = 50,
    percentUsed = 84,
    resetText = "in 3h"
)

@Composable
private fun Phase2ComponentsSample(isRtl: Boolean = false) {
    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourcesPill(
                        sources = sampleSources,
                        isUncensored = false,
                        onClick = {}
                    )
                    ChatHeaderUsageRingButton(
                        evaluation = sampleWarningEval,
                        onClick = {}
                    )
                }
                ChatMessageBubble(
                    message = sampleErrorMsg,
                    isUncensored = false,
                    isGhostMode = false,
                    isStreaming = false,
                    isSpeaking = false,
                    isBookmarked = false,
                    actionsExpanded = true,
                    canSwitchModel = true,
                    onToggleActions = {},
                    onShowInfo = {},
                    onEditUserMessage = {},
                    onRegenerate = {},
                    onRegenerateWithAnotherModel = {},
                    onRetryInterrupted = {},
                    onTryAnotherModel = {},
                    onOpenProviderSettings = {},
                    onSelectBranch = {},
                    onToggleSpeak = {},
                    onAskAbout = {},
                    onToggleBookmark = {},
                    onBookmarkCodeBlock = { _, _ -> },
                    onOpenSources = {},
                    onSaveAsMemory = {},
                    onApproveMemoryProposal = { _, _, _ -> },
                    onDismissMemoryProposal = {},
                    onRunTermuxProposal = {},
                    onDismissTermuxProposal = {}
                )
            }
        }
    }
}

@Preview(name = "Phase2 EN 360dp Light", widthDp = 360, showBackground = true)
@Composable
private fun PreviewPhase2EnLight() {
    AivoTheme(themeMode = ThemeMode.LIGHT) { Phase2ComponentsSample(isRtl = false) }
}

@Preview(name = "Phase2 AR RTL 360dp Font 1.5 Dark", widthDp = 360, fontScale = 1.5f, locale = "ar", showBackground = true)
@Composable
private fun PreviewPhase2ArDarkLarge() {
    AivoTheme(themeMode = ThemeMode.DARK) { Phase2ComponentsSample(isRtl = true) }
}

@Preview(name = "Phase2 Wide AMOLED", widthDp = 840, showBackground = true)
@Composable
private fun PreviewPhase2WideAmoled() {
    AivoTheme(themeMode = ThemeMode.AMOLED) { Phase2ComponentsSample(isRtl = false) }
}
