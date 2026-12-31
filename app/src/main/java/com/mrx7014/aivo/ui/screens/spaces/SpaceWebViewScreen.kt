package com.mrx7014.aivo.ui.screens.spaces

import android.Manifest
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.SpaceRepository
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.SpaceConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class SpaceWebViewUiState(
    val space: SpaceConfig? = null,
    val conversationId: String? = null,
    val savedMessages: List<ChatMessage> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SpaceWebViewViewModel @Inject constructor(
    private val spaceRepository: SpaceRepository,
    private val chatRepository: ChatRepository,
    val webViewPool: SpaceWebViewPool,
    val json: Json
) : ViewModel() {

    private val spaceIdFlow = MutableStateFlow<String?>(null)
    private val conversationIdFlow = MutableStateFlow<String?>(null)

    private val spaceFlow = spaceIdFlow.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(null) else spaceRepository.observeSpace(id)
    }

    private val messagesFlow = conversationIdFlow.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else chatRepository.observeMessages(id)
    }

    val uiState: StateFlow<SpaceWebViewUiState> = combine(
        spaceFlow,
        conversationIdFlow,
        messagesFlow
    ) { space, convId, msgs ->
        SpaceWebViewUiState(
            space = space,
            conversationId = convId,
            savedMessages = msgs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpaceWebViewUiState()
    )

    fun bind(spaceId: String, conversationId: String?) {
        spaceIdFlow.value = spaceId
        if (!conversationId.isNullOrBlank()) {
            conversationIdFlow.value = conversationId
        } else {
            viewModelScope.launch {
                val space = spaceRepository.getSpace(spaceId) ?: return@launch
                val conv = chatRepository.getOrCreateSpaceConversation(space)
                conversationIdFlow.value = conv.id
            }
        }
    }

    fun persistWebViewState(spaceId: String, lastUrl: String?, scrollY: Int) {
        viewModelScope.launch {
            spaceRepository.updateWebViewState(spaceId, lastUrl, scrollY)
        }
    }

    fun recordCapturedTurn(turn: CapturedSpaceTurn) {
        val convId = conversationIdFlow.value ?: return
        val spaceName = uiState.value.space?.name.orEmpty().ifBlank { "Space" }
        viewModelScope.launch {
            chatRepository.saveWebViewCapturedTurn(
                conversationId = convId,
                turnKey = turn.turnKey,
                role = turn.role,
                content = turn.text,
                spaceName = spaceName
            )
        }
    }

    fun createNewSpaceChat(onCreated: (String) -> Unit) {
        val space = uiState.value.space ?: return
        viewModelScope.launch {
            val conv = chatRepository.createSpaceConversation(space)
            conversationIdFlow.value = conv.id
            onCreated(conv.id)
        }
    }

    fun clearSpaceWebData(space: SpaceConfig) {
        webViewPool.clearSpaceWebData(space.id, space.directUrl)
        viewModelScope.launch {
            spaceRepository.updateWebViewState(space.id, null, 0)
        }
    }
}

/**
 * Hardened WebView host for Hugging Face Spaces in `WEBVIEW` mode.
 *
 * Security invariants (Task 2.7):
 * - Zero `addJavascriptInterface`. Transcript capture uses `WebViewCompat.addWebMessageListener`
 *   strictly restricted to the Space's exact HTTPS origin (`https://<subdomain>.hf.space`).
 * - File & content URL access disabled in [SpaceWebViewPool].
 * - Navigation allowed ONLY to the Space's own origin and `huggingface.co`; all other URLs
 *   open in a Chrome Custom Tab.
 * - Microphone permission (`RECORD_AUDIO`) requested ONLY on explicit page request.
 * - Keeps at most 3 WebViews alive in [SpaceWebViewPool] across tab switches & rotation,
 *   saving URL & scroll position before eviction.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpaceWebViewScreen(
    spaceId: String,
    conversationId: String?,
    onBack: () -> Unit,
    onConversationChanged: (String) -> Unit = {},
    viewModel: SpaceWebViewViewModel = hiltViewModel()
) {
    LaunchedEffect(spaceId, conversationId) {
        viewModel.bind(spaceId, conversationId)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val space = state.space
    val context = LocalContext.current
    val defaultWebViewError by rememberUpdatedState(stringResource(R.string.spaces_webview_error))
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var menuExpanded by remember { mutableStateOf(false) }
    var showFullDescriptionDialog by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var isWakingUp by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var showGoogleSignInHint by remember { mutableStateOf(false) }
    var historyCaptureSupported by remember { mutableStateOf<Boolean?>(null) }
    var livePageTurnCount by remember { mutableIntStateOf(-1) }
    var canGoBackInWebView by remember { mutableStateOf(false) }

    var pendingFileChooserCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingMicPermissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFileChooserCallback?.onReceiveValue(uris.toTypedArray())
        pendingFileChooserCallback = null
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val req = pendingMicPermissionRequest
        pendingMicPermissionRequest = null
        if (req != null) {
            if (granted) {
                runCatching { req.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) }
            } else {
                runCatching { req.deny() }
            }
        }
    }

    val webViewRef = remember { mutableStateOf<WebView?>(null) }

    BackHandler(enabled = canGoBackInWebView) {
        val wv = webViewRef.value
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    val dataClearedTemplate = stringResource(R.string.spaces_webview_data_cleared)
    val downloadStartedTemplate = stringResource(R.string.spaces_webview_download_started)
    val contextCopiedMsg = stringResource(R.string.spaces_webview_context_copied)

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            val wv = webViewRef.value
                            if (space != null && wv != null) {
                                viewModel.persistWebViewState(space.id, wv.url, wv.scrollY)
                            }
                            onBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = space != null) { showFullDescriptionDialog = true }
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_brand_huggingface),
                            contentDescription = null,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = space?.name ?: stringResource(R.string.spaces_label),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val desc = space?.description?.takeIf { it.isNotBlank() } ?: space?.repoId.orEmpty()
                            if (desc.isNotBlank()) {
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showHistorySheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.spaces_webview_menu_history)
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.action_more_options)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.spaces_webview_menu_reload)) },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    loadError = null
                                    webViewRef.value?.reload()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.spaces_webview_menu_history)) },
                                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showHistorySheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.spaces_webview_menu_new_chat)) },
                                leadingIcon = { Icon(Icons.Rounded.AddComment, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.createNewSpaceChat { newId ->
                                        onConversationChanged(newId)
                                        if (space != null) {
                                            webViewRef.value?.loadUrl(space.directUrl)
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.spaces_webview_menu_open_browser)) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    val url = webViewRef.value?.url?.takeIf { it.startsWith("https://") }
                                        ?: space?.directUrl
                                    if (!url.isNullOrBlank()) {
                                        openInCustomTab(context, url)
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.spaces_webview_menu_clear_data)) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    if (space != null) {
                                        viewModel.clearSpaceWebData(space)
                                        webViewRef.value?.loadUrl(space.directUrl)
                                        Toast.makeText(
                                            context,
                                            String.format(dataClearedTemplate, space.name),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading && loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            AnimatedVisibility(visible = isWakingUp) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(R.string.spaces_webview_waking),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { webViewRef.value?.reload() }) {
                            Text(stringResource(R.string.chat_retry))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showGoogleSignInHint) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.spaces_webview_google_login_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                val target = space?.directUrl ?: return@TextButton
                                openInCustomTab(context, target)
                            }
                        ) {
                            Text(stringResource(R.string.spaces_webview_menu_open_browser))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = historyCaptureSupported == false && loadError == null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.spaces_webview_history_unsupported),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(visible = livePageTurnCount == 0 && state.savedMessages.isNotEmpty() && historyCaptureSupported == true) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.spaces_webview_session_lost),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                val snippet = buildLastContextText(state.savedMessages)
                                clipboard.setText(AnnotatedString(snippet))
                                Toast.makeText(context, contextCopiedMsg, Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text(stringResource(R.string.spaces_webview_copy_context))
                        }
                    }
                }
            }

            if (space == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val spaceOrigin = remember(space.directUrl) {
                        HuggingFaceUrlParser.extractHttpsOrigin(space.directUrl)
                    }
                    val adapter = remember(space.sdk, space.directUrl) {
                        SpaceTranscriptAdapterRegistry.resolve(space.sdk, space.directUrl)
                    }

                    DisposableEffect(space.id) {
                        onDispose {
                            val wv = webViewRef.value
                            if (wv != null) {
                                viewModel.persistWebViewState(space.id, wv.url, wv.scrollY)
                            }
                            viewModel.webViewPool.detachIfAttached(space.id)
                            pendingFileChooserCallback?.onReceiveValue(null)
                            pendingFileChooserCallback = null
                        }
                    }

                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { containerContext ->
                            val pooled = viewModel.webViewPool.getOrCreate(
                                spaceId = space.id,
                                directUrl = space.directUrl,
                                onEvictSaveState = { evictedId, lastUrl, scrollY ->
                                    viewModel.persistWebViewState(evictedId, lastUrl, scrollY)
                                }
                            )
                            val wv = pooled.webView
                            webViewRef.value = wv

                            // Register origin-restricted WebMessageListener (NEVER addJavascriptInterface!)
                            if (spaceOrigin != null && WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                                runCatching { WebViewCompat.removeWebMessageListener(wv, "aivoSpaceBridge") }
                                runCatching {
                                    WebViewCompat.addWebMessageListener(
                                        wv,
                                        "aivoSpaceBridge",
                                        setOf(spaceOrigin)
                                    ) { _, message, sourceOrigin, isMainFrame, _ ->
                                        if (!isMainFrame) return@addWebMessageListener
                                        if (!sourceOrigin.toString().equals(spaceOrigin, ignoreCase = true)) {
                                            return@addWebMessageListener
                                        }
                                        val payload = message.data ?: return@addWebMessageListener
                                        val parsed = adapter?.parseBridgePayload(payload, viewModel.json)
                                            ?: return@addWebMessageListener
                                        when (parsed) {
                                            is SpaceBridgeEvent.Status -> {
                                                historyCaptureSupported = parsed.supported
                                                livePageTurnCount = parsed.turnCount
                                            }
                                            is SpaceBridgeEvent.CapturedTurn -> {
                                                viewModel.recordCapturedTurn(parsed.turn)
                                            }
                                            is SpaceBridgeEvent.PageMeta -> {
                                                isWakingUp = parsed.isWakingUp
                                                if (parsed.url.startsWith(spaceOrigin, ignoreCase = true)) {
                                                    viewModel.persistWebViewState(space.id, parsed.url, parsed.scrollY)
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                historyCaptureSupported = false
                            }

                            wv.webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString().orEmpty()
                                    if (url.isBlank()) return false
                                    val host = request?.url?.host?.lowercase().orEmpty()
                                    if (host.contains("accounts.google.com")) {
                                        showGoogleSignInHint = true
                                        openInCustomTab(context, url)
                                        return true
                                    }
                                    if (HuggingFaceUrlParser.isAllowedSpaceNavigationUrl(url, space.directUrl)) {
                                        return false
                                    }
                                    openInCustomTab(context, url)
                                    return true
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    isLoading = true
                                    loadError = null
                                    canGoBackInWebView = view?.canGoBack() == true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    canGoBackInWebView = view?.canGoBack() == true
                                    runCatching { CookieManager.getInstance().flush() }

                                    val currentUrl = url.orEmpty()
                                    if (currentUrl.contains("disallowed_useragent", ignoreCase = true) ||
                                        currentUrl.contains("accounts.google.com", ignoreCase = true)
                                    ) {
                                        showGoogleSignInHint = true
                                    }

                                    // Restore saved scroll position on initial restore
                                    if (space.lastScrollY > 0 && currentUrl == space.lastUrl) {
                                        view?.postDelayed({
                                            runCatching { view.scrollTo(0, space.lastScrollY) }
                                        }, 500L)
                                    }

                                    // Inject read-only MutationObserver transcript adapter on exact Space origin only
                                    if (adapter != null && spaceOrigin != null &&
                                        currentUrl.startsWith(spaceOrigin, ignoreCase = true)
                                    ) {
                                        view?.evaluateJavascript(adapter.buildInjectionScript(), null)
                                    } else if (adapter == null) {
                                        historyCaptureSupported = false
                                    }
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        val code = errorResponse?.statusCode ?: 0
                                        if (code == 503 || code == 502 || code == 504) {
                                            isWakingUp = true
                                        } else if (code >= 400) {
                                            loadError = "HTTP $code"
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        isLoading = false
                                        loadError = error?.description?.toString()
                                            ?.takeIf { it.isNotBlank() }
                                            ?: defaultWebViewError
                                    }
                                }
                            }

                            wv.webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                    if (newProgress >= 100) isLoading = false
                                }

                                override fun onShowFileChooser(
                                    webView: WebView?,
                                    filePathCallback: ValueCallback<Array<Uri>>?,
                                    fileChooserParams: FileChooserParams?
                                ): Boolean {
                                    pendingFileChooserCallback?.onReceiveValue(null)
                                    pendingFileChooserCallback = filePathCallback
                                    val accept = fileChooserParams?.acceptTypes
                                        ?.filter { it.isNotBlank() }
                                        ?.toTypedArray()
                                        ?.takeIf { it.isNotEmpty() }
                                        ?: arrayOf("*/*")
                                    runCatching { fileChooserLauncher.launch(accept) }
                                        .onFailure {
                                            pendingFileChooserCallback?.onReceiveValue(null)
                                            pendingFileChooserCallback = null
                                        }
                                    return true
                                }

                                override fun onPermissionRequest(request: PermissionRequest?) {
                                    if (request == null) return
                                    val wantsAudio = request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
                                    if (!wantsAudio) {
                                        request.deny()
                                        return
                                    }
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                                    } else {
                                        pendingMicPermissionRequest = request
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }

                            wv.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                                if (!url.startsWith("https://", ignoreCase = true)) return@setDownloadListener
                                val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                                runCatching {
                                    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                    val req = DownloadManager.Request(Uri.parse(url)).apply {
                                        setMimeType(mimetype)
                                        addRequestHeader("User-Agent", userAgent)
                                        CookieManager.getInstance().getCookie(url)?.let {
                                            addRequestHeader("Cookie", it)
                                        }
                                        setTitle(fileName)
                                        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                                    }
                                    dm.enqueue(req)
                                    Toast.makeText(
                                        context,
                                        String.format(downloadStartedTemplate, fileName),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }.onFailure {
                                    openInCustomTab(context, url)
                                }
                            }

                            val host = FrameLayout(containerContext)
                            host.addView(
                                wv,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT
                                )
                            )

                            if (!pooled.hasLoadedInitialUrl) {
                                pooled.hasLoadedInitialUrl = true
                                val startUrl = space.lastUrl
                                    ?.takeIf { HuggingFaceUrlParser.isAllowedSpaceNavigationUrl(it, space.directUrl) }
                                    ?: space.directUrl
                                wv.loadUrl(startUrl)
                            } else {
                                isLoading = false
                                canGoBackInWebView = wv.canGoBack()
                            }
                            host
                        }
                    )

                    if (loadError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(28.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.spaces_webview_error),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = loadError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            loadError = null
                                            isLoading = true
                                            webViewRef.value?.loadUrl(space.directUrl)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.chat_retry))
                                    }
                                    OutlinedButton(onClick = { openInCustomTab(context, space.directUrl) }) {
                                        Text(stringResource(R.string.spaces_webview_menu_open_browser))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullDescriptionDialog && space != null) {
        AlertDialog(
            onDismissRequest = { showFullDescriptionDialog = false },
            title = { Text(space.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = space.description.ifBlank { space.name },
                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content)
                    )
                    Text(
                        text = space.repoId,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showFullDescriptionDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.spaces_webview_history_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.spaces_webview_history_offline_note, state.savedMessages.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.savedMessages.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = {
                                val snippet = buildLastContextText(state.savedMessages)
                                clipboard.setText(AnnotatedString(snippet))
                                Toast.makeText(context, contextCopiedMsg, Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.spaces_webview_copy_context))
                        }
                    }
                }

                if (historyCaptureSupported == false) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.spaces_webview_history_unsupported),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (state.savedMessages.isEmpty()) {
                    Text(
                        text = stringResource(R.string.spaces_webview_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(state.savedMessages, key = { it.id }) { msg ->
                            val isUser = msg.role == MessageRole.USER
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isUser) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isUser) "You" else (space?.name ?: "Space"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = msg.content,
                                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                                            color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(msg.content)) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.action_copy),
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
    }
}

private fun buildLastContextText(messages: List<ChatMessage>): String =
    messages.takeLast(8).joinToString("\n\n") { m ->
        val prefix = if (m.role == MessageRole.USER) "User:" else "Assistant:"
        "$prefix\n${m.content.trim()}"
    }

private fun openInCustomTab(context: Context, url: String) {
    runCatching {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, Uri.parse(url))
    }.onFailure {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }
}
