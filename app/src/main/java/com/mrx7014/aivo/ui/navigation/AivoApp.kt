package com.mrx7014.aivo.ui.navigation

import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.ui.screens.chat.ChatScreen
import com.mrx7014.aivo.ui.screens.chats.ChatsScreen
import com.mrx7014.aivo.ui.screens.memory.MemoryScreen
import com.mrx7014.aivo.ui.screens.models.ModelsScreen
import com.mrx7014.aivo.ui.screens.personas.PersonasScreen
import com.mrx7014.aivo.ui.screens.settings.SettingsScreen

enum class TopDestination(val labelRes: Int, val icon: ImageVector) {
    CHATS(R.string.nav_chats, Icons.Rounded.Forum),
    MODELS(R.string.nav_models, Icons.Rounded.AutoAwesome),
    PERSONAS(R.string.nav_personas, Icons.Rounded.Face),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings)
}

@Composable
fun AivoApp(windowSizeClass: WindowSizeClass) {
    val isExpanded = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded
    val useRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    var currentTab by rememberSaveable { mutableStateOf(TopDestination.CHATS) }
    var activeConversationId by rememberSaveable { mutableStateOf<String?>(null) }
    var inPhoneChatDetail by rememberSaveable { mutableStateOf(false) }
    var inMemoryManager by rememberSaveable { mutableStateOf(false) }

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
        inPhoneChatDetail = false
        inMemoryManager = false
        currentTab = TopDestination.MODELS
    }

    if (useRail) {
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail {
                TopDestination.entries.forEach { dest ->
                    NavigationRailItem(
                        selected = currentTab == dest,
                        onClick = {
                            currentTab = dest
                            inPhoneChatDetail = false
                            inMemoryManager = false
                        },
                        icon = { Icon(dest.icon, contentDescription = stringResource(dest.labelRes)) },
                        label = { Text(stringResource(dest.labelRes)) }
                    )
                }
            }
            VerticalDivider()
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
                                VerticalDivider()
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
                        ModelsScreen(
                            activeConversationId = activeConversationId,
                            onOpenSettings = openSettings
                        )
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
                bottomBar = {
                    NavigationBar {
                        TopDestination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = currentTab == dest,
                                onClick = {
                                    currentTab = dest
                                    inMemoryManager = false
                                },
                                icon = { Icon(dest.icon, contentDescription = stringResource(dest.labelRes)) },
                                label = { Text(stringResource(dest.labelRes)) }
                            )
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
                            ModelsScreen(
                                activeConversationId = activeConversationId,
                                onOpenSettings = openSettings
                            )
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
}
