package com.mrx7014.aivo.ui.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.AppIconVariant
import com.mrx7014.aivo.ui.components.AivoMotion
import com.mrx7014.aivo.ui.components.AppStartupBootOverlay
import com.mrx7014.aivo.ui.components.DEFAULT_GUIDED_TOUR_STEPS
import com.mrx7014.aivo.ui.components.DarkwebBootOverlay
import com.mrx7014.aivo.ui.components.DarkwebMatrixBackground
import com.mrx7014.aivo.ui.components.DarkwebQuickTransitionOverlay
import com.mrx7014.aivo.ui.components.DarkwebScanlineOverlay
import com.mrx7014.aivo.ui.components.GuidedTourOverlay
import com.mrx7014.aivo.ui.components.LocalAnimatedVisibilityScope
import com.mrx7014.aivo.ui.components.LocalReduceMotion
import com.mrx7014.aivo.ui.components.LocalSharedTransitionScope
import com.mrx7014.aivo.ui.components.LocalTourSpotlightRegistry
import com.mrx7014.aivo.ui.components.ScreenHintId
import com.mrx7014.aivo.ui.components.TourSpotlightRegistry
import com.mrx7014.aivo.ui.components.TourTargetId
import com.mrx7014.aivo.ui.components.tourSpotlightTarget
import com.mrx7014.aivo.ui.screens.about.AboutScreen
import com.mrx7014.aivo.ui.screens.arena.ArenaScreen
import com.mrx7014.aivo.ui.screens.chat.ChatScreen
import com.mrx7014.aivo.ui.screens.chats.ChatsScreen
import com.mrx7014.aivo.ui.screens.memory.MemoryScreen
import com.mrx7014.aivo.ui.screens.models.ModelsScreen
import com.mrx7014.aivo.ui.screens.saved.SavedLibraryScreen
import com.mrx7014.aivo.ui.screens.settings.SettingsScreen
import com.mrx7014.aivo.ui.screens.spaces.SpaceOpenTarget
import com.mrx7014.aivo.ui.screens.spaces.SpacePreviewDialog
import com.mrx7014.aivo.ui.screens.spaces.SpaceWebViewScreen
import com.mrx7014.aivo.ui.screens.spaces.SpacesViewModel
import com.mrx7014.aivo.ui.screens.uncensored.UncensoredScreen
import com.mrx7014.aivo.ui.screens.voice.VoiceConversationScreen
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode

data class IncomingLaunchAction(
    val id: Long,
    val sharedText: String? = null,
    val sharedUri: Uri? = null,
    val sharedUris: List<Uri> = emptyList(),
    val sharedMime: String? = null,
    val sharedSpaceLink: String? = null,
    val sharedNonSpaceUrl: String? = null,
    val openNewChat: Boolean = false,
    val openPrivateChat: Boolean = false,
    val openVoiceChat: Boolean = false,
    val openConversationId: String? = null,
    val isExternalShortcut: Boolean = false
)

enum class TopDestination(
    val labelRes: Int,
    val vectorIcon: ImageVector? = null,
    @DrawableRes val drawableRes: Int? = null
) {
    CHATS(R.string.nav_chats, vectorIcon = Icons.Rounded.Forum),
    MODELS(R.string.nav_models, vectorIcon = Icons.Rounded.AutoAwesome),
    SETTINGS(R.string.nav_settings, vectorIcon = Icons.Rounded.Settings),
    UNCENSORED(R.string.nav_uncensored, drawableRes = R.drawable.ic_nav_uncensored)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AivoApp(
    windowSizeClass: WindowSizeClass,
    appIcon: AppIconVariant = AppIconVariant.DEFAULT,
    floatingNavBar: Boolean = false,
    isSimpleMode: Boolean = false,
    showGuidedTour: Boolean = false,
    guidedTourMuted: Boolean = false,
    dismissedHintIds: Set<String> = emptySet(),
    autoUpdateCheckEnabled: Boolean = true,
    onToggleAutoUpdateCheck: (Boolean) -> Unit = {},
    onCheckForUpdatesNow: () -> Unit = {},
    onShowWhatsNew: () -> Unit = {},
    onToggleGuidedTourMute: () -> Unit = {},
    onCompleteGuidedTour: () -> Unit = {},
    onDismissHint: (String) -> Unit = {},
    activeUncensoredModelName: String = "",
    autoLockOnBackground: Boolean = true,
    backgroundLockTick: Int = 0,
    incomingAction: IncomingLaunchAction? = null,
    onConsumeIncomingAction: () -> Unit = {},
    darkwebBootTrigger: Int = 0,
    isStartupLoading: Boolean = false,
    showDarkwebBoot: Boolean = false,
    darkwebBootIsShort: Boolean = false,
    onDismissDarkwebBoot: () -> Unit = {},
    spacesViewModel: SpacesViewModel = hiltViewModel()
) {
    val spacesState by spacesViewModel.uiState.collectAsStateWithLifecycle()
    val isUncensored = LocalUncensoredMode.current
    val reduceMotion = LocalReduceMotion.current
    val tourRegistry = remember { TourSpotlightRegistry() }
    val visibleDestinations = when {
        isUncensored -> TopDestination.entries.filter { it != TopDestination.MODELS }
        isSimpleMode -> TopDestination.entries.filter { it != TopDestination.UNCENSORED }
        else -> TopDestination.entries
    }
    val isExpanded = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded
    val useRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    var currentTab by rememberSaveable { mutableStateOf(TopDestination.CHATS) }
    LaunchedEffect(isSimpleMode, isUncensored, currentTab) {
        if (isSimpleMode && !isUncensored && currentTab == TopDestination.UNCENSORED) {
            currentTab = TopDestination.CHATS
        }
    }
    var tabHistory by rememberSaveable { mutableStateOf(listOf<String>()) }
    var activeConversationId by rememberSaveable { mutableStateOf<String?>(null) }
    var isGhostSession by rememberSaveable { mutableStateOf(false) }
    var inPhoneChatDetail by rememberSaveable { mutableStateOf(false) }
    var inMemoryManager by rememberSaveable { mutableStateOf(false) }
    var inSavedLibrary by rememberSaveable { mutableStateOf(false) }
    var inAboutScreen by rememberSaveable { mutableStateOf(false) }
    var inArenaScreen by rememberSaveable { mutableStateOf(false) }
    var inVoiceConversation by rememberSaveable { mutableStateOf(false) }
    var arenaPresetModelId by rememberSaveable { mutableStateOf<String?>(null) }
    var uncensoredUnlocked by rememberSaveable { mutableStateOf(false) }
    var activeSpaceWebViewId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeSpaceWebViewConvId by rememberSaveable { mutableStateOf<String?>(null) }

    var pendingSharedText by remember { mutableStateOf<String?>(null) }
    var pendingSharedUri by remember { mutableStateOf<Uri?>(null) }
    var pendingSharedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingSharedMime by remember { mutableStateOf<String?>(null) }
    var nonSpaceShareDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Auto-lock Aivo Dark vault whenever app moves to background
    LaunchedEffect(backgroundLockTick) {
        if (backgroundLockTick > 0 && autoLockOnBackground) {
            uncensoredUnlocked = false
        }
    }

    // Handle Android Share, App Shortcuts, Home Screen Widget, and Quick Settings Tile launches
    // Wait for initial preferences to load and ensure external launches never expose Uncensored mode.
    LaunchedEffect(incomingAction?.id, isStartupLoading, isUncensored) {
        val action = incomingAction ?: return@LaunchedEffect
        if (isStartupLoading) return@LaunchedEffect
        if (action.isExternalShortcut && isUncensored) return@LaunchedEffect

        when {
            !action.openConversationId.isNullOrBlank() -> {
                activeSpaceWebViewId = null
                activeSpaceWebViewConvId = null
                currentTab = TopDestination.CHATS
                activeConversationId = action.openConversationId
                isGhostSession = false
                inArenaScreen = false
                inMemoryManager = false
                inSavedLibrary = false
                inAboutScreen = false
                inVoiceConversation = false
                if (!isExpanded) inPhoneChatDetail = true
            }
            !action.sharedSpaceLink.isNullOrBlank() -> {
                inVoiceConversation = false
                inSavedLibrary = false
                spacesViewModel.startPreviewFromInput(action.sharedSpaceLink)
            }
            !action.sharedNonSpaceUrl.isNullOrBlank() -> {
                inVoiceConversation = false
                inSavedLibrary = false
                nonSpaceShareDialog = action.sharedNonSpaceUrl to (action.sharedText ?: action.sharedNonSpaceUrl)
            }
            action.openVoiceChat -> {
                activeSpaceWebViewId = null
                activeSpaceWebViewConvId = null
                currentTab = TopDestination.CHATS
                activeConversationId = null
                isGhostSession = false
                inArenaScreen = false
                inMemoryManager = false
                inSavedLibrary = false
                inAboutScreen = false
                inVoiceConversation = true
            }
            action.openPrivateChat -> {
                pendingSharedText = null
                pendingSharedUri = null
                pendingSharedUris = emptyList()
                pendingSharedMime = null
                activeSpaceWebViewId = null
                activeSpaceWebViewConvId = null
                currentTab = TopDestination.CHATS
                activeConversationId = null
                isGhostSession = true
                inArenaScreen = false
                inMemoryManager = false
                inSavedLibrary = false
                inAboutScreen = false
                inVoiceConversation = false
                if (!isExpanded) inPhoneChatDetail = true
            }
            else -> {
                pendingSharedText = action.sharedText
                pendingSharedUri = action.sharedUri
                pendingSharedUris = action.sharedUris.ifEmpty { listOfNotNull(action.sharedUri) }
                pendingSharedMime = action.sharedMime
                activeSpaceWebViewId = null
                activeSpaceWebViewConvId = null
                currentTab = TopDestination.CHATS
                activeConversationId = null
                isGhostSession = false
                inArenaScreen = false
                inMemoryManager = false
                inSavedLibrary = false
                inAboutScreen = false
                inVoiceConversation = false
                if (!isExpanded) inPhoneChatDetail = true
            }
        }
        onConsumeIncomingAction()
    }

    // Strictly isolate normal vs uncensored open conversations and hide Models/Spaces in Aivo Dark mode
    LaunchedEffect(isUncensored) {
        activeConversationId = null
        isGhostSession = false
        inPhoneChatDetail = false
        inVoiceConversation = false
        if (isUncensored) {
            activeSpaceWebViewId = null
            activeSpaceWebViewConvId = null
            inArenaScreen = false
            inSavedLibrary = false
            tabHistory = tabHistory.filterNot { it == TopDestination.MODELS.name }
            if (currentTab == TopDestination.MODELS) {
                currentTab = TopDestination.CHATS
            }
        }
    }

    val navigateToTab: (TopDestination) -> Unit = { dest ->
        if (dest == TopDestination.CHATS) {
            tabHistory = emptyList()
        } else if (dest != currentTab) {
            tabHistory = (tabHistory.filterNot { it == dest.name } + currentTab.name).takeLast(10)
        }
        currentTab = dest
        activeSpaceWebViewId = null
        activeSpaceWebViewConvId = null
        isGhostSession = false
        inPhoneChatDetail = false
        inMemoryManager = false
        inSavedLibrary = false
        inAboutScreen = false
        inArenaScreen = false
    }

    val openChat: (String) -> Unit = { id ->
        activeSpaceWebViewId = null
        activeSpaceWebViewConvId = null
        activeConversationId = id
        isGhostSession = false
        inArenaScreen = false
        inSavedLibrary = false
        if (currentTab != TopDestination.CHATS) {
            tabHistory = emptyList()
            currentTab = TopDestination.CHATS
        }
        inMemoryManager = false
        inAboutScreen = false
        if (!isExpanded) inPhoneChatDetail = true
    }

    val openSavedLibrary: () -> Unit = {
        if (!isUncensored) {
            activeSpaceWebViewId = null
            activeSpaceWebViewConvId = null
            inArenaScreen = false
            inMemoryManager = false
            inAboutScreen = false
            inSavedLibrary = true
        }
    }

    val openSpaceWebView: (String, String?) -> Unit = { spaceId, convId ->
        if (!isUncensored) {
            activeSpaceWebViewId = spaceId
            activeSpaceWebViewConvId = convId
            inArenaScreen = false
            inMemoryManager = false
            inSavedLibrary = false
            inAboutScreen = false
        }
    }

    val openSpaceTarget: (SpaceOpenTarget) -> Unit = { target ->
        if (target.openInWebView) {
            openSpaceWebView(target.spaceId, target.conversationId)
        } else {
            openChat(target.conversationId)
        }
    }

    val openSpacePreview: (String) -> Unit = { link ->
        spacesViewModel.startPreviewFromInput(link)
    }

    val openGhostChat: () -> Unit = {
        activeSpaceWebViewId = null
        activeSpaceWebViewConvId = null
        if (!inPhoneChatDetail && !isExpanded) {
            activeConversationId = null
        }
        isGhostSession = true
        inArenaScreen = false
        inSavedLibrary = false
        if (currentTab != TopDestination.CHATS) {
            tabHistory = emptyList()
            currentTab = TopDestination.CHATS
        }
        inMemoryManager = false
        inAboutScreen = false
        if (!isExpanded) inPhoneChatDetail = true
    }

    val handleGhostModeChanged: (Boolean, String?) -> Unit = { nowGhost, restoredConvId ->
        isGhostSession = nowGhost
        if (!nowGhost) {
            activeConversationId = restoredConvId
        }
    }

    val openArena: (String?) -> Unit = { preset ->
        if (!isUncensored) {
            activeSpaceWebViewId = null
            activeSpaceWebViewConvId = null
            inSavedLibrary = false
            arenaPresetModelId = preset
            inArenaScreen = true
        }
    }

    val openSettings: () -> Unit = {
        navigateToTab(TopDestination.SETTINGS)
    }

    val openModels: () -> Unit = {
        if (!isUncensored) {
            navigateToTab(TopDestination.MODELS)
        }
    }

    val openUncensored: () -> Unit = {
        navigateToTab(TopDestination.UNCENSORED)
    }

    val openChatsTab: () -> Unit = {
        navigateToTab(TopDestination.CHATS)
    }

    val clearSharedPayload: () -> Unit = {
        pendingSharedText = null
        pendingSharedUri = null
        pendingSharedUris = emptyList()
        pendingSharedMime = null
    }

    // Intercept system back button & edge swipe-back to navigate backward inside the app
    val canHandleBack = showDarkwebBoot ||
        activeSpaceWebViewId != null ||
        inSavedLibrary ||
        inArenaScreen ||
        (currentTab == TopDestination.CHATS && !isExpanded && inPhoneChatDetail) ||
        (currentTab == TopDestination.SETTINGS && (inMemoryManager || inAboutScreen)) ||
        tabHistory.isNotEmpty() ||
        currentTab != TopDestination.CHATS

    BackHandler(enabled = canHandleBack) {
        when {
            showDarkwebBoot -> onDismissDarkwebBoot()
            activeSpaceWebViewId != null -> {
                activeSpaceWebViewId = null
                activeSpaceWebViewConvId = null
            }
            inSavedLibrary -> inSavedLibrary = false
            inArenaScreen -> inArenaScreen = false
            currentTab == TopDestination.CHATS && !isExpanded && inPhoneChatDetail -> {
                inPhoneChatDetail = false
                isGhostSession = false
            }
            currentTab == TopDestination.SETTINGS && inMemoryManager -> {
                inMemoryManager = false
            }
            currentTab == TopDestination.SETTINGS && inAboutScreen -> {
                inAboutScreen = false
            }
            else -> {
                val allowedNames = visibleDestinations.mapTo(mutableSetOf()) { it.name }
                val filtered = tabHistory.filter { it in allowedNames && it != currentTab.name }
                if (filtered.isNotEmpty()) {
                    val targetName = filtered.last()
                    tabHistory = filtered.dropLast(1)
                    currentTab = runCatching { TopDestination.valueOf(targetName) }
                        .getOrDefault(TopDestination.CHATS)
                } else {
                    tabHistory = emptyList()
                    currentTab = TopDestination.CHATS
                }
            }
        }
    }

    val destinationTourModifier: (TopDestination) -> Modifier = { dest ->
        when (dest) {
            TopDestination.MODELS -> Modifier.tourSpotlightTarget(TourTargetId.TAB_MODELS)
            TopDestination.SETTINGS -> Modifier.tourSpotlightTarget(TourTargetId.TAB_SETTINGS)
            else -> Modifier
        }
    }

    val replayGuidedTourFromSettings: () -> Unit = {
        navigateToTab(TopDestination.CHATS)
    }

    val showModelsHint = ScreenHintId.MODELS_BASICS !in dismissedHintIds && !isUncensored

    CompositionLocalProvider(LocalTourSpotlightRegistry provides tourRegistry) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (isUncensored) {
            DarkwebMatrixBackground()
        }

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = if (isUncensored) {
                        DarkwebSurface.copy(alpha = 0.92f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ) {
                    visibleDestinations.forEach { dest ->
                        val selected = currentTab == dest
                        val itemColors = when {
                            isUncensored -> NavigationRailItemDefaults.colors(
                                selectedIconColor = DarkwebCrimson,
                                selectedTextColor = DarkwebCrimson,
                                indicatorColor = DarkwebBlood,
                                unselectedIconColor = DarkwebTextMuted,
                                unselectedTextColor = DarkwebTextMuted
                            )
                            dest == TopDestination.UNCENSORED && selected -> NavigationRailItemDefaults.colors(
                                selectedIconColor = DarkwebCrimsonBright,
                                selectedTextColor = DarkwebCrimson,
                                indicatorColor = DarkwebBlood.copy(alpha = 0.28f)
                            )
                            else -> NavigationRailItemDefaults.colors()
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(dest) },
                            icon = {
                                DestinationIcon(
                                    dest = dest,
                                    selected = selected,
                                    isUncensored = isUncensored
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(dest.labelRes),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = itemColors,
                            modifier = destinationTourModifier(dest)
                        )
                    }
                }
                VerticalDivider(
                    color = if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val webSpaceId = activeSpaceWebViewId
                    if (webSpaceId != null && !isUncensored) {
                        SpaceWebViewScreen(
                            spaceId = webSpaceId,
                            conversationId = activeSpaceWebViewConvId,
                            onBack = {
                                activeSpaceWebViewId = null
                                activeSpaceWebViewConvId = null
                            },
                            onConversationChanged = { activeSpaceWebViewConvId = it }
                        )
                    } else if (inSavedLibrary && !isUncensored) {
                        SavedLibraryScreen(
                            onBack = { inSavedLibrary = false },
                            onOpenConversation = openChat
                        )
                    } else if (inArenaScreen && !isUncensored) {
                        ArenaScreen(
                            presetModelId = arenaPresetModelId,
                            isWideScreen = true,
                            onBack = { inArenaScreen = false },
                            onOpenSettings = openSettings,
                            onContinueWinner = openChat
                        )
                    } else {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { AivoMotion.tabTransition(reduceMotion) },
                            label = "rail_tab_transition"
                        ) { targetTab ->
                            when (targetTab) {
                                TopDestination.CHATS -> {
                                    if (isExpanded) {
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            Box(modifier = Modifier.width(340.dp).fillMaxHeight()) {
                                                ChatsScreen(
                                                    selectedConversationId = activeConversationId,
                                                    onOpenConversation = openChat,
                                                    onOpenSpaceWebView = openSpaceWebView,
                                                    onOpenGhostChat = openGhostChat,
                                                    onOpenSavedLibrary = openSavedLibrary,
                                                    appIcon = appIcon,
                                                    isSimpleMode = isSimpleMode
                                                )
                                            }
                                            VerticalDivider(
                                                color = if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant
                                            )
                                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                                ChatScreen(
                                                    conversationId = activeConversationId,
                                                    showBackButton = false,
                                                    onBack = {},
                                                    onOpenSettings = openSettings,
                                                    onOpenModels = openModels,
                                                    onOpenSavedLibrary = openSavedLibrary,
                                                    onOpenVoiceMode = {
                                                        if (!isUncensored) {
                                                            isGhostSession = false
                                                            inVoiceConversation = true
                                                        }
                                                    },
                                                    onOpenSpaceWebView = openSpaceWebView,
                                                    onConversationCreated = { activeConversationId = it },
                                                    isGhostSession = isGhostSession,
                                                    onGhostModeChanged = handleGhostModeChanged,
                                                    initialSharedText = pendingSharedText,
                                                    initialSharedUri = pendingSharedUri,
                                                    initialSharedUris = pendingSharedUris,
                                                    initialSharedMime = pendingSharedMime,
                                                    onSharedContentConsumed = clearSharedPayload
                                                )
                                            }
                                        }
                                    } else {
                                        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                                            AnimatedContent(
                                                targetState = inPhoneChatDetail,
                                                transitionSpec = { AivoMotion.screenTransition(reduceMotion) },
                                                label = "rail_chats_to_chat_shared"
                                            ) { showChat ->
                                                CompositionLocalProvider(
                                                    LocalSharedTransitionScope provides this@SharedTransitionLayout,
                                                    LocalAnimatedVisibilityScope provides this
                                                ) {
                                                    if (showChat) {
                                                        ChatScreen(
                                                            conversationId = activeConversationId,
                                                            showBackButton = true,
                                                            onBack = {
                                                                inPhoneChatDetail = false
                                                                isGhostSession = false
                                                            },
                                                            onOpenSettings = openSettings,
                                                            onOpenModels = openModels,
                                                            onOpenSavedLibrary = openSavedLibrary,
                                                            onOpenVoiceMode = {
                                                                if (!isUncensored) {
                                                                    isGhostSession = false
                                                                    inVoiceConversation = true
                                                                }
                                                            },
                                                            onOpenSpaceWebView = openSpaceWebView,
                                                            onConversationCreated = { activeConversationId = it },
                                                            isGhostSession = isGhostSession,
                                                            onGhostModeChanged = handleGhostModeChanged,
                                                            initialSharedText = pendingSharedText,
                                                            initialSharedUri = pendingSharedUri,
                                                    initialSharedUris = pendingSharedUris,
                                                            initialSharedMime = pendingSharedMime,
                                                            onSharedContentConsumed = clearSharedPayload
                                                        )
                                                    } else {
                                                        ChatsScreen(
                                                            selectedConversationId = activeConversationId,
                                                            onOpenConversation = openChat,
                                                            onOpenSpaceWebView = openSpaceWebView,
                                                            onOpenGhostChat = openGhostChat,
                                                            onOpenSavedLibrary = openSavedLibrary,
                                                            appIcon = appIcon,
                                                            isSimpleMode = isSimpleMode
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                TopDestination.MODELS -> {
                                    if (isUncensored) {
                                        ChatsScreen(
                                            selectedConversationId = activeConversationId,
                                            onOpenConversation = openChat,
                                            onOpenSpaceWebView = openSpaceWebView,
                                            onOpenGhostChat = openGhostChat,
                                            onOpenSavedLibrary = openSavedLibrary,
                                            appIcon = appIcon,
                                            isSimpleMode = isSimpleMode
                                        )
                                    } else {
                                        ModelsScreen(
                                            activeConversationId = activeConversationId,
                                            onOpenSettings = openSettings,
                                            onOpenConversation = openChat,
                                            onOpenArena = openArena,
                                            onOpenSpaceTarget = openSpaceTarget,
                                            isSimpleMode = isSimpleMode,
                                            showOneTimeHint = showModelsHint,
                                            onDismissOneTimeHint = { onDismissHint(ScreenHintId.MODELS_BASICS) }
                                        )
                                    }
                                }
                                TopDestination.SETTINGS -> {
                                    when {
                                        inMemoryManager -> MemoryScreen(onBack = { inMemoryManager = false })
                                        inAboutScreen -> AboutScreen(
                                            appIcon = appIcon,
                                            autoUpdateCheckEnabled = autoUpdateCheckEnabled,
                                            onToggleAutoUpdateCheck = onToggleAutoUpdateCheck,
                                            onCheckForUpdatesNow = onCheckForUpdatesNow,
                                            onShowWhatsNew = onShowWhatsNew,
                                            onBack = { inAboutScreen = false }
                                        )
                                        else -> SettingsScreen(
                                            onOpenMemories = { inMemoryManager = true },
                                            onOpenSavedLibrary = openSavedLibrary,
                                            onOpenAbout = { inAboutScreen = true },
                                            onOpenUncensored = openUncensored,
                                            onOpenSpacePreview = openSpacePreview,
                                            onReplayGuidedTour = replayGuidedTourFromSettings,
                                            onPasswordChanged = { uncensoredUnlocked = false }
                                        )
                                    }
                                }
                                TopDestination.UNCENSORED -> {
                                    UncensoredScreen(
                                        isUnlocked = uncensoredUnlocked,
                                        onUnlocked = { uncensoredUnlocked = true },
                                        onLock = { uncensoredUnlocked = false },
                                        onOpenChats = openChatsTab
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val webSpaceId = activeSpaceWebViewId
            if (webSpaceId != null && !isUncensored) {
                SpaceWebViewScreen(
                    spaceId = webSpaceId,
                    conversationId = activeSpaceWebViewConvId,
                    onBack = {
                        activeSpaceWebViewId = null
                        activeSpaceWebViewConvId = null
                    },
                    onConversationChanged = { activeSpaceWebViewConvId = it }
                )
            } else if (inSavedLibrary && !isUncensored) {
                SavedLibraryScreen(
                    onBack = { inSavedLibrary = false },
                    onOpenConversation = openChat
                )
            } else if (inArenaScreen && !isUncensored) {
                ArenaScreen(
                    presetModelId = arenaPresetModelId,
                    isWideScreen = false,
                    onBack = { inArenaScreen = false },
                    onOpenSettings = openSettings,
                    onContinueWinner = openChat
                )
            } else if (currentTab == TopDestination.SETTINGS && inMemoryManager) {
                MemoryScreen(onBack = { inMemoryManager = false })
            } else if (currentTab == TopDestination.SETTINGS && inAboutScreen) {
                AboutScreen(
                    appIcon = appIcon,
                    autoUpdateCheckEnabled = autoUpdateCheckEnabled,
                    onToggleAutoUpdateCheck = onToggleAutoUpdateCheck,
                    onCheckForUpdatesNow = onCheckForUpdatesNow,
                    onShowWhatsNew = onShowWhatsNew,
                    onBack = { inAboutScreen = false }
                )
            } else {
                val showCompactChatDetail = currentTab == TopDestination.CHATS && inPhoneChatDetail
                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = showCompactChatDetail,
                        transitionSpec = { AivoMotion.screenTransition(reduceMotion) },
                        label = "compact_chats_to_chat_shared"
                    ) { inChat ->
                        CompositionLocalProvider(
                            LocalSharedTransitionScope provides this@SharedTransitionLayout,
                            LocalAnimatedVisibilityScope provides this
                        ) {
                            if (inChat) {
                                ChatScreen(
                                    conversationId = activeConversationId,
                                    showBackButton = true,
                                    onBack = {
                                        inPhoneChatDetail = false
                                        isGhostSession = false
                                    },
                                    onOpenSettings = openSettings,
                                    onOpenModels = openModels,
                                    onOpenSavedLibrary = openSavedLibrary,
                                    onOpenVoiceMode = {
                                        if (!isUncensored) {
                                            isGhostSession = false
                                            inVoiceConversation = true
                                        }
                                    },
                                    onOpenSpaceWebView = openSpaceWebView,
                                    onConversationCreated = { activeConversationId = it },
                                    isGhostSession = isGhostSession,
                                    onGhostModeChanged = handleGhostModeChanged,
                                    initialSharedText = pendingSharedText,
                                    initialSharedUri = pendingSharedUri,
                                                    initialSharedUris = pendingSharedUris,
                                    initialSharedMime = pendingSharedMime,
                                    onSharedContentConsumed = clearSharedPayload
                                )
                            } else if (floatingNavBar) {
                                val density = LocalDensity.current
                                var floatingBarHeightPx by remember { mutableIntStateOf(0) }
                                val measuredBottomPad = if (floatingBarHeightPx > 0) {
                                    with(density) { floatingBarHeightPx.toDp() } + 12.dp
                                } else {
                                    104.dp
                                }
                                Box(modifier = Modifier.fillMaxSize()) {
                                    CompactTabContent(
                                        currentTab = currentTab,
                                        isUncensored = isUncensored,
                                        isSimpleMode = isSimpleMode,
                                        showModelsHint = showModelsHint,
                                        onDismissModelsHint = { onDismissHint(ScreenHintId.MODELS_BASICS) },
                                        uncensoredUnlocked = uncensoredUnlocked,
                                        activeConversationId = activeConversationId,
                                        appIcon = appIcon,
                                        extraBottomPadding = measuredBottomPad,
                                        onOpenConversation = openChat,
                                        onOpenSpaceWebView = openSpaceWebView,
                                        onOpenSpaceTarget = openSpaceTarget,
                                        onOpenSpacePreview = openSpacePreview,
                                        onOpenGhostChat = openGhostChat,
                                        onOpenSavedLibrary = openSavedLibrary,
                                        onOpenArena = openArena,
                                        onOpenSettings = openSettings,
                                        onOpenMemories = { inMemoryManager = true },
                                        onOpenAbout = { inAboutScreen = true },
                                        onOpenUncensored = openUncensored,
                                        onOpenChatsTab = openChatsTab,
                                        onReplayGuidedTour = replayGuidedTourFromSettings,
                                        onUnlockedUncensored = { uncensoredUnlocked = true },
                                        onLockUncensored = { uncensoredUnlocked = false }
                                    )

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .onSizeChanged { floatingBarHeightPx = it.height }
                                            .navigationBarsPadding()
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        FloatingNavigationBar(
                                            destinations = visibleDestinations,
                                            currentTab = currentTab,
                                            isUncensored = isUncensored,
                                            onSelect = navigateToTab
                                        )
                                    }
                                }
                            } else {
                                Scaffold(
                                    containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
                                    bottomBar = {
                                        Column {
                                            if (isUncensored) {
                                                HorizontalDivider(thickness = 1.dp, color = DarkwebBorder)
                                            }
                                            NavigationBar(
                                                containerColor = if (isUncensored) {
                                                    DarkwebSurface.copy(alpha = 0.94f)
                                                } else {
                                                    NavigationBarDefaults.containerColor
                                                }
                                            ) {
                                                visibleDestinations.forEach { dest ->
                                                    val selected = currentTab == dest
                                                    val itemColors = when {
                                                        isUncensored -> NavigationBarItemDefaults.colors(
                                                            selectedIconColor = DarkwebCrimson,
                                                            selectedTextColor = DarkwebTextPrimary,
                                                            indicatorColor = DarkwebBlood,
                                                            unselectedIconColor = DarkwebTextMuted,
                                                            unselectedTextColor = DarkwebTextMuted
                                                        )
                                                        dest == TopDestination.UNCENSORED && selected -> NavigationBarItemDefaults.colors(
                                                            selectedIconColor = DarkwebCrimsonBright,
                                                            selectedTextColor = DarkwebCrimson,
                                                            indicatorColor = DarkwebBlood.copy(alpha = 0.28f)
                                                        )
                                                        else -> NavigationBarItemDefaults.colors()
                                                    }
                                                    NavigationBarItem(
                                                        selected = selected,
                                                        onClick = { navigateToTab(dest) },
                                                        icon = {
                                                            DestinationIcon(
                                                                dest = dest,
                                                                selected = selected,
                                                                isUncensored = isUncensored
                                                            )
                                                        },
                                                        label = {
                                                            Text(
                                                                text = stringResource(dest.labelRes),
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis,
                                                                fontSize = 11.sp
                                                            )
                                                        },
                                                        colors = itemColors,
                                                        modifier = destinationTourModifier(dest)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                ) { innerPadding ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(innerPadding)
                                    ) {
                                        CompactTabContent(
                                            currentTab = currentTab,
                                            isUncensored = isUncensored,
                                            isSimpleMode = isSimpleMode,
                                            showModelsHint = showModelsHint,
                                            onDismissModelsHint = { onDismissHint(ScreenHintId.MODELS_BASICS) },
                                            uncensoredUnlocked = uncensoredUnlocked,
                                            activeConversationId = activeConversationId,
                                            appIcon = appIcon,
                                            extraBottomPadding = 0.dp,
                                            onOpenConversation = openChat,
                                            onOpenSpaceWebView = openSpaceWebView,
                                            onOpenSpaceTarget = openSpaceTarget,
                                            onOpenSpacePreview = openSpacePreview,
                                            onOpenGhostChat = openGhostChat,
                                            onOpenSavedLibrary = openSavedLibrary,
                                            onOpenArena = openArena,
                                            onOpenSettings = openSettings,
                                            onOpenMemories = { inMemoryManager = true },
                                            onOpenAbout = { inAboutScreen = true },
                                            onOpenUncensored = openUncensored,
                                            onOpenChatsTab = openChatsTab,
                                            onReplayGuidedTour = replayGuidedTourFromSettings,
                                            onUnlockedUncensored = { uncensoredUnlocked = true },
                                            onLockUncensored = { uncensoredUnlocked = false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (inVoiceConversation && !isUncensored) {
            VoiceConversationScreen(
                conversationId = activeConversationId,
                onConversationCreated = { newId ->
                    activeConversationId = newId
                },
                onEndSession = { savedId ->
                    inVoiceConversation = false
                    if (!savedId.isNullOrBlank()) {
                        activeConversationId = savedId
                        currentTab = TopDestination.CHATS
                        isGhostSession = false
                        if (!isExpanded) inPhoneChatDetail = true
                    }
                },
                onOpenSettings = {
                    inVoiceConversation = false
                    openSettings()
                }
            )
        }

        if (isUncensored) {
            DarkwebScanlineOverlay()
        }

        // Splash shown strictly while initial preferences are loading
        AppStartupBootOverlay(
            visible = isStartupLoading && !isUncensored,
            appIcon = appIcon
        )

        // Full Aivo Dark boot sequence plays once; subsequent entries use a short transition
        if (showDarkwebBoot) {
            if (darkwebBootIsShort) {
                DarkwebQuickTransitionOverlay(
                    bootTriggerId = darkwebBootTrigger,
                    onFinished = onDismissDarkwebBoot
                )
            } else {
                DarkwebBootOverlay(
                    activeModelName = activeUncensoredModelName,
                    bootTriggerId = darkwebBootTrigger,
                    onFinished = onDismissDarkwebBoot
                )
            }
        }

        // First-launch interactive spotlight tour (short, muteable, always skippable, replayable from Settings)
        val canRenderTour = showGuidedTour &&
            !isStartupLoading &&
            !isUncensored &&
            !showDarkwebBoot &&
            currentTab == TopDestination.CHATS &&
            !inPhoneChatDetail &&
            !inVoiceConversation &&
            !inSavedLibrary &&
            !inArenaScreen &&
            activeSpaceWebViewId == null &&
            spacesState.preview == null &&
            nonSpaceShareDialog == null
        if (canRenderTour) {
            GuidedTourOverlay(
                steps = DEFAULT_GUIDED_TOUR_STEPS,
                registry = tourRegistry,
                muted = guidedTourMuted,
                onToggleMute = onToggleGuidedTourMute,
                onFinish = onCompleteGuidedTour,
                onSkip = onCompleteGuidedTour
            )
        }

        // Unified Hugging Face Space preview dialog (triggered by Share intent or Settings Add Provider)
        spacesState.preview?.let { previewState ->
            SpacePreviewDialog(
                state = previewState,
                onNameChange = spacesViewModel::updatePreviewName,
                onDescriptionChange = spacesViewModel::updatePreviewDescription,
                onForceWebViewChange = spacesViewModel::updatePreviewForceWebView,
                onTokenChange = spacesViewModel::updatePreviewToken,
                onRetry = { spacesViewModel.retryPreviewWithToken(previewState.optionalPerSpaceToken) },
                onOpenExisting = { existing ->
                    spacesViewModel.dismissPreview()
                    spacesViewModel.openSpace(existing, openSpaceTarget)
                },
                onConfirmAdd = {
                    spacesViewModel.confirmAddPreviewSpace { added ->
                        spacesViewModel.openSpace(added, openSpaceTarget)
                    }
                },
                onDismiss = spacesViewModel::dismissPreview
            )
        }

        // Clear notice when a non-Space URL is shared to Aivo, with an option to open it in chat
        nonSpaceShareDialog?.let { (url, fullText) ->
            AlertDialog(
                onDismissRequest = { nonSpaceShareDialog = null },
                title = { Text(stringResource(R.string.spaces_share_non_space_title)) },
                text = { Text(stringResource(R.string.spaces_share_non_space_body, url)) },
                confirmButton = {
                    Button(
                        onClick = {
                            nonSpaceShareDialog = null
                            pendingSharedText = fullText
                            pendingSharedUri = null
                            pendingSharedMime = "text/plain"
                            activeSpaceWebViewId = null
                            activeSpaceWebViewConvId = null
                            currentTab = TopDestination.CHATS
                            activeConversationId = null
                            isGhostSession = false
                            inArenaScreen = false
                            inMemoryManager = false
                            inAboutScreen = false
                            if (!isExpanded) inPhoneChatDetail = true
                        }
                    ) {
                        Text(stringResource(R.string.spaces_share_open_in_chat))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { nonSpaceShareDialog = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }
    }
    }
}

@Composable
private fun CompactTabContent(
    currentTab: TopDestination,
    isUncensored: Boolean,
    isSimpleMode: Boolean,
    showModelsHint: Boolean,
    onDismissModelsHint: () -> Unit,
    uncensoredUnlocked: Boolean,
    activeConversationId: String?,
    appIcon: AppIconVariant,
    extraBottomPadding: androidx.compose.ui.unit.Dp,
    onOpenConversation: (String) -> Unit,
    onOpenSpaceWebView: (String, String?) -> Unit,
    onOpenSpaceTarget: (SpaceOpenTarget) -> Unit,
    onOpenSpacePreview: (String) -> Unit,
    onOpenGhostChat: () -> Unit,
    onOpenSavedLibrary: () -> Unit,
    onOpenArena: (String?) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMemories: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUncensored: () -> Unit,
    onOpenChatsTab: () -> Unit,
    onReplayGuidedTour: () -> Unit,
    onUnlockedUncensored: () -> Unit,
    onLockUncensored: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    AnimatedContent(
        targetState = currentTab,
        transitionSpec = { AivoMotion.tabTransition(reduceMotion) },
        label = "compact_tab_transition"
    ) { tab ->
        when (tab) {
            TopDestination.CHATS -> {
                ChatsScreen(
                    selectedConversationId = activeConversationId,
                    onOpenConversation = onOpenConversation,
                    onOpenSpaceWebView = onOpenSpaceWebView,
                    onOpenGhostChat = onOpenGhostChat,
                    onOpenSavedLibrary = onOpenSavedLibrary,
                    appIcon = appIcon,
                    isSimpleMode = isSimpleMode,
                    extraBottomPadding = extraBottomPadding
                )
            }
            TopDestination.MODELS -> {
                if (isUncensored) {
                    ChatsScreen(
                        selectedConversationId = activeConversationId,
                        onOpenConversation = onOpenConversation,
                        onOpenSpaceWebView = onOpenSpaceWebView,
                        onOpenGhostChat = onOpenGhostChat,
                        onOpenSavedLibrary = onOpenSavedLibrary,
                        appIcon = appIcon,
                        isSimpleMode = isSimpleMode,
                        extraBottomPadding = extraBottomPadding
                    )
                } else {
                    ModelsScreen(
                        activeConversationId = activeConversationId,
                        onOpenSettings = onOpenSettings,
                        onOpenConversation = onOpenConversation,
                        onOpenArena = onOpenArena,
                        onOpenSpaceTarget = onOpenSpaceTarget,
                        isSimpleMode = isSimpleMode,
                        showOneTimeHint = showModelsHint,
                        onDismissOneTimeHint = onDismissModelsHint,
                        extraBottomPadding = extraBottomPadding
                    )
                }
            }
            TopDestination.SETTINGS -> {
                SettingsScreen(
                    onOpenMemories = onOpenMemories,
                    onOpenSavedLibrary = onOpenSavedLibrary,
                    onOpenAbout = onOpenAbout,
                    onOpenUncensored = onOpenUncensored,
                    onOpenSpacePreview = onOpenSpacePreview,
                    onReplayGuidedTour = onReplayGuidedTour,
                    onPasswordChanged = onLockUncensored,
                    extraBottomPadding = extraBottomPadding
                )
            }
            TopDestination.UNCENSORED -> {
                UncensoredScreen(
                    extraBottomPadding = extraBottomPadding,
                    isUnlocked = uncensoredUnlocked,
                    onUnlocked = onUnlockedUncensored,
                    onLock = onLockUncensored,
                    onOpenChats = onOpenChatsTab
                )
            }
        }
    }
}

@Composable
private fun DestinationIcon(
    dest: TopDestination,
    selected: Boolean,
    isUncensored: Boolean
) {
    val label = stringResource(dest.labelRes)
    // Keep Uncensored visually neutral until selected or Aivo Dark mode is active
    val tint = when {
        dest == TopDestination.UNCENSORED && (selected || isUncensored) -> DarkwebCrimsonBright
        else -> LocalContentColor.current
    }
    if (dest.drawableRes != null) {
        Icon(
            painter = painterResource(dest.drawableRes),
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    } else if (dest.vectorIcon != null) {
        Icon(
            imageVector = dest.vectorIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun FloatingNavigationBar(
    destinations: List<TopDestination>,
    currentTab: TopDestination,
    isUncensored: Boolean,
    onSelect: (TopDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(if (isUncensored) 10.dp else 28.dp)
    Surface(
        shape = shape,
        color = if (isUncensored) {
            DarkwebSurface.copy(alpha = 0.96f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
        },
        shadowElevation = 10.dp,
        tonalElevation = 4.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isUncensored) DarkwebCrimson.copy(alpha = 0.75f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val selected = currentTab == dest
                val itemShape = RoundedCornerShape(if (isUncensored) 6.dp else 20.dp)
                val pillColor = when {
                    !selected -> Color.Transparent
                    dest == TopDestination.UNCENSORED || isUncensored -> DarkwebBlood
                    else -> MaterialTheme.colorScheme.secondaryContainer
                }
                val contentColor = when {
                    dest == TopDestination.UNCENSORED && selected -> DarkwebCrimsonBright
                    isUncensored -> if (selected) DarkwebCrimsonBright else DarkwebTextMuted
                    selected -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val tourMod = when (dest) {
                    TopDestination.MODELS -> Modifier.tourSpotlightTarget(TourTargetId.TAB_MODELS)
                    TopDestination.SETTINGS -> Modifier.tourSpotlightTarget(TourTargetId.TAB_SETTINGS)
                    else -> Modifier
                }

                Surface(
                    shape = itemShape,
                    color = pillColor,
                    modifier = tourMod
                        .weight(1f)
                        .clip(itemShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(dest) }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (dest.drawableRes != null) {
                            Icon(
                                painter = painterResource(dest.drawableRes),
                                contentDescription = stringResource(dest.labelRes),
                                tint = contentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        } else if (dest.vectorIcon != null) {
                            Icon(
                                imageVector = dest.vectorIcon,
                                contentDescription = stringResource(dest.labelRes),
                                tint = contentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = stringResource(dest.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
