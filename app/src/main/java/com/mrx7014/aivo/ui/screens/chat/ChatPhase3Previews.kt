package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.Persona
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.ui.components.ModelBrandLogo
import com.mrx7014.aivo.ui.theme.AivoTheme

private val samplePersonas = listOf(
    Persona(
        id = "code-reviewer",
        name = "Code Reviewer",
        avatar = "✓",
        identity = "Review code for correctness, security, and maintainability.",
        userInfo = "",
        abilities = "",
        allowedTools = emptySet(),
        preferredModelId = "deepseek/deepseek-r1"
    ),
    Persona(
        id = "translator",
        name = "Translator / مترجم",
        avatar = "⇄",
        identity = "Translate accurately while preserving tone.",
        userInfo = "",
        abilities = "",
        allowedTools = emptySet(),
        preferredModelId = "gemini-2.5-flash"
    )
)

private val sampleHtmlReply = ChatMessage(
    id = "m-html",
    conversationId = "c-1",
    role = MessageRole.ASSISTANT,
    content = "<!DOCTYPE html><html><body><h1>Hello Aivo</h1><p>Isolated preview card</p></body></html>",
    modelId = "google/gemini-2.5-flash",
    providerName = "Gemini",
    branchGroupId = "ask3-group",
    branchIndex = 0,
    branchTotal = 3,
    createdAt = 1L
)

@Composable
private fun Phase3ComponentsSample(isRtl: Boolean = false) {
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
                samplePersonas.forEach { p ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(p.avatar, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = p.identity,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isRtl) "يستهلك 3 طلبات من حصتك — اسحب بين الردود لاختيار الأفضل" else "Uses 3 requests from your quota — swipe replies to choose",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                ChatMessageBubble(
                    message = sampleHtmlReply,
                    isUncensored = false,
                    isGhostMode = false,
                    isStreaming = false,
                    isSpeaking = false,
                    isBookmarked = false,
                    actionsExpanded = true,
                    isAskThreeGroup = true,
                    onChooseContinueWithReply = {},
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

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isRtl) "يتم إخفاء مفاتيح API تلقائياً قبل المشاركة" else "API keys & tokens are redacted before sharing",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        ModelBrandLogo(
                            modelId = "google/gemini-2.5-flash",
                            providerPreset = ProviderPreset.GOOGLE,
                            size = 24.dp
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Phase3 Narrow 360dp Light", widthDp = 360, showBackground = true)
@Composable
private fun Phase3PreviewNarrowLight() {
    AivoTheme(themeMode = ThemeMode.LIGHT) { Phase3ComponentsSample(isRtl = false) }
}

@Preview(name = "Phase3 Arabic RTL 1.5x Dark", widthDp = 360, fontScale = 1.5f, showBackground = true)
@Composable
private fun Phase3PreviewArabicLargeDark() {
    AivoTheme(themeMode = ThemeMode.DARK) { Phase3ComponentsSample(isRtl = true) }
}

@Preview(name = "Phase3 Wide AMOLED", widthDp = 840, showBackground = true)
@Composable
private fun Phase3PreviewWideAmoled() {
    AivoTheme(themeMode = ThemeMode.AMOLED) { Phase3ComponentsSample(isRtl = false) }
}
