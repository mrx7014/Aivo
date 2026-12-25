package com.mrx7014.aivo.ui.screens.personas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.AllowedTool
import com.mrx7014.aivo.domain.model.Persona
import com.mrx7014.aivo.domain.model.SystemPromptBuilder
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import kotlin.math.roundToInt

private val AVATAR_PRESETS = listOf("✦", "⌘", "◎", "◈", "λ", "⚡", "🧭", "📚", "🛠️", "🌐")

@Composable
fun PersonasScreen(
    activeConversationId: String?,
    viewModel: PersonasViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isUncensored = LocalUncensoredMode.current
    var editorTarget by remember { mutableStateOf<Persona?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var deletingPersona by remember { mutableStateOf<Persona?>(null) }

    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = if (isUncensored) {
                    TopAppBarDefaults.topAppBarColors(containerColor = DarkwebSurface.copy(alpha = 0.88f))
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                title = {
                    Text(if (isUncensored) "AIVO://PERSONAS" else stringResource(R.string.personas_title))
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateEditor = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.personas_new)) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.personas, key = { it.id }) { persona ->
                PersonaCard(
                    persona = persona,
                    isActive = persona.id == state.activePersonaId,
                    canDelete = state.personas.size > 1,
                    onActivate = { viewModel.setActivePersona(persona.id, activeConversationId) },
                    onEdit = { editorTarget = persona },
                    onDelete = { deletingPersona = persona }
                )
            }
        }
    }

    if (showCreateEditor || editorTarget != null) {
        PersonaEditorDialog(
            initial = editorTarget,
            onDismiss = {
                showCreateEditor = false
                editorTarget = null
            },
            onSave = { name, avatar, identity, userInfo, abilities, tools, temperature ->
                viewModel.savePersona(
                    id = editorTarget?.id,
                    name = name,
                    avatar = avatar,
                    identity = identity,
                    userInfo = userInfo,
                    abilities = abilities,
                    allowedTools = tools,
                    temperature = temperature,
                    setAsActive = editorTarget == null
                )
                showCreateEditor = false
                editorTarget = null
            }
        )
    }

    deletingPersona?.let { persona ->
        AlertDialog(
            onDismissRequest = { deletingPersona = null },
            title = { Text(stringResource(R.string.personas_delete_confirm_title)) },
            text = { Text(stringResource(R.string.personas_delete_confirm_body, persona.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePersona(persona.id)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonaCard(
    persona: Persona,
    isActive: Boolean,
    canDelete: Boolean,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = persona.avatar.ifBlank { "✦" },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = persona.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = stringResource(R.string.personas_active_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.personas_temperature, persona.temperature),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_edit))
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete))
                    }
                }
            }

            if (persona.identity.isNotBlank()) {
                Text(
                    text = persona.identity,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (persona.allowedTools.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    persona.allowedTools.forEach { tool ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = stringResource(toolLabelRes(tool)),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (!isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    FilledTonalButton(onClick = onActivate) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.personas_set_active))
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonaEditorDialog(
    initial: Persona?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        avatar: String,
        identity: String,
        userInfo: String,
        abilities: String,
        allowedTools: Set<AllowedTool>,
        temperature: Float
    ) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var avatar by remember(initial?.id) { mutableStateOf(initial?.avatar ?: "✦") }
    var identity by remember(initial?.id) { mutableStateOf(initial?.identity ?: "") }
    var userInfo by remember(initial?.id) { mutableStateOf(initial?.userInfo ?: "") }
    var abilities by remember(initial?.id) { mutableStateOf(initial?.abilities ?: "") }
    var temperature by remember(initial?.id) { mutableFloatStateOf(initial?.temperature ?: 0.7f) }
    var allowedTools by remember(initial?.id) {
        mutableStateOf(
            initial?.allowedTools ?: setOf(
                AllowedTool.CALCULATOR,
                AllowedTool.WEB_SEARCH,
                AllowedTool.URL_READER,
                AllowedTool.MEMORY_PROPOSE
            )
        )
    }
    var previewExpanded by remember { mutableStateOf(false) }

    val draftPersona = remember(name, avatar, identity, userInfo, abilities, allowedTools, temperature) {
        Persona(
            id = initial?.id ?: "draft",
            name = name.ifBlank { "Persona" },
            avatar = avatar.ifBlank { "✦" },
            identity = identity,
            userInfo = userInfo,
            abilities = abilities,
            allowedTools = allowedTools,
            temperature = temperature
        )
    }
    val compiledPrompt = remember(draftPersona) {
        SystemPromptBuilder.build(draftPersona, emptyList())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                        }
                    },
                    title = {
                        Text(
                            stringResource(
                                if (initial == null) R.string.personas_new else R.string.personas_edit
                            )
                        )
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                onSave(name, avatar, identity, userInfo, abilities, allowedTools, temperature)
                            },
                            enabled = name.isNotBlank()
                        ) {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = avatar,
                        onValueChange = { avatar = it.take(4) },
                        label = { Text(stringResource(R.string.personas_avatar)) },
                        singleLine = true,
                        modifier = Modifier.weight(0.32f)
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.personas_name)) },
                        singleLine = true,
                        modifier = Modifier.weight(0.68f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AVATAR_PRESETS.forEach { glyph ->
                        FilterChip(
                            selected = avatar == glyph,
                            onClick = { avatar = glyph },
                            label = { Text(glyph) }
                        )
                    }
                }

                OutlinedTextField(
                    value = identity,
                    onValueChange = { identity = it },
                    label = { Text(stringResource(R.string.personas_identity)) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = userInfo,
                    onValueChange = { userInfo = it },
                    label = { Text(stringResource(R.string.personas_user_info)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = abilities,
                    onValueChange = { abilities = it },
                    label = { Text(stringResource(R.string.personas_abilities)) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    val sliderState = remember(initial?.id) {
                        SliderState(
                            value = temperature,
                            steps = 39,
                            trackRange = 0f..2f
                        )
                    }
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.personas_temperature, temperature),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            state = sliderState,
                            onValueChange = { raw ->
                                val rounded = (raw * 20f).roundToInt() / 20f
                                sliderState.value = rounded
                                temperature = rounded
                            }
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.personas_allowed_tools),
                            style = MaterialTheme.typography.titleSmall
                        )
                        AllowedTool.entries.forEach { tool ->
                            val checked = tool in allowedTools
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        allowedTools = if (checked) allowedTools - tool else allowedTools + tool
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        allowedTools = if (isChecked) allowedTools + tool else allowedTools - tool
                                    }
                                )
                                Column {
                                    Text(
                                        text = stringResource(toolLabelRes(tool)),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = tool.wireName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { previewExpanded = !previewExpanded }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.personas_system_prompt_preview),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (previewExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null
                            )
                        }
                        AnimatedVisibility(visible = previewExpanded) {
                            Text(
                                text = compiledPrompt,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

fun toolLabelRes(tool: AllowedTool): Int = when (tool) {
    AllowedTool.CALCULATOR -> R.string.tool_calculator
    AllowedTool.WEB_SEARCH -> R.string.tool_web_search
    AllowedTool.URL_READER -> R.string.tool_url_reader
    AllowedTool.MEMORY_PROPOSE -> R.string.tool_memory_propose
    AllowedTool.TERMUX_PROPOSE -> R.string.tool_termux_propose
}
