package com.mrx7014.aivo.ui.screens.settings

import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.mrx7014.aivo.core.preferences.SearchApiProvider
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.data.remote.DiscoveredLocalServer
import com.mrx7014.aivo.data.remote.EndpointTestResult
import com.mrx7014.aivo.domain.model.HealthStatus
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.ui.components.AivoIconPreview
import com.mrx7014.aivo.ui.components.EndpointTestOutputCard
import com.mrx7014.aivo.ui.components.ProviderLogoBadge
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import com.mrx7014.aivo.ui.theme.paletteSwatchColors
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onOpenMemories: (() -> Unit)? = null,
    onOpenAbout: (() -> Unit)? = null,
    onOpenUncensored: (() -> Unit)? = null,
    onPasswordChanged: (() -> Unit)? = null,
    extraBottomPadding: Dp = 0.dp,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isUncensored = LocalUncensoredMode.current
    val context = LocalContext.current
    val resources = LocalResources.current

    var editingProvider by remember { mutableStateOf<ProviderConfig?>(null) }
    var prefillLanServer by remember { mutableStateOf<DiscoveredLocalServer?>(null) }
    var showProviderDialog by remember { mutableStateOf(false) }
    var presetForNewProvider by remember { mutableStateOf(ProviderPreset.OPENROUTER) }
    var showUncensoredPasswordDialog by remember { mutableStateOf(false) }

    // Encrypted Backup (.aivo-backup) state & SAF launchers
    var showBackupExportDialog by remember { mutableStateOf(false) }
    var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingImportBytes by remember { mutableStateOf<ByteArray?>(null) }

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

    val termuxInstalled = remember(context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo("com.termux", PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo("com.termux", 0)
            }
            true
        } catch (_: Exception) {
            false
        }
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
                                text = stringResource(R.string.settings_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkwebCrimsonBright.copy(alpha = 0.85f)
                            )
                        }
                    } else {
                        Text(stringResource(R.string.settings_title))
                    }
                },
                actions = {
                    if (!isUncensored) {
                        FilledTonalButton(
                            onClick = {
                                editingProvider = null
                                prefillLanServer = null
                                presetForNewProvider = ProviderPreset.OPENROUTER
                                showProviderDialog = true
                            },
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_add_provider))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + extraBottomPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isUncensored) {
                item {
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, DarkwebCrimson.copy(alpha = 0.75f)),
                        colors = CardDefaults.cardColors(
                            containerColor = DarkwebSurface.copy(alpha = 0.92f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
            }

            if (!isUncensored) {
                item {
                    SectionHeader(title = stringResource(R.string.settings_section_providers))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_keystore_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProviderPreset.entries.forEach { preset ->
                            AssistChip(
                                onClick = {
                                    editingProvider = null
                                    prefillLanServer = null
                                    presetForNewProvider = preset
                                    showProviderDialog = true
                                },
                                leadingIcon = {
                                    ProviderLogoBadge(
                                        preset = preset,
                                        size = 18.dp
                                    )
                                },
                                label = { Text(preset.displayName) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    // Local Network Auto-Discovery (Ollama / LM Studio / llama.cpp / vLLM)
                    OutlinedButton(
                        onClick = viewModel::scanLocalNetwork,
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

                    if (state.discoveredServers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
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
                                                onClick = {
                                                    editingProvider = null
                                                    prefillLanServer = srv
                                                    presetForNewProvider = ProviderPreset.CUSTOM
                                                    showProviderDialog = true
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                            ) {
                                                Text(stringResource(R.string.lan_scan_add_action))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (state.hasScannedLan && !state.isScanningLan) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.lan_scan_none_found),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.providers.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_no_provider_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(R.string.chat_no_provider_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(state.providers, key = { it.id }) { provider ->
                        ProviderCard(
                            provider = provider,
                            isActive = provider.id == state.settings.activeProviderId,
                            isChecking = provider.id in state.checkingProviderIds,
                            onSetActive = { viewModel.setActiveProvider(provider.id) },
                            onCheckHealth = { viewModel.checkProviderHealth(provider.id) },
                            onEdit = {
                                editingProvider = provider
                                prefillLanServer = null
                                presetForNewProvider = provider.preset
                                showProviderDialog = true
                            },
                            onDelete = { viewModel.deleteProvider(provider.id) }
                        )
                    }
                }
            }

            item { HorizontalDivider() }

            // Appearance & Language (in Uncensored Mode, custom themes/palettes stay locked)
            item {
                SectionHeader(
                    title = stringResource(
                        if (isUncensored) R.string.settings_language
                        else R.string.settings_section_appearance
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(24.dp),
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
                                        onClick = { viewModel.setThemeMode(mode) },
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
                                        onCheckedChange = { viewModel.setDynamicColor(it) }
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
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.clickable { viewModel.setColorPalette(palette) }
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
                                                        Brush.linearGradient(
                                                            listOf(primarySwatch, secondarySwatch)
                                                        )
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

                        // Floating Navigation Bar toggle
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
                                onCheckedChange = viewModel::setFloatingNavBar
                            )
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
                                    onClick = { viewModel.setAppLanguage(tag) },
                                    label = { Text(stringResource(labelRes)) }
                                )
                            }
                        }
                    }
                }
            }

            // Display & Scaling: Font Size & DPI (with Apply button)
            item {
                SectionHeader(title = stringResource(R.string.settings_section_display))
                Spacer(modifier = Modifier.height(10.dp))
                DisplayScalingCard(
                    currentFontScale = state.settings.fontScale,
                    currentDpiScale = state.settings.dpiScale,
                    isUncensored = isUncensored,
                    onFontScaleChange = viewModel::setFontScale,
                    onApplyDpiScale = viewModel::setDpiScale
                )
            }

            // App Icon Picker (Default Material You + 5 custom shapes)
            item {
                SectionHeader(title = stringResource(R.string.settings_section_app_icon))
                Spacer(modifier = Modifier.height(10.dp))
                AppIconPickerCard(
                    selectedIcon = state.settings.appIcon,
                    isUncensored = isUncensored,
                    onSelectIcon = { variant -> viewModel.setAppIcon(context, variant) }
                )
            }

            // Voice settings
            item {
                SectionHeader(title = stringResource(R.string.settings_section_voice))
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_voice_language),
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "auto" to R.string.settings_voice_auto,
                                "en-US" to R.string.settings_language_en,
                                "ar-EG" to R.string.settings_language_ar
                            ).forEach { (code, labelRes) ->
                                FilterChip(
                                    selected = state.settings.voiceLanguage == code,
                                    onClick = { viewModel.setVoiceLanguage(code) },
                                    label = { Text(stringResource(labelRes)) }
                                )
                            }
                        }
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
                                onCheckedChange = { viewModel.setAutoSpeakReplies(it) }
                            )
                        }
                    }
                }
            }

            // Search API & Termux status (normal mode only)
            if (!isUncensored) {
                item {
                    SectionHeader(title = stringResource(R.string.settings_section_tools))
                    Spacer(modifier = Modifier.height(10.dp))
                    SearchApiConfigCard(
                        currentProvider = state.settings.searchApiProvider,
                        currentCustomUrl = state.settings.searchCustomUrl,
                        hasSavedKey = state.settings.hasSearchApiKey,
                        onSave = { p, url, key -> viewModel.saveSearchConfig(p, url, key) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_termux_status),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(
                                        if (termuxInstalled) R.string.settings_termux_installed
                                        else R.string.settings_termux_not_installed
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Memory, Privacy & Encrypted Backup (.aivo-backup)
            item {
                SectionHeader(title = stringResource(R.string.settings_section_memory))
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(24.dp),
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
                        }
                        HorizontalDivider()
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
                            Column {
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
                                onClick = { showBackupExportDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.backup_export_btn))
                            }
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.backup_import_btn))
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

            // Standout Uncensored Password protection card
            item {
                UncensoredPasswordCard(
                    hasPassword = state.settings.hasUncensoredPassword,
                    isUncensored = isUncensored,
                    onClick = { showUncensoredPasswordDialog = true }
                )
            }

            // About Aivo (at bottom of Settings)
            if (onOpenAbout != null) {
                item {
                    SectionHeader(title = stringResource(R.string.settings_section_about))
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAbout)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AivoIconPreview(
                                variant = if (isUncensored) AppIconVariant.XORTRON_CREST else state.settings.appIcon,
                                size = 42.dp,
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
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.settings_about_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

            item { Spacer(modifier = Modifier.height(16.dp)) }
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
        val initialProvider = editingProvider ?: prefillLanServer?.let { srv ->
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
            }
        )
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
                                contentDescription = null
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
private fun ProviderCard(
    provider: ProviderConfig,
    isActive: Boolean,
    isChecking: Boolean,
    onSetActive: () -> Unit,
    onCheckHealth: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ProviderLogoBadge(
                        preset = provider.preset,
                        size = 28.dp
                    )
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleMedium,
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_edit))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete))
                    }
                }
            }

            Text(
                text = provider.baseUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (provider.defaultModel.isNotBlank()) {
                Text(
                    text = provider.defaultModel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Health status row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isChecking) {
                    CircularWavyProgressIndicator(modifier = Modifier.size(18.dp))
                } else {
                    val (icon, tint, statusText) = when (provider.healthStatus) {
                        HealthStatus.HEALTHY -> Triple(
                            Icons.Rounded.CheckCircle,
                            MaterialTheme.colorScheme.primary,
                            stringResource(R.string.settings_provider_status_healthy, provider.lastLatencyMs ?: 0L)
                        )
                        HealthStatus.DEGRADED -> Triple(
                            Icons.Rounded.ErrorOutline,
                            MaterialTheme.colorScheme.tertiary,
                            stringResource(
                                R.string.settings_provider_status_degraded,
                                provider.lastHttpStatus ?: 0,
                                provider.lastLatencyMs ?: 0L
                            )
                        )
                        HealthStatus.ERROR -> Triple(
                            Icons.Rounded.ErrorOutline,
                            MaterialTheme.colorScheme.error,
                            stringResource(
                                R.string.settings_provider_status_error,
                                provider.lastError ?: "Unknown"
                            )
                        )
                        HealthStatus.UNKNOWN -> Triple(
                            Icons.Rounded.HealthAndSafety,
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            stringResource(R.string.settings_provider_status_unknown)
                        )
                    }
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = tint
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isActive) {
                    FilledTonalButton(onClick = onSetActive) {
                        Text(stringResource(R.string.settings_provider_set_active))
                    }
                }
                OutlinedButton(
                    onClick = onCheckHealth,
                    enabled = !isChecking
                ) {
                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_provider_check_health))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderEditorDialog(
    initial: ProviderConfig?,
    initialPreset: ProviderPreset,
    defaultPriority: Int,
    onDismiss: () -> Unit,
    onTest: (
        preset: ProviderPreset,
        rawUrl: String,
        modelId: String,
        apiKeyInput: String,
        apiKeyTouched: Boolean,
        customName: String,
        onResult: (EndpointTestResult) -> Unit
    ) -> Unit,
    onSave: (
        name: String,
        preset: ProviderPreset,
        baseUrl: String,
        newKey: String?,
        defaultModel: String,
        fallbackEnabled: Boolean,
        priority: Int
    ) -> Unit
) {
    var preset by remember { mutableStateOf(initial?.preset ?: initialPreset) }
    var name by remember { mutableStateOf(initial?.name ?: initialPreset.displayName) }
    var baseUrl by remember { mutableStateOf(initial?.baseUrl ?: initialPreset.defaultBaseUrl) }
    var defaultModel by remember { mutableStateOf(initial?.defaultModel ?: initialPreset.suggestedDefaultModel) }
    var apiKeyInput by remember { mutableStateOf("") }
    var apiKeyTouched by remember { mutableStateOf(initial == null) }
    var showKey by remember { mutableStateOf(false) }
    var fallbackEnabled by remember { mutableStateOf(initial?.fallbackEnabled ?: true) }
    var priorityText by remember { mutableStateOf((initial?.priority ?: defaultPriority).toString()) }

    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<EndpointTestResult?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.settings_add_provider
                    else R.string.settings_edit_provider
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_provider_presets),
                    style = MaterialTheme.typography.labelMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProviderPreset.entries.forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = {
                                preset = p
                                name = p.displayName
                                baseUrl = p.defaultBaseUrl
                                testResult = null
                                if (p.suggestedDefaultModel.isNotBlank()) {
                                    defaultModel = p.suggestedDefaultModel
                                }
                            },
                            leadingIcon = { ProviderLogoBadge(preset = p, size = 16.dp) },
                            label = { Text(p.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.settings_provider_name)) },
                    placeholder = { Text(stringResource(R.string.placeholder_provider_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = {
                        baseUrl = it
                        testResult = null
                    },
                    label = { Text(stringResource(R.string.settings_provider_base_url)) },
                    placeholder = { Text(preset.baseUrlPlaceholder) },
                    supportingText = if (preset == ProviderPreset.HUGGINGFACE) {
                        { Text(stringResource(R.string.hf_links_supported_hint)) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = {
                        apiKeyInput = it
                        apiKeyTouched = true
                        testResult = null
                    },
                    label = { Text(stringResource(R.string.settings_provider_api_key)) },
                    placeholder = { Text(preset.apiKeyPlaceholder) },
                    supportingText = if (initial?.hasApiKey == true && !apiKeyTouched) {
                        { Text(stringResource(R.string.settings_provider_api_key_saved)) }
                    } else null,
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = defaultModel,
                    onValueChange = {
                        defaultModel = it
                        testResult = null
                    },
                    label = { Text(stringResource(R.string.settings_provider_default_model)) },
                    placeholder = { Text(preset.modelPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = priorityText,
                    onValueChange = { priorityText = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.settings_provider_priority)) },
                    placeholder = { Text(stringResource(R.string.placeholder_priority)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_provider_fallback_enabled),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = fallbackEnabled,
                        onCheckedChange = { fallbackEnabled = it }
                    )
                }

                // Live Test button with detailed diagnostic output
                OutlinedButton(
                    onClick = {
                        if (isTesting) return@OutlinedButton
                        isTesting = true
                        testResult = null
                        onTest(preset, baseUrl, defaultModel, apiKeyInput, apiKeyTouched, name) { res ->
                            isTesting = false
                            testResult = res
                            if (!res.resolvedBaseUrl.isNullOrBlank() &&
                                (baseUrl.contains("huggingface.co/blog/", true) || baseUrl.contains("huggingface.co/spaces/", true))
                            ) {
                                baseUrl = res.resolvedBaseUrl
                            }
                            if (defaultModel.isBlank() && !res.resolvedModelId.isNullOrBlank()) {
                                defaultModel = res.resolvedModelId
                            }
                        }
                    },
                    enabled = !isTesting && baseUrl.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_testing))
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_test))
                    }
                }

                testResult?.let { res ->
                    EndpointTestOutputCard(result = res)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val keyToSave = if (apiKeyTouched) apiKeyInput else null
                    onSave(
                        name,
                        preset,
                        baseUrl,
                        keyToSave,
                        defaultModel,
                        fallbackEnabled,
                        priorityText.toIntOrNull() ?: defaultPriority
                    )
                },
                enabled = !isTesting && baseUrl.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchApiConfigCard(
    currentProvider: SearchApiProvider,
    currentCustomUrl: String,
    hasSavedKey: Boolean,
    onSave: (SearchApiProvider, String, String?) -> Unit
) {
    var selected by remember(currentProvider) { mutableStateOf(currentProvider) }
    var customUrl by remember(currentCustomUrl) { mutableStateOf(currentCustomUrl) }
    var apiKey by remember { mutableStateOf("") }
    var keyEdited by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_search_api_provider),
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    SearchApiProvider.NONE to R.string.settings_search_api_none,
                    SearchApiProvider.TAVILY to R.string.settings_search_api_tavily,
                    SearchApiProvider.BRAVE to R.string.settings_search_api_brave,
                    SearchApiProvider.SERPER to R.string.settings_search_api_serper,
                    SearchApiProvider.CUSTOM to R.string.settings_search_api_custom
                ).forEach { (p, labelRes) ->
                    FilterChip(
                        selected = selected == p,
                        onClick = {
                            selected = p
                            if (p == SearchApiProvider.NONE) {
                                onSave(p, customUrl, null)
                            }
                        },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }

            if (selected != SearchApiProvider.NONE) {
                if (selected == SearchApiProvider.CUSTOM) {
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        label = { Text(stringResource(R.string.settings_search_api_url)) },
                        placeholder = { Text("https://api.example.com/search?q={query}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val keyExample = when (selected) {
                    SearchApiProvider.TAVILY -> "tvly-..."
                    SearchApiProvider.BRAVE -> "BSA..."
                    SearchApiProvider.SERPER -> "serper-api-key..."
                    else -> "api-key..."
                }
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        keyEdited = true
                    },
                    label = { Text(stringResource(R.string.settings_search_api_key)) },
                    placeholder = { Text(keyExample) },
                    supportingText = if (hasSavedKey && !keyEdited) {
                        { Text(stringResource(R.string.settings_provider_api_key_saved)) }
                    } else null,
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FilledTonalButton(
                    onClick = {
                        onSave(selected, customUrl, if (keyEdited) apiKey else null)
                        apiKey = ""
                        keyEdited = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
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
            value = currentFontScale,
            steps = 10,
            trackRange = 0.80f..1.35f
        )
    }
    LaunchedEffect(currentFontScale) {
        if (abs(fontSliderState.value - currentFontScale) > 0.01f) {
            fontSliderState.value = currentFontScale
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
        shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Font size control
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
                    val snapped = (raw * 20f).roundToInt() / 20f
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

            // DPI scaling control with explicit Apply button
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
                        draftDpiScale = 1.0f
                        dpiSliderState.value = 1.0f
                        onApplyDpiScale(1.0f)
                    },
                    enabled = abs(currentDpiScale - 1.0f) >= 0.01f || abs(draftDpiScale - 1.0f) >= 0.01f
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
        shape = if (isUncensored) RoundedCornerShape(6.dp) else RoundedCornerShape(24.dp),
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

