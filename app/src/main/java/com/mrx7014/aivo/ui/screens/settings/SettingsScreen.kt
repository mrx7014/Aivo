package com.mrx7014.aivo.ui.screens.settings

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.BuildConfig
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.AppColorPalette
import com.mrx7014.aivo.core.preferences.AppIconVariant
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.core.voice.VoiceController
import com.mrx7014.aivo.data.remote.DiscoveredLocalServer
import com.mrx7014.aivo.domain.model.HealthStatus
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.ui.components.AivoIconPreview
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.components.ProviderEditorDialog
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import com.mrx7014.aivo.ui.theme.paletteSwatchColors
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SettingsSubScreen {
    PROVIDERS,
    USAGE,
    APPEARANCE,
    VOICE,
    MEMORY_PRIVACY,
    UNCENSORED_LOCK
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onOpenMemories: (() -> Unit)? = null,
    onOpenSavedLibrary: (() -> Unit)? = null,
    onOpenAbout: (() -> Unit)? = null,
    onOpenUncensored: (() -> Unit)? = null,
    onPasswordChanged: (() -> Unit)? = null,
    onOpenSpacePreview: ((String) -> Unit)? = null,
    onReplayGuidedTour: (() -> Unit)? = null,
    extraBottomPadding: Dp = 0.dp,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isUncensored = LocalUncensoredMode.current
    val reduceMotion = com.mrx7014.aivo.ui.components.LocalReduceMotion.current
    val context = LocalContext.current
    val resources = LocalResources.current

    var currentSubScreen by rememberSaveable { mutableStateOf<SettingsSubScreen?>(null) }

    // If entering Aivo Dark while inside Providers or Usage sub-screen, return cleanly to Settings home
    LaunchedEffect(isUncensored) {
        if (isUncensored && (currentSubScreen == SettingsSubScreen.PROVIDERS || currentSubScreen == SettingsSubScreen.USAGE)) {
            currentSubScreen = null
        }
    }

    BackHandler(enabled = currentSubScreen != null) {
        currentSubScreen = null
    }

    var editingProvider by remember { mutableStateOf<ProviderConfig?>(null) }
    var prefillLanServer by remember { mutableStateOf<DiscoveredLocalServer?>(null) }
    var showProviderDialog by remember { mutableStateOf(false) }
    var presetForNewProvider by remember { mutableStateOf(ProviderPreset.OPENROUTER) }
    var showUncensoredPasswordDialog by remember { mutableStateOf(false) }
    var showPersonasSheet by remember { mutableStateOf(false) }

    // Encrypted Backup (.aivo-backup), Auto Weekly Backup, ChatGPT Import & Crash Log state
    var showBackupExportDialog by remember { mutableStateOf(false) }
    var showAutoBackupPassphraseDialog by remember { mutableStateOf(false) }
    var isRunningAutoBackup by remember { mutableStateOf(false) }
    var showCrashLogSheet by remember { mutableStateOf(false) }
    var pendingChatGptPreview by remember { mutableStateOf<com.mrx7014.aivo.core.backup.ChatGptImportPreview?>(null) }
    var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingImportBytes by remember { mutableStateOf<ByteArray?>(null) }

    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            runCatching {
                val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            viewModel.setAutoBackupFolderUri(treeUri.toString())
        }
    }

    val chatGptImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                viewModel.previewChatGptExport(bytes) { res ->
                    res.fold(
                        onSuccess = { preview ->
                            if (preview.conversations.isEmpty()) {
                                Toast.makeText(context, resources.getString(R.string.chatgpt_import_empty), Toast.LENGTH_LONG).show()
                            } else {
                                pendingChatGptPreview = preview
                            }
                        },
                        onFailure = {
                            Toast.makeText(context, resources.getString(R.string.chatgpt_import_failed), Toast.LENGTH_LONG).show()
                        }
                    )
                }
            } else {
                Toast.makeText(context, resources.getString(R.string.chatgpt_import_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val bytes = pendingExportBytes
        pendingExportBytes = null
        if (uri != null && bytes != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                true
            }.getOrDefault(false)
            Toast.makeText(
                context,
                if (ok) resources.getString(R.string.backup_export_success)
                else resources.getString(R.string.backup_export_failed),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                pendingImportBytes = bytes
            } else {
                Toast.makeText(context, resources.getString(R.string.backup_import_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val subScreenTitle = when (currentSubScreen) {
        SettingsSubScreen.PROVIDERS -> stringResource(R.string.settings_cat_providers)
        SettingsSubScreen.USAGE -> stringResource(R.string.settings_usage_title)
        SettingsSubScreen.APPEARANCE -> stringResource(R.string.settings_cat_appearance)
        SettingsSubScreen.VOICE -> stringResource(R.string.settings_cat_voice)
        SettingsSubScreen.MEMORY_PRIVACY -> stringResource(R.string.settings_cat_memory_privacy)
        SettingsSubScreen.UNCENSORED_LOCK -> stringResource(R.string.settings_cat_uncensored_lock)
        null -> stringResource(R.string.settings_title)
    }

    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = if (isUncensored) {
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = DarkwebSurface.copy(alpha = 0.88f)
                    )
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                navigationIcon = {
                    if (currentSubScreen != null) {
                        IconButton(onClick = { currentSubScreen = null }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    }
                },
                title = {
                    if (isUncensored) {
                        Column {
                            Text(
                                text = stringResource(R.string.aivo_dark_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = DarkwebCrimson
                            )
                            Text(
                                text = subScreenTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkwebCrimsonBright.copy(alpha = 0.85f)
                            )
                        }
                    } else {
                        Text(subScreenTitle)
                    }
                }
            )
        }
    ) { innerPadding ->
        val listContentPadding = PaddingValues(
            start = 16.dp,
            top = 12.dp,
            end = 16.dp,
            bottom = 24.dp + extraBottomPadding
        )

        androidx.compose.animation.AnimatedContent(
            targetState = currentSubScreen,
            transitionSpec = { com.mrx7014.aivo.ui.components.AivoMotion.screenTransition(reduceMotion) },
            label = "settings_subscreen_transition"
        ) { targetSubScreen ->
            when (targetSubScreen) {
                null -> SettingsHomeList(
                    state = state,
                    isUncensored = isUncensored,
                    innerPadding = innerPadding,
                    contentPadding = listContentPadding,
                    onUiModeChange = viewModel::setUiComplexityMode,
                    onOpenSubScreen = { currentSubScreen = it },
                    onOpenPersonas = { showPersonasSheet = true },
                    onOpenSavedLibrary = onOpenSavedLibrary,
                    onReplayGuidedTour = {
                        viewModel.replayGuidedTour()
                        onReplayGuidedTour?.invoke()
                    },
                    onOpenAbout = onOpenAbout,
                    onOpenUncensored = onOpenUncensored
                )

                SettingsSubScreen.PROVIDERS -> ProvidersSubScreen(
                    state = state,
                    innerPadding = innerPadding,
                    contentPadding = listContentPadding,
                    onAddProvider = {
                        editingProvider = null
                        prefillLanServer = null
                        presetForNewProvider = ProviderPreset.OPENROUTER
                        showProviderDialog = true
                    },
                    onScanLan = viewModel::scanLocalNetwork,
                    onAddLanServer = { srv ->
                        editingProvider = null
                        prefillLanServer = srv
                        presetForNewProvider = ProviderPreset.CUSTOM
                        showProviderDialog = true
                    },
                    onEditProvider = { provider ->
                        editingProvider = provider
                        prefillLanServer = null
                        presetForNewProvider = provider.preset
                        showProviderDialog = true
                    },
                    onSetActive = viewModel::setActiveProvider,
                    onTestProvider = viewModel::checkProviderHealth,
                    onDeleteProvider = viewModel::deleteProvider
                )

                SettingsSubScreen.USAGE -> UsageSubScreen(
                    summary = state.usageSummary,
                    selectedRange = state.usageRange,
                    providers = state.providers,
                    innerPadding = innerPadding,
                    contentPadding = listContentPadding,
                    onSelectRange = viewModel::selectUsageRange,
                    onSaveDailyLimit = viewModel::setProviderDailyLimits,
                    onResetUsage = {
                        viewModel.resetUsageCounters()
                        Toast.makeText(context, resources.getString(R.string.usage_reset_done), Toast.LENGTH_SHORT).show()
                    }
                )

                SettingsSubScreen.APPEARANCE -> AppearanceSubScreen(
                    state = state,
                    isUncensored = isUncensored,
                    innerPadding = innerPadding,
                    contentPadding = listContentPadding,
                    onThemeModeChange = viewModel::setThemeMode,
                    onDynamicColorChange = viewModel::setDynamicColor,
                    onPaletteChange = viewModel::setColorPalette,
                    onFloatingNavChange = viewModel::setFloatingNavBar,
                    onFollowUpSuggestionsChange = viewModel::setFollowUpSuggestionsEnabled,
                    onLanguageChange = viewModel::setAppLanguage,
                    onFontScaleChange = viewModel::setFontScale,
                    onApplyDpiScale = viewModel::setDpiScale,
                    onSelectAppIcon = { variant -> viewModel.setAppIcon(context, variant) }
                )

                SettingsSubScreen.VOICE -> VoiceSubScreen(
                    state = state,
                    isUncensored = isUncensored,
                    innerPadding = innerPadding,
                    contentPadding = listContentPadding,
                    onVoiceLanguageChange = viewModel::setVoiceLanguage,
                    onVoiceEngineChange = viewModel::setVoiceEngineComponent,
                    onAutoSpeakChange = viewModel::setAutoSpeakReplies
                )

                SettingsSubScreen.MEMORY_PRIVACY -> MemoryPrivacySubScreen(
                    state = state,
                    isUncensored = isUncensored,
                    isRunningAutoBackup = isRunningAutoBackup,
                    innerPadding = innerPadding,
                    contentPadding = listContentPadding,
                    onOpenMemories = onOpenMemories,
                    onExportBackup = { showBackupExportDialog = true },
                    onImportBackup = { importBackupLauncher.launch(arrayOf("*/*")) },
                    onToggleAutoBackup = { enabled ->
                        viewModel.setAutoBackupEnabled(context, enabled)
                    },
                    onChooseAutoBackupFolder = {
                        autoBackupFolderLauncher.launch(null)
                    },
                    onOpenAutoBackupPassphrase = {
                        showAutoBackupPassphraseDialog = true
                    },
                    onSelectAutoBackupRetention = viewModel::setAutoBackupRetentionCount,
                    onRunAutoBackupNow = {
                        if (!isRunningAutoBackup) {
                            isRunningAutoBackup = true
                            viewModel.runAutoBackupNow(context) { res ->
                                isRunningAutoBackup = false
                                res.fold(
                                    onSuccess = {
                                        Toast.makeText(
                                            context,
                                            resources.getString(R.string.auto_backup_run_success),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    onFailure = {
                                        Toast.makeText(
                                            context,
                                            resources.getString(R.string.auto_backup_run_failed),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                )
                            }
                        }
                    },
                    onImportChatGpt = {
                        chatGptImportLauncher.launch(arrayOf("*/*"))
                    },
                    onToggleDataSaver = viewModel::setDataSaverEnabled,
                    onOpenCrashLogs = {
                        showCrashLogSheet = true
                    }
                )

                SettingsSubScreen.UNCENSORED_LOCK -> UncensoredLockSubScreen(
                    state = state,
                    isUncensored = isUncensored,
                    innerPadding = innerPadding,
                    contentPadding = listContentPadding,
                    onOpenPasswordDialog = { showUncensoredPasswordDialog = true },
                    onToggleBiometric = viewModel::setUncensoredBiometricEnabled,
                    onToggleAutoLock = viewModel::setUncensoredAutoLockOnBackground,
                    onOpenUncensored = onOpenUncensored
                )
            }
        }
    }

    if (showBackupExportDialog) {
        BackupPassphraseDialog(
            isExport = true,
            onDismiss = { showBackupExportDialog = false },
            onConfirm = { passphrase ->
                showBackupExportDialog = false
                viewModel.exportEncryptedBackup(passphrase) { res ->
                    res.fold(
                        onSuccess = { bytes ->
                            pendingExportBytes = bytes
                            exportBackupLauncher.launch("aivo_backup_${System.currentTimeMillis()}.aivo-backup")
                        },
                        onFailure = {
                            Toast.makeText(context, resources.getString(R.string.backup_export_failed), Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        )
    }

    if (showAutoBackupPassphraseDialog) {
        BackupPassphraseDialog(
            isExport = true,
            onDismiss = { showAutoBackupPassphraseDialog = false },
            onConfirm = { passphrase ->
                showAutoBackupPassphraseDialog = false
                viewModel.setAutoBackupPassphrase(passphrase)
                Toast.makeText(
                    context,
                    resources.getString(R.string.auto_backup_passphrase_saved),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    pendingChatGptPreview?.let { preview ->
        ChatGptImportPreviewDialog(
            preview = preview,
            onConfirm = { skipDuplicates ->
                pendingChatGptPreview = null
                viewModel.confirmChatGptImport(preview, skipDuplicates) { res ->
                    res.fold(
                        onSuccess = { result ->
                            Toast.makeText(
                                context,
                                resources.getString(
                                    R.string.chatgpt_import_success,
                                    result.importedConversations,
                                    result.importedMessages
                                ),
                                Toast.LENGTH_LONG
                            ).show()
                        },
                        onFailure = {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.chatgpt_import_failed),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    )
                }
            },
            onDismiss = { pendingChatGptPreview = null }
        )
    }

    if (showCrashLogSheet) {
        CrashLogSheet(onDismiss = { showCrashLogSheet = false })
    }

    pendingImportBytes?.let { rawBytes ->
        BackupPassphraseDialog(
            isExport = false,
            onDismiss = { pendingImportBytes = null },
            onConfirm = { passphrase ->
                pendingImportBytes = null
                viewModel.importEncryptedBackup(rawBytes, passphrase) { res ->
                    res.fold(
                        onSuccess = { summary ->
                            Toast.makeText(
                                context,
                                resources.getString(
                                    R.string.backup_import_success,
                                    summary.conversationsCount,
                                    summary.messagesCount,
                                    summary.foldersCount
                                ),
                                Toast.LENGTH_LONG
                            ).show()
                        },
                        onFailure = {
                            Toast.makeText(context, resources.getString(R.string.backup_import_wrong_password), Toast.LENGTH_LONG).show()
                        }
                    )
                }
            }
        )
    }

    if (showUncensoredPasswordDialog) {
        UncensoredPasswordDialog(
            hasExistingPassword = state.settings.hasUncensoredPassword,
            savedQuestionId = state.settings.uncensoredRecoveryQuestionId,
            biometricEnabled = state.settings.uncensoredBiometricEnabled,
            autoLockOnBackground = state.settings.uncensoredAutoLockOnBackground,
            onToggleBiometric = viewModel::setUncensoredBiometricEnabled,
            onToggleAutoLock = viewModel::setUncensoredAutoLockOnBackground,
            onVerifyCurrent = { candidate, cb -> viewModel.verifyUncensoredPassword(candidate, cb) },
            onResetWithAnswer = { answer, newPass, cb ->
                viewModel.resetUncensoredPasswordWithAnswer(answer, newPass) { ok ->
                    if (ok) onPasswordChanged?.invoke()
                    cb(ok)
                }
            },
            onSavePassword = { pass, question, answer ->
                viewModel.setUncensoredPassword(pass, question, answer)
                onPasswordChanged?.invoke()
            },
            onClearPassword = {
                viewModel.clearUncensoredPassword()
                onPasswordChanged?.invoke()
            },
            onDismiss = { showUncensoredPasswordDialog = false }
        )
    }

    if (showProviderDialog && !isUncensored) {
        val liveEditingProvider = editingProvider?.let { ed ->
            state.providers.firstOrNull { it.id == ed.id } ?: ed
        }
        val initialProvider = liveEditingProvider ?: prefillLanServer?.let { srv ->
            ProviderConfig(
                id = "",
                name = srv.displayName,
                preset = ProviderPreset.CUSTOM,
                baseUrl = srv.baseUrl,
                defaultModel = srv.models.firstOrNull().orEmpty(),
                hasApiKey = false
            )
        }
        ProviderEditorDialog(
            initial = initialProvider,
            initialPreset = presetForNewProvider,
            defaultPriority = state.providers.size,
            onAddNamedApiKey = liveEditingProvider?.id?.takeIf { it.isNotBlank() }?.let { pid ->
                { label, rawKey -> viewModel.addNamedApiKey(pid, label, rawKey) }
            },
            onSwitchNamedApiKey = liveEditingProvider?.id?.takeIf { it.isNotBlank() }?.let { pid ->
                { keyId -> viewModel.switchActiveApiKey(pid, keyId) }
            },
            onDeleteNamedApiKey = liveEditingProvider?.id?.takeIf { it.isNotBlank() }?.let { pid ->
                { keyId -> viewModel.deleteNamedApiKey(pid, keyId) }
            },
            onDismiss = {
                showProviderDialog = false
                prefillLanServer = null
            },
            onTest = { preset, rawUrl, modelId, apiKeyInput, apiKeyTouched, customName, cb ->
                viewModel.testProviderConnection(
                    existingProviderId = editingProvider?.id,
                    preset = preset,
                    rawUrl = rawUrl,
                    modelId = modelId,
                    apiKeyInput = apiKeyInput,
                    apiKeyTouched = apiKeyTouched,
                    customName = customName,
                    onResult = cb
                )
            },
            onSave = { name, preset, baseUrl, newKey, defaultModel, fallbackEnabled, priority ->
                viewModel.saveProvider(
                    id = editingProvider?.id,
                    name = name,
                    preset = preset,
                    baseUrl = baseUrl,
                    newApiKey = newKey,
                    defaultModel = defaultModel,
                    fallbackEnabled = fallbackEnabled,
                    priority = priority,
                    setAsActive = editingProvider == null && state.providers.isEmpty()
                )
                showProviderDialog = false
                prefillLanServer = null
            },
            onOpenSpacePreview = onOpenSpacePreview?.let { cb ->
                { spaceLink ->
                    showProviderDialog = false
                    prefillLanServer = null
                    cb(spaceLink)
                }
            }
        )
    }

    if (showPersonasSheet && !isUncensored) {
        com.mrx7014.aivo.ui.screens.personas.PersonasSheet(
            personas = state.personas,
            activePersonaId = state.settings.activePersonaId,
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
}

@Composable
private fun SettingsHomeList(
    state: SettingsUiState,
    isUncensored: Boolean,
    innerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onUiModeChange: (com.mrx7014.aivo.core.preferences.UiComplexityMode) -> Unit,
    onOpenSubScreen: (SettingsSubScreen) -> Unit,
    onOpenPersonas: () -> Unit,
    onOpenSavedLibrary: (() -> Unit)?,
    onReplayGuidedTour: () -> Unit,
    onOpenAbout: (() -> Unit)?,
    onOpenUncensored: (() -> Unit)?
) {
    val isSimpleMode = state.settings.uiComplexityMode == com.mrx7014.aivo.core.preferences.UiComplexityMode.SIMPLE
    val activeProvider = state.providers.firstOrNull { it.id == state.settings.activeProviderId }
        ?: state.providers.firstOrNull()
    val providersSubtitle = if (state.providers.isEmpty()) {
        stringResource(R.string.settings_cat_providers_empty)
    } else {
        stringResource(
            R.string.settings_cat_providers_summary,
            state.providers.size,
            activeProvider?.name.orEmpty()
        )
    }
    val themeName = when (state.settings.themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
        ThemeMode.AMOLED -> stringResource(R.string.settings_theme_amoled)
    }
    val appearanceSubtitle = "$themeName · ${(state.settings.fontScale * 100f).roundToInt()}%"
    val voiceLangLabel = when (state.settings.voiceLanguage) {
        "ar-EG", "ar" -> stringResource(R.string.settings_language_ar)
        "en-US", "en" -> stringResource(R.string.settings_language_en)
        else -> stringResource(R.string.settings_voice_auto)
    }
    val lockSubtitle = stringResource(
        if (state.settings.hasUncensoredPassword) R.string.settings_cat_lock_protected
        else R.string.settings_cat_lock_unprotected
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isUncensored) {
            item {
                AivoDarkSettingsBanner(onOpenUncensored = onOpenUncensored)
            }
        }

        // Simple / Advanced interface mode switcher (never deletes data when hiding advanced tools)
        if (!isUncensored) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_mode_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val modes = listOf(
                                com.mrx7014.aivo.core.preferences.UiComplexityMode.SIMPLE to R.string.settings_mode_simple,
                                com.mrx7014.aivo.core.preferences.UiComplexityMode.ADVANCED to R.string.settings_mode_advanced
                            )
                            modes.forEachIndexed { idx, (mode, labelRes) ->
                                SegmentedButton(
                                    selected = state.settings.uiComplexityMode == mode,
                                    onClick = { onUiModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = modes.size
                                    )
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(
                                if (isSimpleMode) R.string.settings_mode_simple_desc
                                else R.string.settings_mode_advanced_desc
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (!isUncensored) {
            item {
                SettingsCategoryRow(
                    icon = Icons.Rounded.Hub,
                    title = stringResource(R.string.settings_cat_providers),
                    subtitle = providersSubtitle,
                    isUncensored = false,
                    onClick = { onOpenSubScreen(SettingsSubScreen.PROVIDERS) }
                )
            }
            if (!isSimpleMode) {
                item {
                    SettingsCategoryRow(
                        icon = Icons.Rounded.Face,
                        title = stringResource(R.string.personas_title),
                        subtitle = state.personas.firstOrNull { it.id == state.settings.activePersonaId }?.name
                            ?: stringResource(R.string.personas_subtitle),
                        isUncensored = false,
                        onClick = onOpenPersonas
                    )
                }
                item {
                    SettingsCategoryRow(
                        icon = Icons.Rounded.BarChart,
                        title = stringResource(R.string.settings_usage_title),
                        subtitle = stringResource(R.string.settings_usage_subtitle),
                        isUncensored = false,
                        onClick = { onOpenSubScreen(SettingsSubScreen.USAGE) }
                    )
                }
                if (onOpenSavedLibrary != null) {
                    item {
                        SettingsCategoryRow(
                            icon = Icons.Rounded.Bookmarks,
                            title = stringResource(R.string.saved_library_title),
                            subtitle = stringResource(R.string.saved_library_subtitle),
                            isUncensored = false,
                            onClick = onOpenSavedLibrary
                        )
                    }
                }
            }
        }

        item {
            SettingsCategoryRow(
                icon = Icons.Rounded.Palette,
                title = stringResource(R.string.settings_cat_appearance),
                subtitle = appearanceSubtitle,
                isUncensored = isUncensored,
                onClick = { onOpenSubScreen(SettingsSubScreen.APPEARANCE) }
            )
        }

        item {
            SettingsCategoryRow(
                icon = Icons.Rounded.Mic,
                title = stringResource(R.string.settings_cat_voice),
                subtitle = voiceLangLabel,
                isUncensored = isUncensored,
                onClick = { onOpenSubScreen(SettingsSubScreen.VOICE) }
            )
        }

        if (!isSimpleMode) {
            item {
                SettingsCategoryRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.settings_cat_memory_privacy),
                    subtitle = stringResource(R.string.settings_cat_memory_privacy_subtitle),
                    isUncensored = isUncensored,
                    onClick = { onOpenSubScreen(SettingsSubScreen.MEMORY_PRIVACY) }
                )
            }

            item {
                SettingsCategoryRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.settings_cat_uncensored_lock),
                    subtitle = lockSubtitle,
                    isUncensored = isUncensored,
                    onClick = { onOpenSubScreen(SettingsSubScreen.UNCENSORED_LOCK) }
                )
            }
        }

        if (!isUncensored) {
            item {
                SettingsCategoryRow(
                    icon = Icons.Rounded.Restore,
                    title = stringResource(R.string.settings_replay_tour_title),
                    subtitle = stringResource(R.string.settings_replay_tour_subtitle),
                    isUncensored = false,
                    onClick = onReplayGuidedTour
                )
            }
        }

        if (onOpenAbout != null) {
            item {
                Card(
                    shape = if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAbout)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AivoIconPreview(
                            variant = if (isUncensored) AppIconVariant.XORTRON_CREST else state.settings.appIcon,
                            size = 40.dp,
                            cornerRadius = if (isUncensored) 6.dp else 12.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_about_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = stringResource(R.string.settings_about_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isUncensored: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(if (isUncensored) 6.dp else 14.dp),
                color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProvidersSubScreen(
    state: SettingsUiState,
    innerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onAddProvider: () -> Unit,
    onScanLan: () -> Unit,
    onAddLanServer: (DiscoveredLocalServer) -> Unit,
    onEditProvider: (ProviderConfig) -> Unit,
    onSetActive: (String) -> Unit,
    onTestProvider: (String) -> Unit,
    onDeleteProvider: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.providers.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.chat_no_provider_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.chat_no_provider_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        state.providers.forEachIndexed { index, provider ->
                            CompactProviderRow(
                                provider = provider,
                                isActive = provider.id == state.settings.activeProviderId,
                                isChecking = provider.id in state.checkingProviderIds,
                                onEdit = { onEditProvider(provider) },
                                onSetActive = { onSetActive(provider.id) },
                                onTest = { onTestProvider(provider.id) },
                                onDelete = { onDeleteProvider(provider.id) }
                            )
                            if (index < state.providers.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }

        // "Add provider" button directly above "Scan Local Network"
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onAddProvider,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_add_provider))
                }

                OutlinedButton(
                    onClick = onScanLan,
                    enabled = !state.isScanningLan,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.isScanningLan) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.lan_scan_scanning))
                    } else {
                        Icon(Icons.Rounded.Lan, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.lan_scan_button))
                    }
                }

                Text(
                    text = stringResource(R.string.settings_keystore_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.gemini_grounding_billing_settings_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.gemini_grounding_billing_settings_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (state.discoveredServers.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.lan_scan_found_title, state.discoveredServers.size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        state.discoveredServers.forEach { srv ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = srv.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = srv.baseUrl + (srv.models.firstOrNull()?.let { " · $it" }.orEmpty()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { onAddLanServer(srv) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(stringResource(R.string.lan_scan_add_action))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (state.hasScannedLan && !state.isScanningLan) {
            item {
                Text(
                    text = stringResource(R.string.lan_scan_none_found),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CompactProviderRow(
    provider: ProviderConfig,
    isActive: Boolean,
    isChecking: Boolean,
    onEdit: () -> Unit,
    onSetActive: () -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val friendlyModel = remember(provider.defaultModel, provider.preset) {
        val raw = provider.defaultModel.ifBlank { provider.preset.suggestedDefaultModel }
        FriendlyModelName.format(raw)
    }
    val statusDotColor = when (provider.healthStatus) {
        HealthStatus.HEALTHY -> Color(0xFF22C55E)
        HealthStatus.DEGRADED -> Color(0xFFF59E0B)
        HealthStatus.ERROR -> MaterialTheme.colorScheme.error
        HealthStatus.UNKNOWN -> MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ProviderLogoBadge(preset = provider.preset, size = 34.dp)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = provider.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isActive) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = stringResource(R.string.settings_provider_active_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isChecking) {
                    CircularWavyProgressIndicator(modifier = Modifier.size(12.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                }
                Text(
                    text = friendlyModel.ifBlank { provider.baseUrl },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.settings_provider_more_options)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                if (!isActive) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Check, contentDescription = null) },
                        text = { Text(stringResource(R.string.settings_provider_set_active)) },
                        onClick = {
                            menuExpanded = false
                            onSetActive()
                        }
                    )
                }
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.HealthAndSafety, contentDescription = null) },
                    text = { Text(stringResource(R.string.action_test)) },
                    onClick = {
                        menuExpanded = false
                        onTest()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    text = {
                        Text(
                            stringResource(R.string.action_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSubScreen(
    state: SettingsUiState,
    isUncensored: Boolean,
    innerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onPaletteChange: (AppColorPalette) -> Unit,
    onFloatingNavChange: (Boolean) -> Unit,
    onFollowUpSuggestionsChange: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onApplyDpiScale: (Float) -> Unit,
    onSelectAppIcon: (AppIconVariant) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!isUncensored) {
                        Text(
                            text = stringResource(R.string.settings_theme_mode),
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                ThemeMode.SYSTEM to R.string.settings_theme_system,
                                ThemeMode.LIGHT to R.string.settings_theme_light,
                                ThemeMode.DARK to R.string.settings_theme_dark,
                                ThemeMode.AMOLED to R.string.settings_theme_amoled
                            ).forEach { (mode, labelRes) ->
                                FilterChip(
                                    selected = state.settings.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(stringResource(labelRes)) }
                                )
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_dynamic_color),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = state.settings.dynamicColor,
                                    onCheckedChange = onDynamicColorChange
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_color_palette),
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val paletteLabels = mapOf(
                                AppColorPalette.TEAL to R.string.palette_teal,
                                AppColorPalette.VIOLET to R.string.palette_violet,
                                AppColorPalette.CORAL to R.string.palette_coral,
                                AppColorPalette.AMBER to R.string.palette_amber,
                                AppColorPalette.EMERALD to R.string.palette_emerald,
                                AppColorPalette.COBALT to R.string.palette_cobalt
                            )
                            AppColorPalette.entries.forEach { palette ->
                                val selected = !state.settings.dynamicColor && state.settings.colorPalette == palette
                                val (primarySwatch, secondarySwatch) = paletteSwatchColors(palette)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = if (selected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else null,
                                    modifier = Modifier.clickable { onPaletteChange(palette) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(listOf(primarySwatch, secondarySwatch))
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = stringResource(paletteLabels[palette] ?: R.string.palette_teal),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_floating_nav),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = stringResource(R.string.settings_floating_nav_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = state.settings.floatingNavBar,
                            onCheckedChange = onFloatingNavChange
                        )
                    }

                    if (!isUncensored) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_followups_title),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = stringResource(R.string.settings_followups_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = state.settings.followUpSuggestionsEnabled,
                                onCheckedChange = onFollowUpSuggestionsChange
                            )
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "system" to R.string.settings_language_system,
                            "en" to R.string.settings_language_en,
                            "ar" to R.string.settings_language_ar
                        ).forEach { (tag, labelRes) ->
                            FilterChip(
                                selected = state.settings.appLanguage == tag,
                                onClick = { onLanguageChange(tag) },
                                label = { Text(stringResource(labelRes)) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.settings_section_display))
            Spacer(modifier = Modifier.height(8.dp))
            DisplayScalingCard(
                currentFontScale = state.settings.fontScale,
                currentDpiScale = state.settings.dpiScale,
                isUncensored = isUncensored,
                onFontScaleChange = onFontScaleChange,
                onApplyDpiScale = onApplyDpiScale
            )
        }

        item {
            SectionHeader(title = stringResource(R.string.settings_section_app_icon))
            Spacer(modifier = Modifier.height(8.dp))
            AppIconPickerCard(
                selectedIcon = state.settings.appIcon,
                isUncensored = isUncensored,
                onSelectIcon = onSelectAppIcon
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceSubScreen(
    state: SettingsUiState,
    isUncensored: Boolean,
    innerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onVoiceLanguageChange: (String) -> Unit,
    onVoiceEngineChange: (String) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val availableEngines = remember(context) { VoiceController.discoverRecognitionEngines(context) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_voice_language),
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "auto" to R.string.settings_voice_auto,
                            "en-US" to R.string.settings_language_en,
                            "ar-EG" to R.string.settings_language_ar
                        ).forEach { (code, labelRes) ->
                            FilterChip(
                                selected = state.settings.voiceLanguage == code,
                                onClick = { onVoiceLanguageChange(code) },
                                label = { Text(stringResource(labelRes)) }
                            )
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_voice_auto_speak),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = state.settings.autoSpeakReplies,
                            onCheckedChange = onAutoSpeakChange
                        )
                    }

                    // Show recognition engine picker ONLY when more than one engine is installed (1.3)
                    if (availableEngines.size > 1) {
                        HorizontalDivider()
                        Text(
                            text = stringResource(R.string.settings_voice_engine_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = stringResource(R.string.settings_voice_engine_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = state.settings.voiceEngineComponent.isBlank(),
                                onClick = { onVoiceEngineChange("") },
                                label = { Text(stringResource(R.string.settings_voice_engine_auto)) }
                            )
                            availableEngines.forEach { engine ->
                                FilterChip(
                                    selected = state.settings.voiceEngineComponent == engine.componentName,
                                    onClick = { onVoiceEngineChange(engine.componentName) },
                                    label = {
                                        Text(
                                            text = engine.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryPrivacySubScreen(
    state: SettingsUiState,
    isUncensored: Boolean,
    isRunningAutoBackup: Boolean,
    innerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onOpenMemories: (() -> Unit)?,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onChooseAutoBackupFolder: () -> Unit,
    onOpenAutoBackupPassphrase: () -> Unit,
    onSelectAutoBackupRetention: (Int) -> Unit,
    onRunAutoBackupNow: () -> Unit,
    onImportChatGpt: () -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onOpenCrashLogs: () -> Unit
) {
    val cardShape = if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(20.dp)
    val settings = state.settings
    val canEnableAutoBackup = settings.autoBackupFolderUri.isNotBlank() && settings.hasAutoBackupPassphrase

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (onOpenMemories != null) {
                        FilledTonalButton(
                            onClick = onOpenMemories,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_manage_memories))
                        }
                        HorizontalDivider()
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.backup_section_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.backup_section_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onExportBackup,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.backup_export_btn),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.backup_import_btn),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    HorizontalDivider()
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Automatic Weekly Encrypted Backup (Item 13)
        item {
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.auto_backup_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.auto_backup_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoBackupEnabled,
                            enabled = canEnableAutoBackup || settings.autoBackupEnabled,
                            onCheckedChange = onToggleAutoBackup
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onChooseAutoBackupFolder,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.auto_backup_choose_folder),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenAutoBackupPassphrase,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (settings.hasAutoBackupPassphrase) {
                                    stringResource(R.string.auto_backup_change_passphrase)
                                } else {
                                    stringResource(R.string.auto_backup_set_passphrase)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (settings.autoBackupFolderUri.isNotBlank()) {
                                stringResource(R.string.auto_backup_folder_selected)
                            } else {
                                stringResource(R.string.auto_backup_folder_none)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (settings.autoBackupFolderUri.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = if (settings.hasAutoBackupPassphrase) {
                                stringResource(R.string.auto_backup_passphrase_saved)
                            } else {
                                stringResource(R.string.auto_backup_passphrase_missing)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (settings.hasAutoBackupPassphrase) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        if (settings.autoBackupLastRunAt > 0L) {
                            val formattedDate = remember(settings.autoBackupLastRunAt) {
                                java.text.DateFormat.getDateTimeInstance(
                                    java.text.DateFormat.SHORT,
                                    java.text.DateFormat.SHORT
                                ).format(java.util.Date(settings.autoBackupLastRunAt))
                            }
                            Text(
                                text = stringResource(R.string.auto_backup_last_run, formattedDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.auto_backup_retention_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(2, 4, 8).forEach { keep ->
                                FilterChip(
                                    selected = settings.autoBackupRetentionCount == keep,
                                    onClick = { onSelectAutoBackupRetention(keep) },
                                    label = {
                                        Text(stringResource(R.string.auto_backup_retention_count, keep))
                                    }
                                )
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = onRunAutoBackupNow,
                        enabled = canEnableAutoBackup && !isRunningAutoBackup,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isRunningAutoBackup) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.auto_backup_running))
                        } else {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.auto_backup_run_now))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.auto_backup_new_phone_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.auto_backup_new_phone_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Import ChatGPT Export (Item 14)
        item {
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.chatgpt_import_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.chatgpt_import_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onImportChatGpt,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.chatgpt_import_button))
                    }
                }
            }
        }

        // Data Saver (Item 20)
        item {
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_data_saver_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.settings_data_saver_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.dataSaverEnabled,
                        onCheckedChange = onToggleDataSaver
                    )
                }
            }
        }

        // Local Redacted Crash Logs (Item 11)
        item {
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.crash_log_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.crash_log_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenCrashLogs,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.crash_log_title))
                    }
                }
            }
        }
    }
}

@Composable
private fun UncensoredLockSubScreen(
    state: SettingsUiState,
    isUncensored: Boolean,
    innerPadding: PaddingValues,
    contentPadding: PaddingValues,
    onOpenPasswordDialog: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleAutoLock: (Boolean) -> Unit,
    onOpenUncensored: (() -> Unit)?
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isUncensored) {
            item {
                AivoDarkSettingsBanner(onOpenUncensored = onOpenUncensored)
            }
        }
        item {
            UncensoredPasswordCard(
                hasPassword = state.settings.hasUncensoredPassword,
                isUncensored = isUncensored,
                onClick = onOpenPasswordDialog
            )
        }
        if (state.settings.hasUncensoredPassword) {
            item {
                Card(
                    shape = if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.uncensored_biometric_toggle),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = state.settings.uncensoredBiometricEnabled,
                                onCheckedChange = onToggleBiometric
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.uncensored_autolock_toggle),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = state.settings.uncensoredAutoLockOnBackground,
                                onCheckedChange = onToggleAutoLock
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AivoDarkSettingsBanner(onOpenUncensored: (() -> Unit)?) {
    Card(
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.2.dp, DarkwebCrimson.copy(alpha = 0.75f)),
        colors = CardDefaults.cardColors(containerColor = DarkwebSurface.copy(alpha = 0.92f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = DarkwebBlood,
                border = BorderStroke(1.dp, DarkwebCrimson)
            ) {
                Text(
                    text = stringResource(R.string.xortron_status_active),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = DarkwebCrimsonBright,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = stringResource(R.string.settings_xortron_locked_banner),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onOpenUncensored != null) {
                OutlinedButton(
                    onClick = onOpenUncensored,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, DarkwebCrimson),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.settings_manage_in_uncensored),
                        color = DarkwebCrimsonBright
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupPassphraseDialog(
    isExport: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    val valid = if (isExport) {
        passphrase.length >= 6 && passphrase == confirmPass
    } else {
        passphrase.isNotBlank()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (isExport) R.string.backup_export_dialog_title else R.string.backup_import_dialog_title
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(
                        if (isExport) R.string.backup_export_dialog_note else R.string.backup_import_dialog_note
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text(stringResource(R.string.backup_passphrase_label)) },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(
                                    if (showPass) R.string.action_hide_secret else R.string.action_show_secret
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isExport) {
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it },
                        label = { Text(stringResource(R.string.uncensored_pass_confirm_label)) },
                        singleLine = true,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(passphrase) },
                enabled = valid
            ) {
                Text(stringResource(if (isExport) R.string.backup_export_btn else R.string.backup_import_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun DisplayScalingCard(
    currentFontScale: Float,
    currentDpiScale: Float,
    isUncensored: Boolean,
    onFontScaleChange: (Float) -> Unit,
    onApplyDpiScale: (Float) -> Unit
) {
    val resources = LocalResources.current
    val baseDeviceDpi = remember(resources) { resources.displayMetrics.densityDpi }

    val fontSliderState = remember {
        SliderState(
            value = currentFontScale.coerceIn(0.80f, 1.50f),
            steps = 13,
            trackRange = 0.80f..1.50f
        )
    }
    LaunchedEffect(currentFontScale) {
        val clamped = currentFontScale.coerceIn(0.80f, 1.50f)
        if (abs(fontSliderState.value - clamped) > 0.01f) {
            fontSliderState.value = clamped
        }
    }

    var draftDpiScale by remember { mutableFloatStateOf(currentDpiScale) }
    val dpiSliderState = remember {
        SliderState(
            value = currentDpiScale,
            steps = 10,
            trackRange = 0.75f..1.30f
        )
    }
    LaunchedEffect(currentDpiScale) {
        draftDpiScale = currentDpiScale
        dpiSliderState.value = currentDpiScale
    }

    Card(
        shape = if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_font_size, (currentFontScale * 100f).roundToInt()),
                    style = MaterialTheme.typography.titleSmall
                )
                if (abs(currentFontScale - 1.0f) >= 0.01f) {
                    TextButton(onClick = { onFontScaleChange(1.0f) }) {
                        Text(stringResource(R.string.action_reset))
                    }
                }
            }
            Slider(
                state = fontSliderState,
                onValueChange = { raw ->
                    val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.80f, 1.50f)
                    fontSliderState.value = snapped
                    onFontScaleChange(snapped)
                }
            )
            Surface(
                shape = if (isUncensored) RoundedCornerShape(4.dp) else RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.settings_font_preview),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.settings_dpi_title),
                style = MaterialTheme.typography.titleSmall
            )
            val effectiveDpi = (baseDeviceDpi * draftDpiScale).roundToInt()
            Text(
                text = stringResource(
                    R.string.settings_dpi_values,
                    effectiveDpi,
                    (draftDpiScale * 100f).roundToInt()
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.settings_dpi_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                state = dpiSliderState,
                onValueChange = { raw ->
                    val snapped = (raw * 20f).roundToInt() / 20f
                    dpiSliderState.value = snapped
                    draftDpiScale = snapped
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        draftDpiScale = com.mrx7014.aivo.core.preferences.DEFAULT_DPI_SCALE
                        dpiSliderState.value = com.mrx7014.aivo.core.preferences.DEFAULT_DPI_SCALE
                        onApplyDpiScale(com.mrx7014.aivo.core.preferences.DEFAULT_DPI_SCALE)
                    },
                    enabled = abs(currentDpiScale - com.mrx7014.aivo.core.preferences.DEFAULT_DPI_SCALE) >= 0.01f ||
                        abs(draftDpiScale - com.mrx7014.aivo.core.preferences.DEFAULT_DPI_SCALE) >= 0.01f
                ) {
                    Text(stringResource(R.string.action_reset))
                }
                Button(
                    onClick = { onApplyDpiScale(draftDpiScale) },
                    enabled = abs(draftDpiScale - currentDpiScale) >= 0.01f
                ) {
                    Text(stringResource(R.string.action_apply))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppIconPickerCard(
    selectedIcon: AppIconVariant,
    isUncensored: Boolean,
    onSelectIcon: (AppIconVariant) -> Unit
) {
    val iconLabels = mapOf(
        AppIconVariant.DEFAULT to R.string.icon_default,
        AppIconVariant.NEO_SPARK to R.string.icon_neo,
        AppIconVariant.OBSIDIAN to R.string.icon_obsidian,
        AppIconVariant.SOLAR_CORAL to R.string.icon_coral,
        AppIconVariant.EMERALD_PULSE to R.string.icon_emerald,
        AppIconVariant.ARCTIC_PRISM to R.string.icon_arctic,
        AppIconVariant.GOLDEN_AURA to R.string.icon_golden,
        AppIconVariant.CRIMSON_EYE to R.string.icon_crimson,
        AppIconVariant.XORTRON_CREST to R.string.icon_xortron
    )

    Card(
        shape = if (isUncensored) RoundedCornerShape(8.dp) else RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_app_icon_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AppIconVariant.entries.forEach { variant ->
                    val isSelected = selectedIcon == variant
                    Surface(
                        shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(18.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .width(102.dp)
                            .clickable { onSelectIcon(variant) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box {
                                AivoIconPreview(
                                    variant = variant,
                                    size = 50.dp,
                                    cornerRadius = 14.dp
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = stringResource(iconLabels[variant] ?: R.string.icon_default),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
