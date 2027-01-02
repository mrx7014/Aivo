package com.mrx7014.aivo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.ApiKeyProviderDetector
import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.data.remote.EndpointTestResult
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import kotlinx.coroutines.launch

/**
 * Formats a raw provider model ID into a short, readable friendly name for compact UI slots.
 */
object FriendlyModelName {
    fun format(modelId: String): String {
        val raw = modelId.trim()
        if (raw.isEmpty()) return ""
        val known = VerifiedFreeModels.ALL.firstOrNull { it.id.equals(raw, ignoreCase = true) }
        if (known != null) return known.displayName
        val slug = raw.substringAfterLast('/').substringBefore(':')
        return slug
            .replace('-', ' ')
            .replace('_', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                if (part.all { it.isDigit() || it == '.' || it.lowercaseChar() in setOf('b', 'k', 'm') }) {
                    part.uppercase()
                } else {
                    part.replaceFirstChar { it.uppercaseChar() }
                }
            }
            .ifBlank { raw }
    }
}

private sealed interface PresetCardItem {
    data class Provider(val preset: ProviderPreset) : PresetCardItem
    data object Space : PresetCardItem
}

/**
 * Reusable provider creation/editing dialog shared by Settings, Models, Top Models, and Chat empty states.
 *
 * - In Add flow: shows a horizontally scrolling, snapping row of provider logo cards with the next
 *   card visibly peeking, plus API key prefix auto-detection (never overriding a manual choice silently).
 * - In Quick Setup mode (`quickSetupModelId != null`): prefills preset, base URL, and model ID so
 *   only the API key needs pasting.
 */
@Composable
fun ProviderEditorDialog(
    initial: ProviderConfig?,
    initialPreset: ProviderPreset,
    defaultPriority: Int,
    quickSetupModelId: String? = null,
    quickSetupModelName: String? = null,
    onOpenSpacePreview: ((String) -> Unit)? = null,
    onAddNamedApiKey: ((label: String, rawKey: String) -> Unit)? = null,
    onSwitchNamedApiKey: ((keyId: String) -> Unit)? = null,
    onDeleteNamedApiKey: ((keyId: String) -> Unit)? = null,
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
    val isQuickSetup = !quickSetupModelId.isNullOrBlank()
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()

    val presetItems = remember(onOpenSpacePreview != null) {
        buildList {
            ProviderPreset.entries.forEach { add(PresetCardItem.Provider(it)) }
            if (onOpenSpacePreview != null) add(PresetCardItem.Space)
        }
    }
    val initialIndex = remember(initial?.preset, initialPreset) {
        val target = initial?.preset ?: initialPreset
        ProviderPreset.entries.indexOf(target).coerceAtLeast(0)
    }
    val presetListState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapFling = rememberSnapFlingBehavior(lazyListState = presetListState)

    var isSpacePresetSelected by remember { mutableStateOf(false) }
    var spaceLinkInput by remember { mutableStateOf("") }
    var spaceLinkError by remember { mutableStateOf(false) }

    var preset by remember { mutableStateOf(initial?.preset ?: initialPreset) }
    var userManuallyPickedPreset by remember { mutableStateOf(false) }
    var autoDetectedBannerPreset by remember { mutableStateOf<ProviderPreset?>(null) }
    var switchSuggestionPreset by remember { mutableStateOf<ProviderPreset?>(null) }

    var name by remember { mutableStateOf(initial?.name ?: initialPreset.displayName) }
    var baseUrl by remember { mutableStateOf(initial?.baseUrl ?: initialPreset.defaultBaseUrl) }
    var defaultModel by remember {
        mutableStateOf(
            quickSetupModelId?.takeIf { it.isNotBlank() }
                ?: initial?.defaultModel
                ?: initialPreset.suggestedDefaultModel
        )
    }
    var apiKeyInput by remember { mutableStateOf("") }
    var apiKeyTouched by remember { mutableStateOf(initial == null) }
    var showKey by remember { mutableStateOf(false) }
    var fallbackEnabled by remember { mutableStateOf(initial?.fallbackEnabled ?: true) }
    var priorityText by remember { mutableStateOf((initial?.priority ?: defaultPriority).toString()) }
    var showAdvancedFields by remember { mutableStateOf(!isQuickSetup) }

    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<EndpointTestResult?>(null) }

    fun applyPreset(target: ProviderPreset, isManual: Boolean) {
        val previousPreset = preset
        isSpacePresetSelected = false
        preset = target
        if (name.isBlank() || name == previousPreset.displayName) {
            name = target.displayName
        } else if (isManual) {
            name = target.displayName
        }
        baseUrl = target.defaultBaseUrl
        testResult = null
        if (target.suggestedDefaultModel.isNotBlank() &&
            (isManual || defaultModel.isBlank() || defaultModel == previousPreset.suggestedDefaultModel)
        ) {
            defaultModel = target.suggestedDefaultModel
        }
        val idx = ProviderPreset.entries.indexOf(target)
        if (idx >= 0) {
            coroutineScope.launch { presetListState.animateScrollToItem(idx) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProviderLogoBadge(
                    preset = if (isSpacePresetSelected) ProviderPreset.HUGGINGFACE else preset,
                    size = 26.dp
                )
                Text(
                    text = when {
                        isSpacePresetSelected -> stringResource(R.string.spaces_preset_name)
                        isQuickSetup -> stringResource(R.string.provider_quick_setup_title, preset.displayName)
                        initial == null -> stringResource(R.string.settings_add_provider)
                        else -> stringResource(R.string.settings_edit_provider)
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isQuickSetup) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = quickSetupModelName?.ifBlank { FriendlyModelName.format(defaultModel) }
                                    ?: FriendlyModelName.format(defaultModel),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.provider_quick_setup_subtitle, preset.displayName),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                } else if (initial == null) {
                    // Horizontally scrolling, snapping row of logo cards with next card peeking
                    Text(
                        text = stringResource(R.string.settings_provider_presets),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        state = presetListState,
                        flingBehavior = snapFling,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 36.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(
                            items = presetItems,
                            key = { _, item ->
                                when (item) {
                                    is PresetCardItem.Provider -> item.preset.name
                                    PresetCardItem.Space -> "HF_SPACES"
                                }
                            }
                        ) { index, item ->
                            when (item) {
                                is PresetCardItem.Provider -> {
                                    val selected = !isSpacePresetSelected && preset == item.preset
                                    ProviderPresetLogoCard(
                                        preset = item.preset,
                                        label = item.preset.displayName,
                                        selected = selected,
                                        onClick = {
                                            userManuallyPickedPreset = true
                                            autoDetectedBannerPreset = null
                                            switchSuggestionPreset = null
                                            applyPreset(item.preset, isManual = true)
                                            coroutineScope.launch { presetListState.animateScrollToItem(index) }
                                        }
                                    )
                                }
                                PresetCardItem.Space -> {
                                    ProviderPresetLogoCard(
                                        preset = ProviderPreset.HUGGINGFACE,
                                        label = stringResource(R.string.spaces_preset_name),
                                        selected = isSpacePresetSelected,
                                        onClick = {
                                            userManuallyPickedPreset = true
                                            autoDetectedBannerPreset = null
                                            switchSuggestionPreset = null
                                            isSpacePresetSelected = true
                                            spaceLinkError = false
                                            testResult = null
                                            coroutineScope.launch { presetListState.animateScrollToItem(index) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isSpacePresetSelected && onOpenSpacePreview != null) {
                    // Hugging Face (Spaces) preset shows ONLY a "Space link" field (no base URL or model ID)
                    OutlinedTextField(
                        value = spaceLinkInput,
                        onValueChange = {
                            spaceLinkInput = it
                            spaceLinkError = false
                        },
                        label = { Text(stringResource(R.string.spaces_link_label)) },
                        placeholder = { Text(stringResource(R.string.spaces_link_placeholder)) },
                        isError = spaceLinkError,
                        supportingText = if (spaceLinkError) {
                            { Text(stringResource(R.string.spaces_link_invalid)) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // API Key input + auto-detect provider by prefix without ever logging keys
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { newValue ->
                            apiKeyInput = newValue
                            apiKeyTouched = true
                            testResult = null
                            if (initial == null && !isQuickSetup) {
                                val detected = ApiKeyProviderDetector.detect(newValue)
                                when {
                                    detected == null -> {
                                        autoDetectedBannerPreset = null
                                        switchSuggestionPreset = null
                                    }
                                    detected == preset -> {
                                        switchSuggestionPreset = null
                                    }
                                    !userManuallyPickedPreset -> {
                                        switchSuggestionPreset = null
                                        autoDetectedBannerPreset = detected
                                        applyPreset(detected, isManual = false)
                                    }
                                    else -> {
                                        // Never silently override a manual choice: offer a one-tap switch
                                        autoDetectedBannerPreset = null
                                        switchSuggestionPreset = detected
                                    }
                                }
                            }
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
                                    contentDescription = stringResource(
                                        if (showKey) R.string.action_hide_secret else R.string.action_show_secret
                                    )
                                )
                            }
                        },
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Confirmation banner when provider was auto-selected from key prefix
                    AnimatedVisibility(visible = autoDetectedBannerPreset != null) {
                        autoDetectedBannerPreset?.let { detected ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.provider_key_autodetected, detected.displayName),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Non-intrusive switch suggestion when user manually picked another preset
                    AnimatedVisibility(visible = switchSuggestionPreset != null) {
                        switchSuggestionPreset?.let { suggested ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.provider_key_switch_suggestion,
                                            suggested.displayName
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            switchSuggestionPreset = null
                                            autoDetectedBannerPreset = suggested
                                            applyPreset(suggested, isManual = true)
                                        }
                                    ) {
                                        Text(stringResource(R.string.provider_key_switch_action))
                                    }
                                }
                            }
                        }
                    }

                    if (preset.getApiKeyUrl.isNotBlank()) {
                        TextButton(
                            onClick = { runCatching { uriHandler.openUri(preset.getApiKeyUrl) } },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.provider_get_api_key, preset.displayName))
                        }
                    }

                    // Item 24: Multiple named API keys (encrypted, manual switching only — never auto-rotates)
                    if (initial != null && initial.id.isNotBlank() && onAddNamedApiKey != null) {
                        var newKeyLabel by remember(initial.id) { mutableStateOf("") }
                        var newKeyValue by remember(initial.id) { mutableStateOf("") }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.named_keys_section_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.named_keys_manual_note),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                initial.namedApiKeys.forEach { namedKey ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Key,
                                            contentDescription = null,
                                            tint = if (namedKey.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = namedKey.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (namedKey.isActive) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (namedKey.isActive) {
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.named_keys_active_badge),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        } else if (onSwitchNamedApiKey != null) {
                                            TextButton(onClick = { onSwitchNamedApiKey(namedKey.id) }) {
                                                Text(stringResource(R.string.named_keys_switch_btn))
                                            }
                                        }
                                        if (onDeleteNamedApiKey != null) {
                                            TextButton(onClick = { onDeleteNamedApiKey(namedKey.id) }) {
                                                Text(
                                                    text = stringResource(R.string.action_delete),
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = newKeyLabel,
                                    onValueChange = { newKeyLabel = it },
                                    placeholder = { Text(stringResource(R.string.named_keys_label_hint)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = newKeyValue,
                                    onValueChange = { newKeyValue = it },
                                    placeholder = { Text(stringResource(R.string.named_keys_value_hint)) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = {
                                        val labelTrim = newKeyLabel.trim()
                                        val keyTrim = newKeyValue.trim()
                                        if (labelTrim.isNotEmpty() && keyTrim.isNotEmpty()) {
                                            onAddNamedApiKey(labelTrim, keyTrim)
                                            newKeyLabel = ""
                                            newKeyValue = ""
                                        }
                                    },
                                    enabled = newKeyLabel.isNotBlank() && newKeyValue.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.named_keys_add_btn))
                                }
                            }
                        }
                    }

                    if (isQuickSetup) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAdvancedFields = !showAdvancedFields }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.provider_advanced_settings),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showAdvancedFields) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    AnimatedVisibility(visible = showAdvancedFields) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        }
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
            }
        },
        confirmButton = {
            if (isSpacePresetSelected && onOpenSpacePreview != null) {
                Button(
                    onClick = {
                        val parsed = com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser.parseSpaceLink(spaceLinkInput)
                        if (parsed != null) {
                            onOpenSpacePreview(spaceLinkInput.trim())
                        } else {
                            spaceLinkError = true
                        }
                    },
                    enabled = spaceLinkInput.isNotBlank()
                ) {
                    Text(stringResource(R.string.spaces_preview_btn))
                }
            } else {
                Button(
                    onClick = {
                        val keyToSave = if (apiKeyTouched) apiKeyInput else null
                        onSave(
                            name.ifBlank { preset.displayName },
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
                    Text(
                        stringResource(
                            if (isQuickSetup) R.string.provider_save_and_chat else R.string.action_save
                        )
                    )
                }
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
internal fun ProviderPresetLogoCard(
    preset: ProviderPreset,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        ),
        modifier = Modifier
            .width(104.dp)
            .heightIn(min = 84.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProviderLogoBadge(preset = preset, size = 30.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
