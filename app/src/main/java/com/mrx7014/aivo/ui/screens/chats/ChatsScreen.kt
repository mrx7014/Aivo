package com.mrx7014.aivo.ui.screens.chats

import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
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
import com.mrx7014.aivo.ui.components.AivoHapticKind
import com.mrx7014.aivo.ui.components.AivoHaptics
import com.mrx7014.aivo.ui.components.AivoIconPreview
import com.mrx7014.aivo.ui.components.ChatListModelAvatar
import com.mrx7014.aivo.ui.components.ChatListModelBadgeResolver
import com.mrx7014.aivo.ui.components.ChatListSkeleton
import com.mrx7014.aivo.ui.components.LocalReduceMotion
import com.mrx7014.aivo.ui.components.TourTargetId
import com.mrx7014.aivo.ui.components.aivoSharedBounds
import com.mrx7014.aivo.ui.components.aivoSharedElement
import com.mrx7014.aivo.ui.components.rememberCollapsibleControlsVisible
import com.mrx7014.aivo.ui.components.sharedChatLogoKey
import com.mrx7014.aivo.ui.components.sharedChatTitleKey
import com.mrx7014.aivo.ui.components.tourSpotlightTarget
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import kotlinx.coroutines.launch

private val FOLDER_COLOR_PALETTE = listOf(
    0xFF00A896L,
    0xFF3B82F6L,
    0xFF8B5CF6L,
    0xFFEC4899L,
    0xFFF59E0BL,
    0xFF10B981L,
    0xFFEF4444L
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    selectedConversationId: String?,
    onOpenConversation: (String) -> Unit,
    onOpenSpaceWebView: (spaceId: String, conversationId: String) -> Unit = { _, _ -> },
    onOpenGhostChat: () -> Unit = {},
    onOpenSavedLibrary: () -> Unit = {},
    appIcon: AppIconVariant = AppIconVariant.DEFAULT,
    isSimpleMode: Boolean = false,
    extraBottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    viewModel: ChatsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isUncensored = LocalUncensoredMode.current
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    val defaultChatTitle = stringResource(R.string.chat_default_title)
    val pinnedToast = stringResource(R.string.chats_pinned_toast)
    val unpinnedToast = stringResource(R.string.chats_unpinned_toast)
    val deletedToast = stringResource(R.string.chats_deleted_toast)
    val undoLabel = stringResource(R.string.action_undo)

    var actionSheetConv by remember { mutableStateOf<Conversation?>(null) }
    var renamingConv by remember { mutableStateOf<Conversation?>(null) }
    var deletingConv by remember { mutableStateOf<Conversation?>(null) }
    var movingConv by remember { mutableStateOf<Conversation?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<ChatFolder?>(null) }
    var pendingDeleteIds by remember { mutableStateOf(setOf<String>()) }

    val filtersVisible = rememberCollapsibleControlsVisible(
        listState = listState,
        forceVisible = state.searchQuery.isNotBlank() || state.selectedFolderId != null
    )
    val imeOpen = WindowInsets.ime.getBottom(density) > 0

    // Commit any soft-deleted conversations if user navigates away before the Undo snackbar times out.
    DisposableEffect(Unit) {
        onDispose {
            pendingDeleteIds.forEach { id -> viewModel.delete(id) }
        }
    }

    val performSwipePin: (Conversation) -> Unit = { conv ->
        AivoHaptics.perform(view, AivoHapticKind.LONG_PRESS)
        val willPin = !conv.isPinned
        viewModel.togglePin(conv)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = if (willPin) pinnedToast else unpinnedToast,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.togglePin(conv.copy(isPinned = willPin))
            }
        }
    }

    val performSwipeDelete: (Conversation) -> Unit = { conv ->
        AivoHaptics.perform(view, AivoHapticKind.LONG_PRESS)
        pendingDeleteIds = pendingDeleteIds + conv.id
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = deletedToast,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                pendingDeleteIds = pendingDeleteIds - conv.id
            } else if (conv.id in pendingDeleteIds) {
                pendingDeleteIds = pendingDeleteIds - conv.id
                viewModel.delete(conv.id)
            }
        }
    }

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
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                colors = if (isUncensored) {
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = DarkwebSurface.copy(alpha = 0.88f),
                        scrolledContainerColor = DarkwebSurface.copy(alpha = 0.94f)
                    )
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
                                    color = if (isUncensored) DarkwebCrimson else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(if (isUncensored) 4.dp else 99.dp),
                                    color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (isUncensored) {
                                Text(
                                    text = stringResource(R.string.aivo_dark_mode_on),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkwebCrimsonBright.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (!isUncensored && !isSimpleMode) {
                        IconButton(onClick = onOpenSavedLibrary) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmarks,
                                contentDescription = stringResource(R.string.saved_library_title)
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenGhostChat,
                        shape = RoundedCornerShape(if (isUncensored) 8.dp else 99.dp),
                        color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isUncensored) DarkwebCrimson else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .let { mod ->
                                mod.tourTargetPrivate()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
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
        bottomBar = {
            // One-hand bottom dock holding Search + the single primary "New chat" CTA.
            Surface(
                color = if (isUncensored) DarkwebSurface.copy(alpha = 0.94f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = if (isUncensored) 0.dp else 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(bottom = if (imeOpen) 0.dp else extraBottomPadding)
                ) {
                    HorizontalDivider(
                        color = if (isUncensored) DarkwebBorder
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.chats_search_hint),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = if (state.searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.action_clear)
                                        )
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { viewModel.createNewChat(defaultChatTitle, onOpenConversation) },
                            shape = RoundedCornerShape(if (isUncensored) 10.dp else 24.dp),
                            colors = if (isUncensored) {
                                ButtonDefaults.buttonColors(
                                    containerColor = DarkwebCrimson,
                                    contentColor = Color.White
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .tourTargetNewChat()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.chats_new),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.chats_new),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Collapsing folders filter bar (hidden in Simple mode without deleting folders)
            AnimatedVisibility(
                visible = !isSimpleMode && filtersVisible,
                enter = com.mrx7014.aivo.ui.components.AivoMotion.expandEnter(reduceMotion),
                exit = com.mrx7014.aivo.ui.components.AivoMotion.collapseExit(reduceMotion)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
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
                                    onLongClick = {
                                        AivoHaptics.perform(view, AivoHapticKind.LONG_PRESS)
                                        editingFolder = folder
                                    }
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
            }

            val visiblePinned = remember(state.pinned, pendingDeleteIds) {
                state.pinned.filterNot { it.id in pendingDeleteIds }
            }
            val visibleRecent = remember(state.recent, pendingDeleteIds) {
                state.recent.filterNot { it.id in pendingDeleteIds }
            }

            if (!state.isLoaded) {
                ChatListSkeleton(
                    extraBottomPadding = 0.dp,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (visiblePinned.isEmpty() && visibleRecent.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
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
                            tint = if (isUncensored) DarkwebCrimsonBright.copy(alpha = 0.75f)
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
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
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (visiblePinned.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.chats_pinned_section),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(visiblePinned, key = { "pin_${it.id}" }) { conv ->
                            val space = conv.spaceId?.let { state.spacesById[it] }
                            val resolvedProviderName = conv.lastModelProviderName?.takeIf { it.isNotBlank() }
                                ?: conv.providerId?.let { state.providerNamesById[it] }
                            val resolvedProviderPreset = conv.providerId?.let { state.providerPresetsById[it] }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = com.mrx7014.aivo.ui.components.AivoMotion.shortTween(reduceMotion),
                                        placementSpec = com.mrx7014.aivo.ui.components.AivoMotion.listPlacementSpec(reduceMotion),
                                        fadeOutSpec = com.mrx7014.aivo.ui.components.AivoMotion.shortTween(reduceMotion)
                                    )
                            ) {
                                SwipeableConversationItem(
                                    conversation = conv,
                                    isUncensored = isUncensored,
                                    onSwipePin = { performSwipePin(conv) },
                                    onSwipeDelete = { performSwipeDelete(conv) }
                                ) {
                                    ConversationRow(
                                        conversation = conv,
                                        space = space,
                                        providerName = resolvedProviderName,
                                        providerPreset = resolvedProviderPreset,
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
                                        onOpenActions = { actionSheetConv = conv }
                                    )
                                }
                            }
                        }
                    }

                    if (visibleRecent.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.chats_recent_section),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        items(visibleRecent, key = { it.id }) { conv ->
                            val space = conv.spaceId?.let { state.spacesById[it] }
                            val resolvedProviderName = conv.lastModelProviderName?.takeIf { it.isNotBlank() }
                                ?: conv.providerId?.let { state.providerNamesById[it] }
                            val resolvedProviderPreset = conv.providerId?.let { state.providerPresetsById[it] }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = com.mrx7014.aivo.ui.components.AivoMotion.shortTween(reduceMotion),
                                        placementSpec = com.mrx7014.aivo.ui.components.AivoMotion.listPlacementSpec(reduceMotion),
                                        fadeOutSpec = com.mrx7014.aivo.ui.components.AivoMotion.shortTween(reduceMotion)
                                    )
                            ) {
                                SwipeableConversationItem(
                                    conversation = conv,
                                    isUncensored = isUncensored,
                                    onSwipePin = { performSwipePin(conv) },
                                    onSwipeDelete = { performSwipeDelete(conv) }
                                ) {
                                    ConversationRow(
                                        conversation = conv,
                                        space = space,
                                        providerName = resolvedProviderName,
                                        providerPreset = resolvedProviderPreset,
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
                                        onOpenActions = { actionSheetConv = conv }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Item 28: Conversation actions menu rendered as a thumb-reachable ModalBottomSheet
    actionSheetConv?.let { conv ->
        ConversationActionsBottomSheet(
            conversation = conv,
            onDismiss = { actionSheetConv = null },
            onTogglePin = {
                actionSheetConv = null
                performSwipePin(conv)
            },
            onMoveToFolder = {
                actionSheetConv = null
                movingConv = conv
            },
            onRename = {
                actionSheetConv = null
                renamingConv = conv
            },
            onExportMd = {
                actionSheetConv = null
                viewModel.exportMarkdown(conv)
            },
            onExportJson = {
                actionSheetConv = null
                viewModel.exportJson(conv)
            },
            onDelete = {
                actionSheetConv = null
                deletingConv = conv
            }
        )
    }

    if (showCreateFolderDialog) {
        FolderEditorDialog(
            initialName = "",
            initialColor = FOLDER_COLOR_PALETTE.first(),
            initialSystemPrompt = "",
            initialDefaultProviderId = null,
            initialDefaultModelId = null,
            providers = state.providers,
            isUncensored = isUncensored,
            isEdit = false,
            onDismiss = { showCreateFolderDialog = false },
            onSave = { name, color, systemPrompt, defaultProviderId, defaultModelId ->
                viewModel.createFolder(
                    name = name,
                    colorHex = color,
                    systemPrompt = systemPrompt,
                    defaultProviderId = defaultProviderId,
                    defaultModelId = defaultModelId
                )
                showCreateFolderDialog = false
            }
        )
    }

    editingFolder?.let { folder ->
        FolderEditorDialog(
            initialName = folder.name,
            initialColor = folder.colorHex,
            initialSystemPrompt = folder.systemPrompt,
            initialDefaultProviderId = folder.defaultProviderId,
            initialDefaultModelId = folder.defaultModelId,
            providers = state.providers,
            isUncensored = isUncensored,
            isEdit = true,
            onDismiss = { editingFolder = null },
            onDelete = {
                viewModel.deleteFolder(folder.id)
                editingFolder = null
            },
            onSave = { name, color, systemPrompt, defaultProviderId, defaultModelId ->
                viewModel.updateFolder(
                    folderId = folder.id,
                    name = name,
                    colorHex = color,
                    systemPrompt = systemPrompt,
                    defaultProviderId = defaultProviderId,
                    defaultModelId = defaultModelId
                )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationActionsBottomSheet(
    conversation: Conversation,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onMoveToFolder: () -> Unit,
    onRename: () -> Unit,
    onExportMd: () -> Unit,
    onExportJson: () -> Unit,
    onDelete: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = conversation.title.ifBlank { stringResource(R.string.conversation_actions_sheet_title) },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    textDirection = TextDirection.Content
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            HorizontalDivider(modifier = Modifier.padding(bottom = 4.dp))

            SheetActionItem(
                icon = Icons.Rounded.PushPin,
                label = stringResource(if (conversation.isPinned) R.string.chats_unpin else R.string.chats_pin),
                onClick = onTogglePin
            )
            SheetActionItem(
                icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                label = stringResource(R.string.folder_move_action),
                onClick = onMoveToFolder
            )
            SheetActionItem(
                icon = Icons.Rounded.Edit,
                label = stringResource(R.string.chats_rename),
                onClick = onRename
            )
            SheetActionItem(
                icon = Icons.Rounded.Share,
                label = stringResource(R.string.chats_export_md),
                onClick = onExportMd
            )
            SheetActionItem(
                icon = Icons.Rounded.Share,
                label = stringResource(R.string.chats_export_json),
                onClick = onExportJson
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            SheetActionItem(
                icon = Icons.Rounded.Delete,
                label = stringResource(R.string.action_delete),
                tint = MaterialTheme.colorScheme.error,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SwipeableConversationItem(
    conversation: Conversation,
    isUncensored: Boolean,
    onSwipePin: () -> Unit,
    onSwipeDelete: () -> Unit,
    content: @Composable () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onSwipePin()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeDelete()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    val shape = RoundedCornerShape(if (isUncensored) 8.dp else 18.dp)

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val isPinSwipe = direction == SwipeToDismissBoxValue.StartToEnd
            val isDeleteSwipe = direction == SwipeToDismissBoxValue.EndToStart
            val bgColor = when {
                isPinSwipe -> if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.secondaryContainer
                isDeleteSwipe -> MaterialTheme.colorScheme.errorContainer
                else -> Color.Transparent
            }
            val fgColor = when {
                isPinSwipe -> if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSecondaryContainer
                isDeleteSwipe -> MaterialTheme.colorScheme.onErrorContainer
                else -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isPinSwipe) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                if (isPinSwipe || isDeleteSwipe) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isPinSwipe) Icons.Rounded.PushPin else Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(
                                when {
                                    isDeleteSwipe -> R.string.chats_swipe_delete
                                    conversation.isPinned -> R.string.chats_swipe_unpin
                                    else -> R.string.chats_swipe_pin
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = fgColor,
                            maxLines = 1
                        )
                    }
                }
            }
        },
        content = { content() }
    )
}

@Composable
private fun FolderEditorDialog(
    initialName: String,
    initialColor: Long,
    initialSystemPrompt: String,
    initialDefaultProviderId: String?,
    initialDefaultModelId: String?,
    providers: List<com.mrx7014.aivo.domain.model.ProviderConfig>,
    isUncensored: Boolean,
    isEdit: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (
        name: String,
        colorHex: Long,
        systemPrompt: String,
        defaultProviderId: String?,
        defaultModelId: String?
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var colorHex by remember { mutableLongStateOf(initialColor) }
    var systemPrompt by remember { mutableStateOf(initialSystemPrompt) }
    var selectedProviderId by remember { mutableStateOf(initialDefaultProviderId) }
    var defaultModelId by remember { mutableStateOf(initialDefaultModelId.orEmpty()) }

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.folder_name_label)) },
                    placeholder = { Text(stringResource(R.string.folder_name_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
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
                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    label = { Text(stringResource(R.string.folder_instructions_label)) },
                    placeholder = { Text(stringResource(R.string.folder_instructions_placeholder)) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!isUncensored && providers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.folder_default_model_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedProviderId == null,
                                onClick = {
                                    selectedProviderId = null
                                    defaultModelId = ""
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.folder_default_model_none),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                            providers.forEach { prov ->
                                FilterChip(
                                    selected = selectedProviderId == prov.id,
                                    onClick = {
                                        selectedProviderId = prov.id
                                        if (defaultModelId.isBlank()) {
                                            defaultModelId = prov.defaultModel
                                                .ifBlank { prov.preset.suggestedDefaultModel }
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = prov.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                        if (selectedProviderId != null) {
                            val chosenProvider = providers.firstOrNull { it.id == selectedProviderId }
                            OutlinedTextField(
                                value = defaultModelId,
                                onValueChange = { defaultModelId = it },
                                label = { Text(stringResource(R.string.settings_provider_default_model)) },
                                placeholder = {
                                    Text(chosenProvider?.preset?.modelPlaceholder.orEmpty())
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.folder_precedence_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        colorHex,
                        systemPrompt.trim(),
                        selectedProviderId,
                        defaultModelId.trim().ifBlank { null }
                    )
                },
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
    providerPreset: com.mrx7014.aivo.domain.model.ProviderPreset? = null,
    folder: ChatFolder?,
    isSelected: Boolean,
    isUncensored: Boolean,
    onClick: () -> Unit,
    onOpenActions: () -> Unit
) {
    val outerLayoutDirection = LocalLayoutDirection.current
    val isSpaceChat = conversation.conversationType == ConversationType.SPACE || space != null
    val subtitleText = remember(isSpaceChat, space?.name, conversation.modelId, providerName, providerPreset) {
        if (isSpaceChat) {
            space?.name?.takeIf { it.isNotBlank() }
                ?: providerName?.takeIf { it.isNotBlank() }
                ?: ""
        } else {
            ChatListModelBadgeResolver.resolve(conversation.modelId, providerName, providerPreset).displayName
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
                val logoSharedModifier = Modifier.aivoSharedElement(sharedChatLogoKey(conversation.id))
                if (isSpaceChat) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = logoSharedModifier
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
                        providerPreset = providerPreset,
                        isUncensored = isUncensored,
                        size = 40.dp,
                        modifier = logoSharedModifier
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
                                    tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = conversation.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDirection = TextDirection.Content
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .aivoSharedBounds(sharedChatTitleKey(conversation.id))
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

                IconButton(onClick = onOpenActions) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.action_more_options)
                    )
                }
            }
        }
    }
}

private fun Modifier.tourTargetPrivate(): Modifier =
    tourSpotlightTarget(TourTargetId.PRIVATE_CHAT)

private fun Modifier.tourTargetNewChat(): Modifier =
    tourSpotlightTarget(TourTargetId.NEW_CHAT)
