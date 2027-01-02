package com.mrx7014.aivo.ui.screens.personas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.AllowedTool
import com.mrx7014.aivo.domain.model.Persona
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.ui.components.FriendlyModelName

private val PERSONA_AVATAR_PRESETS = listOf("✦", "✓", "⇄", "⌘", "◎", "✎", "⚡", "◈", "⚖", "λ")

/**
 * Reusable Personas picker & manager sheet.
 * Each persona carries a name, logo/symbol, system prompt, and optional preferred model.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonasSheet(
    personas: List<Persona>,
    activePersonaId: String?,
    providers: List<ProviderConfig>,
    onSelectPersona: (Persona) -> Unit,
    onSavePersona: (
        id: String?,
        name: String,
        avatar: String,
        systemPrompt: String,
        preferredProviderId: String?,
        preferredModelId: String?
    ) -> Unit,
    onDeletePersona: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingPersona by remember { mutableStateOf<Persona?>(null) }
    var creatingNew by remember { mutableStateOf(false) }
    var deletingPersona by remember { mutableStateOf<Persona?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.personas_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.personas_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = { creatingNew = true },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.personas_add_btn), maxLines = 1)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 460.dp)
            ) {
                items(personas, key = { it.id }) { persona ->
                    val isActive = persona.id == activePersonaId
                    val modelLabel = persona.preferredModelId?.takeIf { it.isNotBlank() }?.let {
                        FriendlyModelName.format(it)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectPersona(persona) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = persona.avatar.ifBlank { "✦" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = persona.name,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            textDirection = TextDirection.Content
                                        ),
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
                                                text = stringResource(R.string.personas_active_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append(persona.identity)
                                        if (persona.abilities.isNotBlank()) {
                                            if (isNotEmpty()) append(" ")
                                            append(persona.abilities)
                                        }
                                    }.trim(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (modelLabel != null) {
                                    Text(
                                        text = modelLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { editingPersona = persona }) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.action_edit),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (!persona.isDefault) {
                                IconButton(onClick = { deletingPersona = persona }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creatingNew || editingPersona != null) {
        val target = editingPersona
        PersonaEditorDialog(
            initial = target,
            providers = providers,
            onDismiss = {
                creatingNew = false
                editingPersona = null
            },
            onSave = { name, avatar, prompt, prefProvId, prefModelId ->
                onSavePersona(target?.id, name, avatar, prompt, prefProvId, prefModelId)
                creatingNew = false
                editingPersona = null
            }
        )
    }

    deletingPersona?.let { p ->
        AlertDialog(
            onDismissRequest = { deletingPersona = null },
            title = { Text(stringResource(R.string.personas_delete_confirm_title)) },
            text = { Text(stringResource(R.string.personas_delete_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePersona(p.id)
                        deletingPersona = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPersona = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PersonaEditorDialog(
    initial: Persona?,
    providers: List<ProviderConfig>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        avatar: String,
        systemPrompt: String,
        preferredProviderId: String?,
        preferredModelId: String?
    ) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var avatar by remember(initial?.id) { mutableStateOf(initial?.avatar?.ifBlank { "✦" } ?: "✦") }
    var systemPrompt by remember(initial?.id) {
        mutableStateOf(
            buildString {
                if (!initial?.identity.isNullOrBlank()) append(initial?.identity)
                if (!initial?.abilities.isNullOrBlank()) {
                    if (isNotEmpty()) append("\n\n")
                    append(initial?.abilities)
                }
            }
        )
    }
    var selectedProviderId by remember(initial?.id) { mutableStateOf(initial?.preferredProviderId) }
    var selectedModelId by remember(initial?.id) { mutableStateOf(initial?.preferredModelId) }

    val modelChoices = remember(providers) {
        providers.mapNotNull { p ->
            val m = p.defaultModel.takeIf { it.isNotBlank() } ?: p.preset.suggestedDefaultModel
            if (m.isBlank()) null else Triple(p.id, p.name, m)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initial != null) R.string.personas_edit_title else R.string.personas_create_title
                ),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.personas_name_label)) },
                    placeholder = { Text(stringResource(R.string.personas_name_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = stringResource(R.string.personas_logo_label),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PERSONA_AVATAR_PRESETS.forEach { glyph ->
                        val chosen = avatar == glyph
                        Surface(
                            onClick = { avatar = glyph },
                            shape = CircleShape,
                            color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = glyph,
                                    color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    label = { Text(stringResource(R.string.personas_prompt_label)) },
                    placeholder = { Text(stringResource(R.string.personas_prompt_placeholder)) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                if (modelChoices.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.personas_preferred_model_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val isNone = selectedModelId.isNullOrBlank()
                        OutlinedButton(
                            onClick = {
                                selectedProviderId = null
                                selectedModelId = null
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isNone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isNone) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = stringResource(R.string.personas_preferred_model_none),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        modelChoices.forEach { (provId, provName, modelId) ->
                            val isSelected = selectedProviderId == provId && selectedModelId == modelId
                            OutlinedButton(
                                onClick = {
                                    selectedProviderId = provId
                                    selectedModelId = modelId
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = "${FriendlyModelName.format(modelId)} · $provName",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        avatar.trim().ifBlank { "✦" },
                        systemPrompt.trim(),
                        selectedProviderId,
                        selectedModelId
                    )
                },
                enabled = name.isNotBlank() && systemPrompt.isNotBlank()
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
