package com.mrx7014.aivo.ui.screens.spaces

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.SpaceAvailabilityState
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.domain.model.SpaceErrorKind
import com.mrx7014.aivo.domain.model.SpaceMetadataOutcome
import com.mrx7014.aivo.domain.model.SpaceMode

@Composable
fun SpaceModeLabel(mode: SpaceMode): String = when (mode) {
    SpaceMode.OPENAI -> stringResource(R.string.spaces_mode_api)
    SpaceMode.GRADIO_NATIVE -> stringResource(R.string.spaces_mode_gradio)
    SpaceMode.WEBVIEW -> stringResource(R.string.spaces_mode_web)
    SpaceMode.PENDING -> stringResource(R.string.spaces_mode_pending)
}

@Composable
fun SpaceModeBadge(
    mode: SpaceMode,
    modifier: Modifier = Modifier
) {
    val container = when (mode) {
        SpaceMode.OPENAI -> MaterialTheme.colorScheme.primaryContainer
        SpaceMode.GRADIO_NATIVE -> MaterialTheme.colorScheme.secondaryContainer
        SpaceMode.WEBVIEW -> MaterialTheme.colorScheme.tertiaryContainer
        SpaceMode.PENDING -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val content = when (mode) {
        SpaceMode.OPENAI -> MaterialTheme.colorScheme.onPrimaryContainer
        SpaceMode.GRADIO_NATIVE -> MaterialTheme.colorScheme.onSecondaryContainer
        SpaceMode.WEBVIEW -> MaterialTheme.colorScheme.onTertiaryContainer
        SpaceMode.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = container,
        modifier = modifier
    ) {
        Text(
            text = SpaceModeLabel(mode),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Unified preview dialog shared by all three ways of adding a Space:
 * 1. Pasting a link (Settings / Models -> Hugging Face Spaces)
 * 2. Sharing a Space page from a browser (`ACTION_SEND`)
 * 3. Picking a Space from in-app Hub search
 *
 * Nothing is persisted until the user explicitly taps Add.
 */
@Composable
fun SpacePreviewDialog(
    state: SpacePreviewUiState,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onForceWebViewChange: (Boolean) -> Unit,
    onTokenChange: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenExisting: (SpaceConfig) -> Unit,
    onConfirmAdd: () -> Unit,
    onDismiss: () -> Unit
) {
    var showToken by remember { mutableStateOf(false) }
    val inspection = state.inspection
    val successMeta = (inspection?.metadataOutcome as? SpaceMetadataOutcome.Success)?.metadata
    val failedMeta = inspection?.metadataOutcome as? SpaceMetadataOutcome.Failed
    val detection = inspection?.detection
    val existing = inspection?.existingSpace

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_huggingface),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = stringResource(R.string.spaces_preview_title),
                    maxLines = 1,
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
                if (state.isLoading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
                        Text(
                            text = stringResource(R.string.spaces_preview_loading),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else if (failedMeta != null) {
                    val errText = when (failedMeta.errorKind) {
                        SpaceErrorKind.NOT_FOUND -> stringResource(R.string.spaces_preview_not_found)
                        SpaceErrorKind.PRIVATE_OR_GATED -> stringResource(R.string.spaces_preview_private)
                        SpaceErrorKind.OFFLINE -> stringResource(R.string.spaces_preview_offline)
                        else -> failedMeta.message
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = errText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    if (failedMeta.errorKind == SpaceErrorKind.PRIVATE_OR_GATED) {
                        Text(
                            text = stringResource(R.string.spaces_key_warning),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = state.optionalPerSpaceToken,
                            onValueChange = onTokenChange,
                            label = { Text(stringResource(R.string.spaces_action_api_key)) },
                            placeholder = { Text(stringResource(R.string.spaces_key_placeholder)) },
                            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showToken = !showToken }) {
                                    Icon(
                                        imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = stringResource(
                                            if (showToken) R.string.action_hide_secret else R.string.action_show_secret
                                        )
                                    )
                                }
                            },
                            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.chat_retry))
                    }
                } else if (successMeta != null) {
                    // Header metadata summary
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (successMeta.emoji.isNotBlank()) {
                                    Text(
                                        text = successMeta.emoji,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = successMeta.repoId,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val effectiveMode = if (state.forceWebView) SpaceMode.WEBVIEW else (detection?.mode ?: SpaceMode.WEBVIEW)
                                SpaceModeBadge(mode = effectiveMode)
                                if (successMeta.sdk.isNotBlank()) {
                                    Text(
                                        text = successMeta.sdk,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (successMeta.runtimeStage.isNotBlank() && successMeta.runtimeStage != "UNKNOWN") {
                                    Text(
                                        text = "· ${successMeta.runtimeStage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val detailMsg = detection?.detailMessage
                            if (!detailMsg.isNullOrBlank()) {
                                Text(
                                    text = detailMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (detection?.mode == SpaceMode.PENDING ||
                        detection?.availability == SpaceAvailabilityState.SLEEPING_OR_STARTING
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.spaces_preview_sleeping),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                TextButton(onClick = onRetry) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.chat_retry))
                                }
                            }
                        }
                    }

                    if (existing != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.spaces_preview_duplicate),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = state.editableName,
                            onValueChange = onNameChange,
                            label = { Text(stringResource(R.string.spaces_preview_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = state.editableDescription,
                            onValueChange = onDescriptionChange,
                            label = { Text(stringResource(R.string.spaces_preview_desc_label)) },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (detection?.mode == SpaceMode.OPENAI || detection?.mode == SpaceMode.GRADIO_NATIVE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.spaces_action_force_web),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = state.forceWebView,
                                    onCheckedChange = onForceWebViewChange
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                existing != null -> {
                    Button(onClick = { onOpenExisting(existing) }) {
                        Text(stringResource(R.string.spaces_preview_open_existing))
                    }
                }
                successMeta != null -> {
                    Button(
                        onClick = onConfirmAdd,
                        enabled = !state.isLoading && !state.isSaving && state.editableName.isNotBlank()
                    ) {
                        Text(stringResource(R.string.spaces_preview_add))
                    }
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
