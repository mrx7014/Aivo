package com.mrx7014.aivo.ui.screens.chats

import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.BuildConfig
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.AppIconVariant
import com.mrx7014.aivo.domain.model.ChatFolder
import com.mrx7014.aivo.domain.model.Conversation
import com.mrx7014.aivo.domain.model.ConversationType
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.domain.model.SpaceMode
import com.mrx7014.aivo.ui.components.AivoIconPreview
import com.mrx7014.aivo.ui.components.ChatListModelAvatar
import com.mrx7014.aivo.ui.components.ChatListModelBadgeResolver
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode

private val FOLDER_COLOR_PALETTE = listOf(
    0xFF00A896L,
    0xFF3B82F6L,
    0xFF8B5CF6L,
    0xFFEC4899L,
    0xFFF59E0BL,
    0xFF10B981L,
    0xFFEF4444L
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatsScreen(
    selectedConversationId: String?,
    onOpenConversation: (String) -> Unit,
    onOpenSpaceWebView: (spaceId: String, conversationId: String) -> Unit = { _, _ -> },
    onOpenGhostChat: () -> Unit = {},
    appIcon: AppIconVariant = AppIconVariant.DEFAULT,
    extraBottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    viewModel: ChatsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isUncensored = LocalUncensoredMode.current
    val context = LocalContext.current
    val defaultChatTitle = stringResource(R.string.chat_default_title)

    var renamingConv by remember { mutableStateOf<Conversation?>(null) }
    var deletingConv by remember { mutableStateOf<Conversation?>(null) }
    var movingConv by remember { mutableStateOf<Conversation?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<ChatFolder?>(null) }

    LaunchedEffect(state.exportedShareText) {
        val export = state.exportedShareText ?: return@LaunchedEffect
        val safeName = export.first
            .replace(Regex("[^a-zA-Z0-9._\\-\\u0600-\\u06FF ]"), "_")
            .trim()
            .ifBlank { "aivo_export.txt" }
        val mime = if (safeName.endsWith(".json", ignoreCase = true)) "application/json" else "text/markdown"
        val fileIntent = runCatching {
            val exportDir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = java.io.File(exportDir, safeName)
            outFile.writeText(export.second)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_SUBJECT, safeName)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrElse {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, safeName)
                putExtra(Intent.EXTRA_TEXT, export.second)
            }
        }
        context.startActivity(Intent.createChooser(fileIntent, safeName))
        viewModel.consumeExport()
    }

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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AivoIconPreview(
                            variant = if (isUncensored) AppIconVariant.XORTRON_CREST else appIcon,
                            size = 34.dp,
                            cornerRadius = if (isUncensored) 6.dp else 10.dp
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isUncensored) stringResource(R.string.aivo_dark_title) else stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isUncensored) DarkwebCrimson else MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(if (isUncensored) 4.dp else 99.dp),
                                    color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (isUncensored) {
                                Text(
                                    text = stringResource(R.string.aivo_dark_mode_on),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkwebCrimsonBright.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                },
                actions = {
                    Surface(
                        onClick = onOpenGhostChat,
                        shape = RoundedCornerShape(if (isUncensored) 8.dp else 99.dp),
                        color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSecondaryContainer,
                        border = if (isUncensored) BorderStroke(1.dp, DarkwebCrimson) else null,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = stringResource(R.string.ghost_mode_new_chat),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.ghost_mode_pill_label),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.createNewChat(defaultChatTitle, onOpenConversation) },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.chats_new)) },
                modifier = Modifier.padding(bottom = extraBottomPadding)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                placeholder = { Text(stringResource(R.string.chats_search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (state.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear))
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Colored Chat Folders Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = state.selectedFolderId == null,
                    onClick = { viewModel.selectFolder(null) },
                    label = { Text(stringResource(R.string.folder_all)) }
                )
                state.folders.forEach { folder ->
                    val isSelected = state.selectedFolderId == folder.id
                    val dotColor = Color(folder.colorHex.toInt())
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) dotColor else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = { viewModel.selectFolder(if (isSelected) null else folder.id) },
                                onLongClick = { editingFolder = folder }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                FilterChip(
                    selected = false,
                    onClick = { showCreateFolderDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.folder_new)) }
                )
            }

            if (state.pinned.isEmpty() && state.recent.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 32.dp, end = 32.dp, top = 32.dp, bottom = 32.dp + extraBottomPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        )
                        Text(
                            text = stringResource(R.string.chats_empty_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.chats_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val foldersById = remember(state.folders) { state.folders.associateBy { it.id } }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 96.dp + extraBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.pinned.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.chats_pinned_section),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(state.pinned, key = { "pin_${it.id}" }) { conv ->
                            val space = conv.spaceId?.let { state.spacesById[it] }
                            val resolvedProviderName = conv.lastModelProviderName?.takeIf { it.isNotBlank() }
                                ?: conv.providerId?.let { state.providerNamesById[it] }
                            ConversationRow(
                                conversation = conv,
                                space = space,
                                providerName = resolvedProviderName,
                                folder = conv.folderId?.let { foldersById[it] },
                                isSelected = conv.id == selectedConversationId,
                                isUncensored = isUncensored,
                                onClick = {
                                    if (conv.conversationType == ConversationType.SPACE && space != null &&
                                        (space.effectiveMode == SpaceMode.WEBVIEW || space.effectiveMode == SpaceMode.PENDING)
                                    ) {
                                        onOpenSpaceWebView(space.id, conv.id)
                                    } else {
                                        onOpenConversation(conv.id)
                                    }
                                },
                                onTogglePin = { viewModel.togglePin(conv) },
                                onMoveToFolder = { movingConv = conv },
                                onRename = { renamingConv = conv },
                                onExportMd = { viewModel.exportMarkdown(conv) },
                                onExportJson = { viewModel.exportJson(conv) },
                                onDelete = { deletingConv = conv }
                            )
                        }
                    }

                    if (state.recent.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.chats_recent_section),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        items(state.recent, key = { it.id }) { conv ->
                            val space = conv.spaceId?.let { state.spacesById[it] }
                            val resolvedProviderName = conv.lastModelProviderName?.takeIf { it.isNotBlank() }
                                ?: conv.providerId?.let { state.providerNamesById[it] }
                            ConversationRow(
                                conversation = conv,
                                space = space,
                                providerName = resolvedProviderName,
                                folder = conv.folderId?.let { foldersById[it] },
                                isSelected = conv.id == selectedConversationId,
                                isUncensored = isUncensored,
                                onClick = {
                                    if (conv.conversationType == ConversationType.SPACE && space != null &&
                                        (space.effectiveMode == SpaceMode.WEBVIEW || space.effectiveMode == SpaceMode.PENDING)
                                    ) {
                                        onOpenSpaceWebView(space.id, conv.id)
                                    } else {
                                        onOpenConversation(conv.id)
                                    }
                                },
                                onTogglePin = { viewModel.togglePin(conv) },
                                onMoveToFolder = { movingConv = conv },
                                onRename = { renamingConv = conv },
                                onExportMd = { viewModel.exportMarkdown(conv) },
                                onExportJson = { viewModel.exportJson(conv) },
                                onDelete = { deletingConv = conv }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        FolderEditorDialog(
            initialName = "",
            initialColor = FOLDER_COLOR_PALETTE.first(),
            isEdit = false,
            onDismiss = { showCreateFolderDialog = false },
            onSave = { name, color ->
                viewModel.createFolder(name, color)
                showCreateFolderDialog = false
            }
        )
    }

    editingFolder?.let { folder ->
        FolderEditorDialog(
            initialName = folder.name,
            initialColor = folder.colorHex,
            isEdit = true,
            onDismiss = { editingFolder = null },
            onDelete = {
                viewModel.deleteFolder(folder.id)
                editingFolder = null
            },
            onSave = { name, color ->
                viewModel.renameFolder(folder.id, name, color)
                editingFolder = null
            }
        )
    }

    movingConv?.let { conv ->
        AlertDialog(
            onDismissRequest = { movingConv = null },
            title = { Text(stringResource(R.string.folder_move_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (conv.folderId == null) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.assignFolder(conv.id, null)
                                movingConv = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.folder_none))
                        }
                    }
                    state.folders.forEach { f ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (conv.folderId == f.id) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.assignFolder(conv.id, f.id)
                                    movingConv = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(f.colorHex.toInt()))
                                )
                                Text(f.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    movingConv = null
                    showCreateFolderDialog = true
                }) {
                    Text(stringResource(R.string.folder_new))
                }
            },
            dismissButton = {
                TextButton(onClick = { movingConv = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    renamingConv?.let { conv ->
        var titleInput by remember(conv.id) { mutableStateOf(conv.title) }
        AlertDialog(
            onDismissRequest = { renamingConv = null },
            title = { Text(stringResource(R.string.chats_rename)) },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.rename(conv.id, titleInput)
                        renamingConv = null
                    },
                    enabled = titleInput.isNotBlank()
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingConv = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    deletingConv?.let { conv ->
        AlertDialog(
            onDismissRequest = { deletingConv = null },
            title = { Text(stringResource(R.string.chats_delete_confirm_title)) },
            text = { Text(stringResource(R.string.chats_delete_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.delete(conv.id)
                        deletingConv = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingConv = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun FolderEditorDialog(
    initialName: String,
    initialColor: Long,
    isEdit: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var colorHex by remember { mutableLongStateOf(initialColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (isEdit) R.string.folder_edit_title else R.string.folder_create_title
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.folder_name_label)) },
                    placeholder = { Text(stringResource(R.string.folder_name_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FOLDER_COLOR_PALETTE.forEach { hex ->
                        val selected = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(if (selected) 32.dp else 26.dp)
                                .clip(CircleShape)
                                .background(Color(hex.toInt()))
                                .then(
                                    if (selected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, colorHex) },
                enabled = name.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            Row {
                if (isEdit && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    )
}

@Composable
private fun ConversationRow(
    conversation: Conversation,
    space: SpaceConfig?,
    providerName: String?,
    folder: ChatFolder?,
    isSelected: Boolean,
    isUncensored: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onMoveToFolder: () -> Unit,
    onRename: () -> Unit,
    onExportMd: () -> Unit,
    onExportJson: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val outerLayoutDirection = LocalLayoutDirection.current
    val isSpaceChat = conversation.conversationType == ConversationType.SPACE || space != null
    val subtitleText = remember(isSpaceChat, space?.name, conversation.modelId, providerName) {
        if (isSpaceChat) {
            space?.name?.takeIf { it.isNotBlank() }
                ?: providerName?.takeIf { it.isNotBlank() }
                ?: ""
        } else {
            ChatListModelBadgeResolver.resolve(conversation.modelId, providerName).displayName
        }
    }
    val activityTimeText = remember(conversation.updatedAt) {
        if (conversation.updatedAt > 0L) {
            DateUtils.getRelativeTimeSpanString(
                conversation.updatedAt,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
            ).toString()
        } else {
            ""
        }
    }

    val containerColor = when {
        isUncensored && isSelected -> DarkwebBlood.copy(alpha = 0.72f)
        isUncensored -> DarkwebSurface.copy(alpha = 0.88f)
        isSelected -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val cardBorder = if (isUncensored) {
        BorderStroke(1.dp, if (isSelected) DarkwebCrimson else DarkwebBorder)
    } else {
        null
    }

    Card(
        shape = RoundedCornerShape(if (isUncensored) 10.dp else 20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        // Keep the 40dp circular logo pinned to the physical left in both LTR and RTL,
        // while restoring the active LayoutDirection inside the text column so Arabic renders
        // and aligns naturally.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isSpaceChat) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_brand_huggingface),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    ChatListModelAvatar(
                        modelId = conversation.modelId,
                        providerName = providerName,
                        isUncensored = isUncensored,
                        size = 40.dp
                    )
                }

                CompositionLocalProvider(LocalLayoutDirection provides outerLayoutDirection) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (conversation.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = conversation.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDirection = TextDirection.Content
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (folder != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(folder.colorHex.toInt()).copy(alpha = 0.18f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color(folder.colorHex.toInt()))
                                        )
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (subtitleText.isNotBlank() || activityTimeText.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (subtitleText.isNotBlank()) {
                                    Text(
                                        text = subtitleText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDirection = TextDirection.Content
                                        ),
                                        color = if (isUncensored) DarkwebTextMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                                if (activityTimeText.isNotBlank()) {
                                    Text(
                                        text = activityTimeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUncensored) DarkwebTextMuted.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.action_more_options)
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides outerLayoutDirection) {
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (conversation.isPinned) R.string.chats_unpin
                                            else R.string.chats_pin
                                        )
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.folder_move_action)) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onMoveToFolder()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chats_rename)) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onRename()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chats_export_md)) },
                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onExportMd()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chats_export_json)) },
                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onExportJson()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete)) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
