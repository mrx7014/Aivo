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
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var preferences: AppPreferences

    @Inject
    lateinit var searchChallengeCoordinator: SearchChallengeCoordinator

    @Inject
    lateinit var updateChecker: com.mrx7014.aivo.core.update.UpdateChecker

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
            val activityScope = androidx.compose.runtime.rememberCoroutineScope()

            var availableUpdate by remember { mutableStateOf<com.mrx7014.aivo.core.update.AppReleaseUpdate?>(null) }
            var showWhatsNewSheet by remember { mutableStateOf(false) }
            var checkedAutoUpdateThisSession by remember { mutableStateOf(false) }
            var evaluatedWhatsNewThisSession by remember { mutableStateOf(false) }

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

            // Show What's New once after each update (never overlapping fresh-install Guided Tour)
            LaunchedEffect(loadedSettings) {
                val loaded = loadedSettings ?: return@LaunchedEffect
                if (evaluatedWhatsNewThisSession) return@LaunchedEffect
                evaluatedWhatsNewThisSession = true
                val currentCode = BuildConfig.VERSION_CODE
                val lastSeen = loaded.lastSeenWhatsNewVersionCode
                if (lastSeen == 0 && !loaded.hasCompletedGuidedTour) {
                    preferences.setLastSeenWhatsNewVersionCode(currentCode)
                } else if (lastSeen in 1 until currentCode) {
                    showWhatsNewSheet = true
                    preferences.setLastSeenWhatsNewVersionCode(currentCode)
                }
            }

            // Daily GitHub Releases update check (at most once per 24h, can be turned off, no silent install)
            LaunchedEffect(loadedSettings?.autoUpdateCheckEnabled, loadedSettings?.lastUpdateCheckAt) {
                val loaded = loadedSettings ?: return@LaunchedEffect
                if (checkedAutoUpdateThisSession) return@LaunchedEffect
                checkedAutoUpdateThisSession = true
                if (com.mrx7014.aivo.core.update.UpdateChecker.shouldRunAutomaticCheck(
                        enabled = loaded.autoUpdateCheckEnabled,
                        lastCheckedAtMs = loaded.lastUpdateCheckAt
                    )
                ) {
                    preferences.setLastUpdateCheckAt(System.currentTimeMillis())
                    val result = updateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)
                    if (result is com.mrx7014.aivo.core.update.UpdateCheckResult.UpdateAvailable) {
                        availableUpdate = result.update
                    }
                }
            }

            val runManualUpdateCheck: () -> Unit = {
                activityScope.launch {
                    android.widget.Toast.makeText(
                        this@MainActivity,
                        getString(R.string.update_checking),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    preferences.setLastUpdateCheckAt(System.currentTimeMillis())
                    when (val result = updateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)) {
                        is com.mrx7014.aivo.core.update.UpdateCheckResult.UpdateAvailable -> {
                            availableUpdate = result.update
                        }
                        com.mrx7014.aivo.core.update.UpdateCheckResult.UpToDate -> {
                            android.widget.Toast.makeText(
                                this@MainActivity,
                                getString(R.string.update_up_to_date, BuildConfig.VERSION_NAME),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                        is com.mrx7014.aivo.core.update.UpdateCheckResult.Error -> {
                            android.widget.Toast.makeText(
                                this@MainActivity,
                                getString(R.string.update_check_failed),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }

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
                    isSimpleMode = settings.uiComplexityMode == com.mrx7014.aivo.core.preferences.UiComplexityMode.SIMPLE,
                    showGuidedTour = loadedSettings != null && !settings.hasCompletedGuidedTour && incomingAction == null && !showWhatsNewSheet,
                    guidedTourMuted = settings.guidedTourMuted,
                    dismissedHintIds = settings.dismissedHintIds,
                    autoUpdateCheckEnabled = settings.autoUpdateCheckEnabled,
                    onToggleAutoUpdateCheck = { enabled ->
                        activityScope.launch {
                            preferences.setAutoUpdateCheckEnabled(enabled)
                        }
                    },
                    onCheckForUpdatesNow = runManualUpdateCheck,
                    onShowWhatsNew = { showWhatsNewSheet = true },
                    onToggleGuidedTourMute = {
                        activityScope.launch {
                            preferences.setGuidedTourMuted(!settings.guidedTourMuted)
                        }
                    },
                    onCompleteGuidedTour = {
                        activityScope.launch {
                            preferences.setGuidedTourCompleted(true)
                        }
                    },
                    onDismissHint = { hintId ->
                        activityScope.launch {
                            preferences.dismissHint(hintId)
                        }
                    },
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

                if (showWhatsNewSheet && !settings.uncensoredMode) {
                    com.mrx7014.aivo.ui.components.WhatsNewSheet(
                        onDismiss = { showWhatsNewSheet = false }
                    )
                }

                availableUpdate?.let { update ->
                    com.mrx7014.aivo.ui.components.UpdateAvailableDialog(
                        update = update,
                        onOpenDownload = { url ->
                            runCatching {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                        onDismiss = { availableUpdate = null }
                    )
                }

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
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
                val rawText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                val combinedText = when {
                    rawText.isNotBlank() && subject.isNotBlank() && !rawText.contains(subject, ignoreCase = true) ->
                        "$subject\n$rawText"
                    rawText.isNotBlank() -> rawText
                    subject.isNotBlank() -> subject
                    else -> null
                }
                val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (streamUri == null && !combinedText.isNullOrBlank()) {
                    val spaceLink = com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
                        .extractSpaceLinkFromSharedText(combinedText)
                    if (spaceLink != null) {
                        incomingActionFlow.value = IncomingLaunchAction(
                            id = System.nanoTime(),
                            sharedSpaceLink = spaceLink.canonicalPageUrl ?: spaceLink.directUrl,
                            isExternalShortcut = true
                        )
                        return
                    }
                }
                if (!combinedText.isNullOrBlank() || streamUri != null) {
                    incomingActionFlow.value = IncomingLaunchAction(
                        id = System.nanoTime(),
                        sharedText = combinedText,
                        sharedUri = streamUri,
                        sharedUris = listOfNotNull(streamUri),
                        sharedMime = intent.type,
                        openNewChat = true,
                        isExternalShortcut = true
                    )
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.takeIf { it.isNotBlank() }
                val streamUris: List<Uri> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
                }.take(8)
                if (!text.isNullOrBlank() || streamUris.isNotEmpty()) {
                    incomingActionFlow.value = IncomingLaunchAction(
                        id = System.nanoTime(),
                        sharedText = text,
                        sharedUri = streamUris.firstOrNull(),
                        sharedUris = streamUris,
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
