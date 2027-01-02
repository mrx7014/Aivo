package com.mrx7014.aivo

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.core.preferences.UserSettings
import com.mrx7014.aivo.tools.SearchChallengeCoordinator
import com.mrx7014.aivo.ui.components.SearchChallengeSheet
import com.mrx7014.aivo.ui.navigation.AivoApp
import com.mrx7014.aivo.ui.navigation.IncomingLaunchAction
import com.mrx7014.aivo.ui.theme.AivoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var preferences: AppPreferences

    @Inject
    lateinit var searchChallengeCoordinator: SearchChallengeCoordinator

    private val incomingActionFlow = MutableStateFlow<IncomingLaunchAction?>(null)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        setContent {
            val loadedSettings by preferences.settingsFlow.collectAsStateWithLifecycle(
                initialValue = null
            )
            val incomingAction by incomingActionFlow.collectAsStateWithLifecycle()
            val activeSearchChallenge by searchChallengeCoordinator.activeChallenge.collectAsStateWithLifecycle()
            val settings = loadedSettings ?: UserSettings()
            val windowSizeClass = calculateWindowSizeClass(this)

            val systemDark = isSystemInDarkTheme()
            val useDarkBars = settings.uncensoredMode || when (settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.AMOLED -> true
            }
            LaunchedEffect(useDarkBars) {
                val style = if (useDarkBars) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            // Re-lock Aivo Dark vault automatically when app moves to background
            val lifecycleOwner = LocalLifecycleOwner.current
            var backgroundLockTick by remember { mutableIntStateOf(0) }
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        backgroundLockTick++
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            var previousUncensored by remember { mutableStateOf<Boolean?>(null) }
            var previousUncensoredModelId by remember { mutableStateOf<String?>(null) }
            var initialBootDone by remember { mutableStateOf(false) }
            var showDarkwebBoot by remember { mutableStateOf(false) }
            var darkwebBootIsShort by remember { mutableStateOf(false) }
            var darkwebBootTrigger by remember { mutableIntStateOf(0) }

            val isStartupLoading = loadedSettings == null

            LaunchedEffect(
                loadedSettings?.uncensoredMode,
                loadedSettings?.activeUncensoredModelId
            ) {
                val currentSettings = loadedSettings ?: return@LaunchedEffect
                val current = currentSettings.uncensoredMode
                val currentModelId = currentSettings.activeUncensoredModelId
                val alreadyPlayedIntro = currentSettings.hasPlayedDarkBootIntro

                if (!initialBootDone) {
                    initialBootDone = true
                    if (current) {
                        darkwebBootTrigger++
                        darkwebBootIsShort = alreadyPlayedIntro
                        showDarkwebBoot = true
                        if (!alreadyPlayedIntro) {
                            preferences.setHasPlayedDarkBootIntro(true)
                        }
                    }
                } else if (previousUncensored == false && current) {
                    darkwebBootTrigger++
                    darkwebBootIsShort = alreadyPlayedIntro
                    showDarkwebBoot = true
                    if (!alreadyPlayedIntro) {
                        preferences.setHasPlayedDarkBootIntro(true)
                    }
                } else if (current && previousUncensored == true && previousUncensoredModelId != null && previousUncensoredModelId != currentModelId) {
                    darkwebBootTrigger++
                    darkwebBootIsShort = true
                    showDarkwebBoot = true
                } else if (!current) {
                    showDarkwebBoot = false
                }
                previousUncensored = current
                previousUncensoredModelId = currentModelId
            }

            // Never expose Uncensored mode or chats when launched externally from shortcuts/widget/tile.
            // Safely switch back to normal mode so the Uncensored vault stays locked & isolated.
            LaunchedEffect(loadedSettings?.uncensoredMode, incomingAction?.id) {
                val action = incomingAction ?: return@LaunchedEffect
                if (action.isExternalShortcut && loadedSettings?.uncensoredMode == true) {
                    preferences.setUncensoredMode(false)
                }
            }

            AivoTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                colorPalette = settings.colorPalette,
                uncensoredMode = settings.uncensoredMode,
                fontScale = settings.fontScale,
                dpiScale = settings.dpiScale
            ) {
                AivoApp(
                    windowSizeClass = windowSizeClass,
                    appIcon = settings.appIcon,
                    floatingNavBar = settings.floatingNavBar,
                    activeUncensoredModelName = settings.activeUncensoredModel.name,
                    autoLockOnBackground = settings.uncensoredAutoLockOnBackground,
                    backgroundLockTick = backgroundLockTick,
                    incomingAction = incomingAction,
                    onConsumeIncomingAction = { incomingActionFlow.value = null },
                    darkwebBootTrigger = darkwebBootTrigger,
                    isStartupLoading = isStartupLoading,
                    showDarkwebBoot = showDarkwebBoot,
                    darkwebBootIsShort = darkwebBootIsShort,
                    onDismissDarkwebBoot = { showDarkwebBoot = false }
                )

                activeSearchChallenge?.let { req ->
                    SearchChallengeSheet(
                        request = req,
                        onCompleted = { completed ->
                            searchChallengeCoordinator.resolveChallenge(completed)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            ACTION_OPEN_CONVERSATION -> {
                val convId = intent.getStringExtra(EXTRA_CONVERSATION_ID)?.takeIf { it.isNotBlank() }
                if (convId != null) {
                    incomingActionFlow.value = IncomingLaunchAction(
                        id = System.nanoTime(),
                        openConversationId = convId,
                        isExternalShortcut = true
                    )
                }
            }
            ACTION_QUICK_CHAT,
            ACTION_SHORTCUT_NEW_CHAT -> {
                incomingActionFlow.value = IncomingLaunchAction(
                    id = System.nanoTime(),
                    openNewChat = true,
                    isExternalShortcut = true
                )
            }
            ACTION_SHORTCUT_VOICE_CHAT -> {
                incomingActionFlow.value = IncomingLaunchAction(
                    id = System.nanoTime(),
                    openVoiceChat = true,
                    isExternalShortcut = true
                )
            }
            ACTION_SHORTCUT_PRIVATE_CHAT -> {
                incomingActionFlow.value = IncomingLaunchAction(
                    id = System.nanoTime(),
                    openPrivateChat = true,
                    isExternalShortcut = true
                )
            }
            Intent.ACTION_PROCESS_TEXT -> {
                val selected = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()?.trim()
                if (!selected.isNullOrBlank()) {
                    incomingActionFlow.value = IncomingLaunchAction(
                        id = System.nanoTime(),
                        sharedText = selected,
                        openNewChat = true,
                        isExternalShortcut = true
                    )
                }
            }
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (streamUri == null && !text.isNullOrBlank()) {
                    val spaceLink = com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
                        .extractSpaceLinkFromSharedText(text)
                    if (spaceLink != null) {
                        incomingActionFlow.value = IncomingLaunchAction(
                            id = System.nanoTime(),
                            sharedSpaceLink = spaceLink.canonicalPageUrl ?: spaceLink.directUrl,
                            isExternalShortcut = true
                        )
                        return
                    }
                    val firstUrl = com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
                        .extractFirstUrl(text)
                    if (firstUrl != null) {
                        incomingActionFlow.value = IncomingLaunchAction(
                            id = System.nanoTime(),
                            sharedText = text,
                            sharedNonSpaceUrl = firstUrl,
                            isExternalShortcut = true
                        )
                        return
                    }
                }
                if (!text.isNullOrBlank() || streamUri != null) {
                    incomingActionFlow.value = IncomingLaunchAction(
                        id = System.nanoTime(),
                        sharedText = text,
                        sharedUri = streamUri,
                        sharedMime = intent.type,
                        openNewChat = true,
                        isExternalShortcut = true
                    )
                }
            }
        }
    }

    companion object {
        const val ACTION_QUICK_CHAT = "com.mrx7014.aivo.ACTION_QUICK_CHAT"
        const val ACTION_SHORTCUT_NEW_CHAT = "com.mrx7014.aivo.ACTION_SHORTCUT_NEW_CHAT"
        const val ACTION_SHORTCUT_VOICE_CHAT = "com.mrx7014.aivo.ACTION_SHORTCUT_VOICE_CHAT"
        const val ACTION_SHORTCUT_PRIVATE_CHAT = "com.mrx7014.aivo.ACTION_SHORTCUT_PRIVATE_CHAT"
        const val ACTION_OPEN_CONVERSATION = "com.mrx7014.aivo.ACTION_OPEN_CONVERSATION"
        const val EXTRA_CONVERSATION_ID = "com.mrx7014.aivo.EXTRA_CONVERSATION_ID"
    }
}
