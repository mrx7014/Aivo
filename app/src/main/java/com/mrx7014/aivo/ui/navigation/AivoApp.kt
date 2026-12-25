package com.mrx7014.aivo.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.ui.components.DarkwebBootOverlay
import com.mrx7014.aivo.ui.components.DarkwebMatrixBackground
import com.mrx7014.aivo.ui.components.DarkwebScanlineOverlay
import com.mrx7014.aivo.ui.screens.chat.ChatScreen
import com.mrx7014.aivo.ui.screens.chats.ChatsScreen
import com.mrx7014.aivo.ui.screens.memory.MemoryScreen
import com.mrx7014.aivo.ui.screens.models.ModelsScreen
import com.mrx7014.aivo.ui.screens.personas.PersonasScreen
import com.mrx7014.aivo.ui.screens.settings.SettingsScreen
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode

enum class TopDestination(val labelRes: Int, val icon: ImageVector) {
    CHATS(R.string.nav_chats, Icons.Rounded.Forum),
    MODELS(R.string.nav_models, Icons.Rounded.AutoAwesome),
    PERSONAS(R.string.nav_personas, Icons.Rounded.Face),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings)
}

@Composable
fun AivoApp(
    windowSizeClass: WindowSizeClass,
    showDarkwebBoot: Boolean = false,
    onDismissDarkwebBoot: () -> Unit = {}
) {
    val isUncensored = LocalUncensoredMode.current
    val visibleDestinations = if (isUncensored) {
        TopDestination.entries.filter { it != TopDestination.MODELS }
    } else {
        TopDestination.entries
    }
    val isExpanded = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded
    val useRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    var currentTab by rememberSaveable { mutableStateOf(TopDestination.CHATS) }
    var activeConversationId by rememberSaveable { mutableStateOf<String?>(null) }
    var inPhoneChatDetail by rememberSaveable { mutableStateOf(false) }
    var inMemoryManager by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isUncensored) {
        if (isUncensored && currentTab == TopDestination.MODELS) {
            currentTab = TopDestination.CHATS
        }
    }

    val openChat: (String) -> Unit = { id ->
        activeConversationId = id
        currentTab = TopDestination.CHATS
        inMemoryManager = false
        if (!isExpanded) inPhoneChatDetail = true
    }

    val openSettings: () -> Unit = {
        inPhoneChatDetail = false
        inMemoryManager = false
        currentTab = TopDestination.SETTINGS
    }

    val openModels: () -> Unit = {
        if (!isUncensored) {
            inPhoneChatDetail = false
            inMemoryManager = false
            currentTab = TopDestination.MODELS
        }
    }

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
                        NavigationRailItem(
                            selected = currentTab == dest,
                            onClick = {
                                currentTab = dest
                                inPhoneChatDetail = false
                                inMemoryManager = false
                            },
                            icon = { Icon(dest.icon, contentDescription = stringResource(dest.labelRes)) },
                            label = { Text(stringResource(dest.labelRes)) },
                            colors = if (isUncensored) {
                                NavigationRailItemDefaults.colors(
                                    selectedIconColor = DarkwebCrimson,
                                    selectedTextColor = DarkwebCrimson,
                                    indicatorColor = DarkwebBlood,
                                    unselectedIconColor = DarkwebTextMuted,
                                    unselectedTextColor = DarkwebTextMuted
                                )
                            } else {
                                NavigationRailItemDefaults.colors()
                            }
                        )
                    }
                }
                VerticalDivider(
                    color = if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        TopDestination.CHATS -> {
                            if (isExpanded) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(modifier = Modifier.width(340.dp).fillMaxHeight()) {
                                        ChatsScreen(
                                            selectedConversationId = activeConversationId,
                                            onOpenConversation = openChat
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
                                            onConversationCreated = { activeConversationId = it }
                                        )
                                    }
                                }
                            } else if (inPhoneChatDetail) {
                                ChatScreen(
                                    conversationId = activeConversationId,
                                    showBackButton = true,
                                    onBack = { inPhoneChatDetail = false },
                                    onOpenSettings = openSettings,
                                    onOpenModels = openModels,
                                    onConversationCreated = { activeConversationId = it }
                                )
                            } else {
                                ChatsScreen(
                                    selectedConversationId = activeConversationId,
                                    onOpenConversation = openChat
                                )
                            }
                        }
                        TopDestination.MODELS -> {
                            if (isUncensored) {
                                ChatsScreen(
                                    selectedConversationId = activeConversationId,
                                    onOpenConversation = openChat
                                )
                            } else {
                                ModelsScreen(
                                    activeConversationId = activeConversationId,
                                    onOpenSettings = openSettings
                                )
                            }
                        }
                        TopDestination.PERSONAS -> {
                            PersonasScreen(activeConversationId = activeConversationId)
                        }
                        TopDestination.SETTINGS -> {
                            if (inMemoryManager) {
                                MemoryScreen(onBack = { inMemoryManager = false })
                            } else {
                                SettingsScreen(onOpenMemories = { inMemoryManager = true })
                            }
                        }
                    }
                }
            }
        } else {
            if (currentTab == TopDestination.CHATS && inPhoneChatDetail) {
                ChatScreen(
                    conversationId = activeConversationId,
                    showBackButton = true,
                    onBack = { inPhoneChatDetail = false },
                    onOpenSettings = openSettings,
                    onOpenModels = openModels,
                    onConversationCreated = { activeConversationId = it }
                )
            } else if (currentTab == TopDestination.SETTINGS && inMemoryManager) {
                MemoryScreen(onBack = { inMemoryManager = false })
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
                                    NavigationBarItem(
                                        selected = currentTab == dest,
                                        onClick = {
                                            currentTab = dest
                                            inMemoryManager = false
                                        },
                                        icon = { Icon(dest.icon, contentDescription = stringResource(dest.labelRes)) },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        colors = if (isUncensored) {
                                            NavigationBarItemDefaults.colors(
                                                selectedIconColor = DarkwebCrimson,
                                                selectedTextColor = DarkwebTextPrimary,
                                                indicatorColor = DarkwebBlood,
                                                unselectedIconColor = DarkwebTextMuted,
                                                unselectedTextColor = DarkwebTextMuted
                                            )
                                        } else {
                                            NavigationBarItemDefaults.colors()
                                        }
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
                        when (currentTab) {
                            TopDestination.CHATS -> {
                                ChatsScreen(
                                    selectedConversationId = activeConversationId,
                                    onOpenConversation = openChat
                                )
                            }
                            TopDestination.MODELS -> {
                                if (isUncensored) {
                                    ChatsScreen(
                                        selectedConversationId = activeConversationId,
                                        onOpenConversation = openChat
                                    )
                                } else {
                                    ModelsScreen(
                                        activeConversationId = activeConversationId,
                                        onOpenSettings = openSettings
                                    )
                                }
                            }
                            TopDestination.PERSONAS -> {
                                PersonasScreen(activeConversationId = activeConversationId)
                            }
                            TopDestination.SETTINGS -> {
                                SettingsScreen(onOpenMemories = { inMemoryManager = true })
                            }
                        }
                    }
                }
            }
        }

        if (isUncensored) {
            DarkwebScanlineOverlay()
        }

        if (showDarkwebBoot) {
            DarkwebBootOverlay(onFinished = onDismissDarkwebBoot)
        }
    }
}
