package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import com.mrx7014.aivo.ui.components.ChatListModelAvatar
import com.mrx7014.aivo.ui.components.aivoSharedBounds
import com.mrx7014.aivo.ui.components.aivoSharedElement
import com.mrx7014.aivo.ui.components.sharedChatLogoKey
import com.mrx7014.aivo.ui.components.sharedChatTitleKey

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.data.remote.UsageLimitMetric
import com.mrx7014.aivo.data.remote.UsageLimitSeverity
import com.mrx7014.aivo.data.repository.UsageRepository
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.domain.model.SpaceErrorKind
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.screens.spaces.SpaceModeBadge
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebSurfaceLow
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ChatHeader(
    state: ChatUiState,
    isUncensored: Boolean,
    activeSpace: SpaceConfig?,
    showBackButton: Boolean,
    canOpenModelPicker: Boolean,
    isSimpleMode: Boolean = false,
    showOneTimeHint: Boolean = false,
    onDismissOneTimeHint: () -> Unit = {},
    darkCursorVisible: Boolean,
    searchActive: Boolean,
    searchQuery: String,
    searchMatchIndex: Int,
    searchMatchCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onSearchPrev: () -> Unit,
    onSearchNext: () -> Unit,
    onCloseSearch: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenUsageOverlay: () -> Unit,
    onOpenContextMeter: () -> Unit,
    onOpenSavedLibrary: () -> Unit,
    onOpenPersonas: () -> Unit = {},
    onOpenExportChat: () -> Unit = {},
    onJumpToPinnedMessage: (String) -> Unit = {},
    onOpenPinnedMessagesSheet: () -> Unit = {},
    onSendPendingOffline: () -> Unit = {},
    onDismissOfflinePending: () -> Unit = {},
    onApproveSuggestedFolder: () -> Unit = {},
    onDismissSuggestedFolder: () -> Unit = {},
    onBack: () -> Unit,
    onOpenModelPicker: () -> Unit,
    onToggleGhostMode: () -> Unit,
    onOpenActivitySheet: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissSpaceFeedback: () -> Unit,
    onShowSpaceKeyDialog: () -> Unit,
    onSwitchSpaceToWebView: () -> Unit,
    onRedetectSpaceMode: () -> Unit,
    onRetrySpaceLastTurn: () -> Unit,
    onDismissGeminiGroundingFailure: () -> Unit,
    onRetryWithWebViewSearch: () -> Unit
) {
    var moreMenuExpanded by remember { mutableStateOf(false) }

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
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            },
            title = {
                if (isUncensored) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                } else if (activeSpace != null) {
                    // Hugging Face Space chats keep their own dedicated header without the API model picker
                    val convId = state.conversation?.id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .aivoSharedElement(convId?.let(::sharedChatLogoKey))
                                .size(34.dp)
                                .clip(CircleShape)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_brand_huggingface),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = activeSpace.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDirection = TextDirection.Content
                                ),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.aivoSharedBounds(convId?.let(::sharedChatTitleKey))
                            )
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
                            }
                        }
                    }
                } else {
                    val convId = if (state.isGhostMode) null else state.conversation?.id
                    val shortModelName = remember(state.selectedModelId, state.selectedProvider?.name) {
                        when {
                            state.selectedModelId.isNotBlank() -> FriendlyModelName.format(state.selectedModelId)
                            state.selectedProvider != null -> state.selectedProvider.name
                            else -> ""
                        }
                    }
                    val switchModelCd = stringResource(R.string.chat_switch_model_cd)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ChatListModelAvatar(
                            modelId = state.selectedModelId.ifBlank { state.conversation?.modelId },
                            providerName = state.selectedProvider?.name ?: state.conversation?.lastModelProviderName,
                            providerPreset = state.selectedProvider?.preset,
                            isUncensored = false,
                            size = 34.dp,
                            modifier = Modifier.aivoSharedElement(convId?.let(::sharedChatLogoKey))
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(
                                    enabled = canOpenModelPicker,
                                    onClick = onOpenModelPicker
                                )
                                .semantics {
                                    if (canOpenModelPicker) {
                                        role = Role.Button
                                        contentDescription = switchModelCd
                                    }
                                }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 2.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (state.isGhostMode) {
                                    stringResource(R.string.ghost_mode_title)
                                } else {
                                    state.conversation?.title ?: stringResource(R.string.app_name)
                                },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDirection = TextDirection.Content
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.aivoSharedBounds(convId?.let(::sharedChatTitleKey))
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = shortModelName.ifBlank { stringResource(R.string.chat_no_provider_title) },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (canOpenModelPicker) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            actions = {
                // Usage ring in the chat header (hidden in Simple mode, Uncensored, and Spaces)
                if (!isSimpleMode && !isUncensored && activeSpace == null) {
                    ChatHeaderUsageRingButton(
                        evaluation = state.activeProviderLimitEvaluation,
                        onClick = onOpenUsageOverlay
                    )
                }

                // Private / Ghost mode icon toggle (48dp touch target, active tonal highlight)
                val privateActiveBg = when {
                    state.isGhostMode && isUncensored -> DarkwebBlood
                    state.isGhostMode -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> Color.Transparent
                }
                val privateIconTint = when {
                    state.isGhostMode && isUncensored -> DarkwebCrimsonBright
                    state.isGhostMode -> MaterialTheme.colorScheme.onTertiaryContainer
                    isUncensored -> DarkwebTextMuted
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val privateBorder = when {
                    state.isGhostMode && isUncensored -> BorderStroke(1.dp, DarkwebCrimson)
                    state.isGhostMode -> BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
                    else -> null
                }
                IconButton(
                    onClick = onToggleGhostMode,
                    modifier = Modifier.size(48.dp)
                ) {
                    Surface(
                        shape = if (isUncensored) RoundedCornerShape(8.dp) else CircleShape,
                        color = privateActiveBg,
                        border = privateBorder,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isGhostMode) Icons.Rounded.Shield else Icons.Outlined.Shield,
                                contentDescription = stringResource(R.string.ghost_mode_toggle),
                                tint = privateIconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Overflow action opens a thumb-reachable ModalBottomSheet
                IconButton(
                    onClick = { moreMenuExpanded = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.chat_more_actions_cd),
                        tint = if (isUncensored) DarkwebCrimson else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )

        if (!isUncensored) {
            com.mrx7014.aivo.ui.components.OneTimeScreenHintCard(
                visible = showOneTimeHint,
                title = stringResource(R.string.hint_chat_title),
                body = stringResource(R.string.hint_chat_body),
                onDismiss = onDismissOneTimeHint
            )
        }

        if (moreMenuExpanded) {
            ChatMoreActionsSheet(
                state = state,
                isUncensored = isUncensored,
                isSimpleMode = isSimpleMode,
                activeSpace = activeSpace,
                onDismiss = { moreMenuExpanded = false },
                onOpenSearch = {
                    moreMenuExpanded = false
                    onOpenSearch()
                },
                onOpenPersonas = {
                    moreMenuExpanded = false
                    onOpenPersonas()
                },
                onOpenContextMeter = {
                    moreMenuExpanded = false
                    onOpenContextMeter()
                },
                onOpenExportChat = {
                    moreMenuExpanded = false
                    onOpenExportChat()
                },
                onOpenSavedLibrary = {
                    moreMenuExpanded = false
                    onOpenSavedLibrary()
                },
                onOpenActivitySheet = {
                    moreMenuExpanded = false
                    onOpenActivitySheet()
                },
                onOpenSettings = {
                    moreMenuExpanded = false
                    onOpenSettings()
                }
            )
        }

        // Ask 3 models live progress banner
        val askThreeDone = state.askThreeCompletedCount
        AnimatedVisibility(visible = askThreeDone != null && !isUncensored) {
            if (askThreeDone != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ask_three_streaming_banner, askThreeDone),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        LinearProgressIndicator(
                            progress = { (askThreeDone / 3f).coerceIn(0.12f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Inline in-chat Search bar with match count and Prev / Next arrows
        AnimatedVisibility(visible = searchActive) {
            Surface(
                color = if (isUncensored) DarkwebSurfaceLow else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.chat_search_placeholder),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotBlank()) {
                        Text(
                            text = if (searchMatchCount > 0) {
                                stringResource(R.string.chat_search_counter, searchMatchIndex + 1, searchMatchCount)
                            } else {
                                stringResource(R.string.chat_search_no_matches)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onSearchPrev,
                        enabled = searchMatchCount > 0
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.chat_search_prev_cd)
                        )
                    }
                    IconButton(
                        onClick = onSearchNext,
                        enabled = searchMatchCount > 0
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.chat_search_next_cd)
                        )
                    }
                    IconButton(onClick = onCloseSearch) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                }
            }
        }

        // Context window near-limit banner (>= 70%) inviting Summarize & continue
        AnimatedVisibility(
            visible = !isUncensored && activeSpace == null && !state.isGhostMode &&
                state.contextEstimate.isNearLimit && !searchActive
        ) {
            Surface(
                onClick = onOpenContextMeter,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DataUsage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.context_meter_near_limit_warning,
                            state.contextEstimate.percentFull
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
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
        // Compact pinned messages jump bar (Item 19)
        var pinnedCursor by remember(state.activeDraftKey, state.pinnedMessages.size) { mutableStateOf(0) }
        AnimatedVisibility(visible = state.pinnedMessages.isNotEmpty() && !searchActive) {
            val pinnedList = state.pinnedMessages
            if (pinnedList.isNotEmpty()) {
                val safeIdx = pinnedCursor.coerceIn(0, pinnedList.lastIndex)
                val currentPinned = pinnedList[safeIdx]
                val previewLine = remember(currentPinned.content) {
                    com.mrx7014.aivo.core.markdown.MarkdownPlainText.toPlainPreview(currentPinned.content, maxLen = 84)
                }
                Surface(
                    color = if (isUncensored) DarkwebSurfaceLow else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onJumpToPinnedMessage(currentPinned.id)
                            if (pinnedList.size > 1) {
                                pinnedCursor = (safeIdx + 1) % pinnedList.size
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.chat_pinned_bar_label, safeIdx + 1, pinnedList.size),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = previewLine,
                                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                color = if (isUncensored) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (pinnedList.size > 1) {
                            IconButton(
                                onClick = onOpenPinnedMessagesSheet,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.chat_pinned_sheet_title),
                                    tint = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        // Offline pending confirmation banner when back online (Item 16 — NEVER auto-sends)
        AnimatedVisibility(
            visible = state.isOnline && state.pendingOfflineMessages.isNotEmpty() && !state.offlinePendingBannerDismissed && !state.isStreaming
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.chat_offline_back_online_title,
                                state.pendingOfflineMessages.size
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(onClick = onSendPendingOffline) {
                            Text(stringResource(R.string.chat_offline_send_now))
                        }
                        OutlinedButton(onClick = onDismissOfflinePending) {
                            Text(stringResource(R.string.chat_offline_keep_pending))
                        }
                    }
                }
            }
        }
        // Local folder suggestion bar (Item 27 — strictly requires user approval)
        val suggestedFolder = state.suggestedFolder
        AnimatedVisibility(
            visible = suggestedFolder != null && !searchActive && !isUncensored && !state.isGhostMode
        ) {
            suggestedFolder?.let { folder ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = Color(folder.colorHex.toInt()),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.folder_suggest_title, folder.name),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.TextButton(onClick = onApproveSuggestedFolder) {
                            Text(stringResource(R.string.folder_suggest_move))
                        }
                        androidx.compose.material3.TextButton(onClick = onDismissSuggestedFolder) {
                            Text(stringResource(R.string.folder_suggest_dismiss))
                        }
                    }
                }
            }
        }
        // First-message privacy disclosure for native Hugging Face Space chats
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
        // Space runtime banners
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
                                onClick = onDismissSpaceFeedback,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_dismiss),
                                    tint = if (isErrorBanner) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (isErrorBanner) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (fb.errorKind == SpaceErrorKind.AUTH_REQUIRED) {
                                    FilledTonalButton(onClick = onShowSpaceKeyDialog) {
                                        Text(stringResource(R.string.spaces_add_token_action))
                                    }
                                }
                                if (fb.errorKind == SpaceErrorKind.OPENAI_INCOMPATIBLE) {
                                    FilledTonalButton(onClick = onSwitchSpaceToWebView) {
                                        Text(stringResource(R.string.spaces_switch_to_webview))
                                    }
                                    OutlinedButton(onClick = onRedetectSpaceMode) {
                                        Text(stringResource(R.string.spaces_action_redetect))
                                    }
                                } else {
                                    FilledTonalButton(onClick = onRetrySpaceLastTurn) {
                                        Text(stringResource(R.string.action_retry))
                                    }
                                    OutlinedButton(onClick = onSwitchSpaceToWebView) {
                                        Text(stringResource(R.string.spaces_switch_to_webview))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // Explicit Gemini Grounding failure banner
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
                                onClick = onDismissGeminiGroundingFailure,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_dismiss),
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onRetryWithWebViewSearch,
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
        // Usage limit warning (>= 80%) or reached (100%) banner for active API provider
        AnimatedVisibility(visible = !isUncensored && activeSpace == null && state.activeProviderLimitWarning != null) {
            state.activeProviderLimitWarning?.let { warn ->
                val isReached = warn.severity == UsageLimitSeverity.REACHED
                val metricDetail = when (warn.metric) {
                    UsageLimitMetric.REQUESTS -> stringResource(
                        R.string.usage_limit_progress_requests,
                        warn.used.toInt(),
                        warn.limit.toInt(),
                        warn.percentUsed
                    )
                    UsageLimitMetric.TOKENS -> stringResource(
                        R.string.usage_limit_progress_tokens,
                        UsageRepository.formatTokenCount(warn.used),
                        UsageRepository.formatTokenCount(warn.limit),
                        warn.percentUsed
                    )
                }
                Surface(
                    color = if (isReached) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (isReached) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isReached) {
                                stringResource(R.string.usage_limit_reached_banner, warn.providerName, metricDetail)
                            } else {
                                stringResource(R.string.usage_limit_warning_banner, warn.providerName, warn.percentUsed, metricDetail)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isReached) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatMoreActionsSheet(
    state: ChatUiState,
    isUncensored: Boolean,
    isSimpleMode: Boolean = false,
    activeSpace: SpaceConfig?,
    onDismiss: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPersonas: () -> Unit,
    onOpenContextMeter: () -> Unit,
    onOpenExportChat: () -> Unit,
    onOpenSavedLibrary: () -> Unit,
    onOpenActivitySheet: () -> Unit,
    onOpenSettings: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.chat_actions_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            HorizontalDivider(modifier = Modifier.padding(bottom = 4.dp))

            ChatHeaderSheetRow(
                icon = Icons.Rounded.Search,
                label = stringResource(R.string.chat_search_action),
                onClick = onOpenSearch
            )
            if (!isSimpleMode && !isUncensored && activeSpace == null) {
                ChatHeaderSheetRow(
                    icon = Icons.Rounded.Face,
                    label = "${stringResource(R.string.personas_menu_action)} · ${state.selectedPersona?.name ?: "Aivo"}",
                    onClick = onOpenPersonas
                )
                ChatHeaderSheetRow(
                    icon = Icons.Rounded.DataUsage,
                    label = "${stringResource(R.string.context_meter_menu_label)} (${state.contextEstimate.percentFull}%)",
                    onClick = onOpenContextMeter
                )
            }
            if (!isUncensored && !state.isGhostMode && state.messages.isNotEmpty()) {
                ChatHeaderSheetRow(
                    icon = Icons.Rounded.Share,
                    label = stringResource(R.string.export_chat_menu_action),
                    onClick = onOpenExportChat
                )
            }
            if (!isSimpleMode && !isUncensored) {
                ChatHeaderSheetRow(
                    icon = Icons.Rounded.Bookmarks,
                    label = stringResource(R.string.saved_library_title),
                    onClick = onOpenSavedLibrary
                )
            }
            if (!isSimpleMode) {
                ChatHeaderSheetRow(
                    icon = Icons.Rounded.Terminal,
                    label = stringResource(R.string.chat_activity_button),
                    onClick = onOpenActivitySheet
                )
            }
            if (isUncensored) {
                ChatHeaderSheetRow(
                    icon = Icons.Rounded.Settings,
                    label = stringResource(R.string.chat_open_settings),
                    onClick = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun ChatHeaderSheetRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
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
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
