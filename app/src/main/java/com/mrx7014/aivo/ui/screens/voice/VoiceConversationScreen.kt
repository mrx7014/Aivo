package com.mrx7014.aivo.ui.screens.voice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.core.voice.VoiceController
import com.mrx7014.aivo.core.voice.VoiceErrorType
import com.mrx7014.aivo.core.voice.VoiceListeningPhase
import com.mrx7014.aivo.core.voice.VoiceSessionFocusHelper
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.ui.components.FriendlyModelName
import com.mrx7014.aivo.ui.screens.chat.ChatViewModel
import com.mrx7014.aivo.ui.theme.AivoTheme
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class HandsFreePhase {
    LISTENING,
    PROCESSING,
    THINKING,
    SPEAKING,
    MUTED,
    PAUSED_SILENCE,
    PAUSED_CALL,
    ERROR
}

private const val MAX_CONSECUTIVE_SILENCE_TURNS = 2
private const val POST_TTS_ECHO_SETTLE_MS = 420L
private const val POST_INTERRUPT_SETTLE_MS = 180L

/**
 * Full-screen hands-free voice conversation loop:
 * `listen -> send -> read reply aloud -> listen again`, saving every turn as a normal chat.
 */
@Composable
fun VoiceConversationScreen(
    conversationId: String?,
    onConversationCreated: (String) -> Unit,
    onEndSession: (savedConversationId: String?) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ChatViewModel = hiltViewModel()
) {
    LaunchedEffect(conversationId) {
        viewModel.loadConversation(conversationId, ghostMode = false)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appLocale = LocalLocale.current.platformLocale
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val isUncensored = state.uncensoredMode || LocalUncensoredMode.current

    var sessionConvId by remember(conversationId) { mutableStateOf(conversationId) }
    var phase by remember { mutableStateOf(HandsFreePhase.LISTENING) }
    var isMuted by remember { mutableStateOf(false) }
    var awaitingReply by remember { mutableStateOf(false) }
    var lastSpokenAssistantId by remember { mutableStateOf<String?>(null) }
    var lastUserUtterance by remember { mutableStateOf("") }
    var consecutiveSilenceCount by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var missingArabicTts by remember { mutableStateOf(false) }
    var scheduledListenJob by remember { mutableStateOf<Job?>(null) }

    val latestState by rememberUpdatedState(state)
    val latestMuted by rememberUpdatedState(isMuted)
    val latestPhase by rememberUpdatedState(phase)
    val latestAwaitingReply by rememberUpdatedState(awaitingReply)

    val canSend = state.providers.isNotEmpty() || isUncensored
    val latestCanSend by rememberUpdatedState(canSend)

    var voiceControllerRef by remember { mutableStateOf<VoiceController?>(null) }
    var focusHelperRef by remember { mutableStateOf<VoiceSessionFocusHelper?>(null) }

    val startListeningSafely: () -> Unit = remember {
        {
            scheduledListenJob?.cancel()
            val vc = voiceControllerRef
            val fh = focusHelperRef
            if (vc != null && !latestMuted && latestCanSend) {
                if (fh?.isPhoneCallActive() == true) {
                    vc.cancelListening()
                    vc.stopSpeaking()
                    phase = HandsFreePhase.PAUSED_CALL
                } else {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        fh?.acquire()
                        // Strictly stop any TTS before opening mic
                        vc.stopSpeaking()
                        errorMessage = null
                        missingArabicTts = false
                        phase = HandsFreePhase.LISTENING
                        vc.startListening(
                            voiceLanguageSetting = latestState.voiceLanguage,
                            appLocale = appLocale,
                            preferredEngineComponent = latestState.voiceEngineComponent
                        )
                    } else {
                        phase = HandsFreePhase.ERROR
                    }
                }
            }
        }
    }

    val scheduleNextListen: (Long) -> Unit = remember {
        { delayMs ->
            scheduledListenJob?.cancel()
            scheduledListenJob = scope.launch {
                delay(delayMs)
                if (!latestMuted &&
                    !latestAwaitingReply &&
                    latestPhase != HandsFreePhase.PAUSED_CALL &&
                    latestPhase != HandsFreePhase.PAUSED_SILENCE &&
                    latestPhase != HandsFreePhase.MUTED
                ) {
                    startListeningSafely()
                }
            }
        }
    }

    val voiceNoMatchMsg = stringResource(R.string.voice_error_no_match)
    val voicePermissionMsg = stringResource(R.string.voice_permission_needed)
    val voiceNetworkMsg = stringResource(R.string.voice_error_network)
    val voiceAudioMsg = stringResource(R.string.voice_error_audio)
    val voiceUnknownMsg = stringResource(R.string.voice_error_unknown)
    val ttsArabicMissingMsg = stringResource(R.string.tts_arabic_missing_body)
    val ttsSpeakFailedMsg = stringResource(R.string.tts_error_speak_failed)

    val voiceController = remember(context) {
        VoiceController(
            context = context,
            onFinalTranscript = { transcript ->
                val clean = transcript.trim()
                if (clean.isEmpty()) {
                    consecutiveSilenceCount++
                    if (consecutiveSilenceCount >= MAX_CONSECUTIVE_SILENCE_TURNS) {
                        phase = HandsFreePhase.PAUSED_SILENCE
                    } else {
                        scheduleNextListen(300L)
                    }
                } else {
                    consecutiveSilenceCount = 0
                    lastUserUtterance = clean
                    errorMessage = null
                    awaitingReply = true
                    phase = HandsFreePhase.THINKING
                    viewModel.sendMessage(
                        text = clean,
                        onConversationCreated = { newId ->
                            sessionConvId = newId
                            onConversationCreated(newId)
                        }
                    )
                }
            },
            onTtsFinished = { _ ->
                if (!latestMuted &&
                    latestPhase != HandsFreePhase.PAUSED_CALL &&
                    latestPhase != HandsFreePhase.PAUSED_SILENCE
                ) {
                    // Acoustic settle delay so room echo / speaker tail is never captured by STT
                    scheduleNextListen(POST_TTS_ECHO_SETTLE_MS)
                }
            },
            onTtsFailed = { _, err ->
                if (err == VoiceErrorType.TTS_ARABIC_VOICE_MISSING) {
                    missingArabicTts = true
                    errorMessage = ttsArabicMissingMsg
                    phase = HandsFreePhase.ERROR
                } else {
                    errorMessage = ttsSpeakFailedMsg
                    phase = HandsFreePhase.PAUSED_SILENCE
                }
            },
            onRecognitionError = { err ->
                if (latestAwaitingReply || latestPhase == HandsFreePhase.SPEAKING) return@VoiceController
                when (err) {
                    VoiceErrorType.NO_MATCH -> {
                        consecutiveSilenceCount++
                        if (consecutiveSilenceCount >= MAX_CONSECUTIVE_SILENCE_TURNS) {
                            phase = HandsFreePhase.PAUSED_SILENCE
                        } else {
                            scheduleNextListen(350L)
                        }
                    }
                    VoiceErrorType.RECOGNIZER_BUSY -> {
                        scheduleNextListen(600L)
                    }
                    VoiceErrorType.PERMISSION_REQUIRED -> {
                        errorMessage = voicePermissionMsg
                        phase = HandsFreePhase.ERROR
                    }
                    VoiceErrorType.NETWORK_ERROR, VoiceErrorType.SERVER_ERROR -> {
                        errorMessage = voiceNetworkMsg
                        phase = HandsFreePhase.ERROR
                    }
                    VoiceErrorType.AUDIO_ERROR -> {
                        errorMessage = voiceAudioMsg
                        phase = HandsFreePhase.ERROR
                    }
                    else -> {
                        errorMessage = voiceUnknownMsg
                        phase = HandsFreePhase.ERROR
                    }
                }
            }
        )
    }

    val focusHelper = remember(context) {
        VoiceSessionFocusHelper(
            context = context,
            onPauseRequested = {
                scheduledListenJob?.cancel()
                voiceController.cancelListening()
                voiceController.stopSpeaking()
                phase = HandsFreePhase.PAUSED_CALL
            }
        )
    }

    voiceControllerRef = voiceController
    focusHelperRef = focusHelper

    val voiceState by voiceController.state.collectAsStateWithLifecycle()

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListeningSafely()
        } else {
            errorMessage = voicePermissionMsg
            phase = HandsFreePhase.ERROR
        }
    }

    // Start listening automatically once on entry when microphone permission & provider are ready
    LaunchedEffect(canSend) {
        if (!canSend) {
            phase = HandsFreePhase.ERROR
            return@LaunchedEffect
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startListeningSafely()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Sync STT processing phase
    LaunchedEffect(voiceState.phase) {
        if (voiceState.phase == VoiceListeningPhase.PROCESSING && !awaitingReply) {
            phase = HandsFreePhase.PROCESSING
        }
    }

    // Watch for assistant reply completion, then read aloud via TTS (with mic strictly OFF!)
    val lastAssistantMsg = state.messages.lastOrNull { it.role == MessageRole.ASSISTANT }
    LaunchedEffect(awaitingReply, state.isStreaming, lastAssistantMsg?.id, lastAssistantMsg?.isStreaming) {
        if (!awaitingReply) return@LaunchedEffect
        val reply = lastAssistantMsg ?: return@LaunchedEffect
        if (state.isStreaming || reply.isStreaming) {
            phase = HandsFreePhase.THINKING
            return@LaunchedEffect
        }
        if (reply.id == lastSpokenAssistantId) return@LaunchedEffect

        lastSpokenAssistantId = reply.id
        awaitingReply = false

        if (reply.isError || reply.content.isBlank()) {
            errorMessage = reply.content.ifBlank { voiceUnknownMsg }
            phase = HandsFreePhase.ERROR
            return@LaunchedEffect
        }

        if (isMuted || phase == HandsFreePhase.PAUSED_CALL) {
            return@LaunchedEffect
        }

        // Guarantee mic is off before speaking
        scheduledListenJob?.cancel()
        voiceController.cancelListening()
        focusHelper.acquire()
        phase = HandsFreePhase.SPEAKING
        voiceController.speak(reply.id, reply.content)
    }

    // Pause cleanly if app moves to background or loses lifecycle focus (e.g. incoming call screen)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                scheduledListenJob?.cancel()
                voiceController.cancelListening()
                voiceController.stopSpeaking()
                if (phase == HandsFreePhase.LISTENING || phase == HandsFreePhase.SPEAKING || phase == HandsFreePhase.PROCESSING) {
                    phase = HandsFreePhase.PAUSED_CALL
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            scheduledListenJob?.cancel()
            voiceController.release()
            focusHelper.release()
        }
    }

    val finishAndClose = {
        scheduledListenJob?.cancel()
        voiceController.cancelListening()
        voiceController.stopSpeaking()
        focusHelper.release()
        onEndSession(sessionConvId ?: state.conversation?.id)
    }

    BackHandler(onBack = finishAndClose)

    val displayModel = remember(state.selectedModelId, isUncensored, state.activeUncensoredModel.name) {
        if (isUncensored) state.activeUncensoredModel.name
        else FriendlyModelName.format(state.selectedModelId).ifBlank { state.selectedProvider?.name.orEmpty() }
    }

    VoiceConversationContent(
        phase = phase,
        isUncensored = isUncensored,
        canSend = canSend,
        modelLabel = displayModel,
        rmsLevel = voiceState.rmsLevel,
        livePartialTranscript = voiceState.partialTranscript,
        lastUserUtterance = lastUserUtterance,
        latestAssistantReply = lastAssistantMsg?.content.orEmpty(),
        turnsCount = state.messages.size,
        isMuted = isMuted,
        errorMessage = errorMessage,
        missingArabicTts = missingArabicTts,
        onTapOrb = {
            when (phase) {
                HandsFreePhase.SPEAKING -> {
                    // Tap to interrupt speech immediately and start listening
                    voiceController.stopSpeaking()
                    consecutiveSilenceCount = 0
                    scheduleNextListen(POST_INTERRUPT_SETTLE_MS)
                }
                HandsFreePhase.PAUSED_SILENCE,
                HandsFreePhase.PAUSED_CALL,
                HandsFreePhase.ERROR -> {
                    isMuted = false
                    consecutiveSilenceCount = 0
                    startListeningSafely()
                }
                HandsFreePhase.MUTED -> {
                    isMuted = false
                    consecutiveSilenceCount = 0
                    startListeningSafely()
                }
                HandsFreePhase.LISTENING -> {
                    // Allow user to finish early if they already spoke
                    if (voiceState.partialTranscript.isNotBlank()) {
                        voiceController.finishListening()
                    }
                }
                HandsFreePhase.PROCESSING,
                HandsFreePhase.THINKING -> Unit
            }
        },
        onToggleMute = {
            if (isMuted) {
                isMuted = false
                consecutiveSilenceCount = 0
                startListeningSafely()
            } else {
                isMuted = true
                scheduledListenJob?.cancel()
                voiceController.cancelListening()
                voiceController.stopSpeaking()
                phase = HandsFreePhase.MUTED
            }
        },
        onInstallArabicTts = {
            runCatching { context.startActivity(VoiceController.openInstallTtsDataIntent()) }
                .onFailure {
                    runCatching { context.startActivity(VoiceController.openTtsSettingsIntent()) }
                }
        },
        onOpenSettings = {
            finishAndClose()
            onOpenSettings()
        },
        onEnd = finishAndClose
    )
}

@Composable
internal fun VoiceConversationContent(
    phase: HandsFreePhase,
    isUncensored: Boolean,
    canSend: Boolean,
    modelLabel: String,
    rmsLevel: Float,
    livePartialTranscript: String,
    lastUserUtterance: String,
    latestAssistantReply: String,
    turnsCount: Int,
    isMuted: Boolean,
    errorMessage: String?,
    missingArabicTts: Boolean,
    onTapOrb: () -> Unit,
    onToggleMute: () -> Unit,
    onInstallArabicTts: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnd: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "voice_orb_pulse")
    val ambientPulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_pulse"
    )
    val animatedRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 90),
        label = "rms_scale"
    )

    val orbScale = when (phase) {
        HandsFreePhase.LISTENING -> 1f + animatedRms * 0.24f
        HandsFreePhase.SPEAKING -> ambientPulse
        HandsFreePhase.THINKING, HandsFreePhase.PROCESSING -> 0.96f + (ambientPulse - 0.94f) * 0.45f
        else -> 0.95f
    }

    val accentPrimary = when {
        isUncensored -> DarkwebCrimson
        phase == HandsFreePhase.SPEAKING -> MaterialTheme.colorScheme.tertiary
        phase == HandsFreePhase.THINKING -> MaterialTheme.colorScheme.secondary
        phase == HandsFreePhase.ERROR -> MaterialTheme.colorScheme.error
        phase == HandsFreePhase.MUTED || phase == HandsFreePhase.PAUSED_CALL || phase == HandsFreePhase.PAUSED_SILENCE ->
            MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.primary
    }
    val accentSecondary = when {
        isUncensored -> DarkwebCrimsonBright
        phase == HandsFreePhase.SPEAKING -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.tertiary
    }

    val statusTitle = when (phase) {
        HandsFreePhase.LISTENING -> stringResource(R.string.voice_mode_state_listening)
        HandsFreePhase.PROCESSING -> stringResource(R.string.voice_mode_state_processing)
        HandsFreePhase.THINKING -> stringResource(R.string.voice_mode_state_thinking)
        HandsFreePhase.SPEAKING -> stringResource(R.string.voice_mode_state_speaking)
        HandsFreePhase.MUTED -> stringResource(R.string.voice_mode_state_muted)
        HandsFreePhase.PAUSED_SILENCE,
        HandsFreePhase.PAUSED_CALL -> stringResource(R.string.voice_mode_state_paused)
        HandsFreePhase.ERROR -> stringResource(R.string.voice_mode_state_error)
    }

    val statusHint = when {
        !canSend -> stringResource(R.string.voice_mode_hint_no_provider)
        phase == HandsFreePhase.SPEAKING -> stringResource(R.string.voice_mode_hint_tap_interrupt)
        phase == HandsFreePhase.LISTENING -> stringResource(R.string.voice_mode_hint_listening)
        phase == HandsFreePhase.PAUSED_SILENCE -> stringResource(R.string.voice_mode_hint_silence_paused)
        phase == HandsFreePhase.PAUSED_CALL -> stringResource(R.string.voice_mode_hint_call_paused)
        phase == HandsFreePhase.ERROR && !errorMessage.isNullOrBlank() -> errorMessage
        else -> null
    }

    val orbIcon = when (phase) {
        HandsFreePhase.LISTENING -> Icons.Rounded.Mic
        HandsFreePhase.PROCESSING -> Icons.Rounded.GraphicEq
        HandsFreePhase.THINKING -> Icons.Rounded.Psychology
        HandsFreePhase.SPEAKING -> Icons.Rounded.RecordVoiceOver
        HandsFreePhase.MUTED -> Icons.Rounded.MicOff
        HandsFreePhase.PAUSED_SILENCE, HandsFreePhase.PAUSED_CALL -> Icons.Rounded.Pause
        HandsFreePhase.ERROR -> Icons.Rounded.Warning
    }

    val bgColor = if (isUncensored) DarkwebSurface else MaterialTheme.colorScheme.background
    val fgColor = if (isUncensored) DarkwebTextPrimary else MaterialTheme.colorScheme.onBackground

    Surface(
        color = bgColor,
        contentColor = fgColor,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: title + model badge + saved chat note
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.voice_mode_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (modelLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (isUncensored) DarkwebBlood else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(
                            text = modelLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                if (turnsCount > 0) {
                    Text(
                        text = stringResource(R.string.voice_mode_saved_note, turnsCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Center animated orb + live transcript/reply preview
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val orbDesc = if (phase == HandsFreePhase.SPEAKING) {
                    stringResource(R.string.voice_mode_action_interrupt)
                } else {
                    statusTitle
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(200.dp)
                        .semantics {
                            contentDescription = orbDesc
                            role = Role.Button
                        }
                        .clip(CircleShape)
                        .clickable(onClick = onTapOrb)
                ) {
                    // Outer breathing halo
                    Box(
                        modifier = Modifier
                            .size(184.dp)
                            .scale(orbScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        accentPrimary.copy(alpha = 0.36f),
                                        accentSecondary.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    // Inner solid orb
                    Surface(
                        shape = CircleShape,
                        color = accentPrimary,
                        contentColor = Color.White,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .size(116.dp)
                            .scale(0.96f + (orbScale - 1f) * 0.5f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = orbIcon,
                                contentDescription = null,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(targetState = statusTitle, label = "voice_status_text") { title ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                statusHint?.let { hint ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Live transcript or latest reply card
                val transcriptDisplay = livePartialTranscript.ifBlank { lastUserUtterance }
                if (transcriptDisplay.isNotBlank() || latestAssistantReply.isNotBlank()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isUncensored) DarkwebBlood.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (isUncensored) DarkwebBorder else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (transcriptDisplay.isNotBlank()) {
                                Text(
                                    text = transcriptDisplay,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDirection = TextDirection.Content,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (latestAssistantReply.isNotBlank() &&
                                (phase == HandsFreePhase.SPEAKING || phase == HandsFreePhase.THINKING || phase == HandsFreePhase.PAUSED_SILENCE || phase == HandsFreePhase.PAUSED_CALL)
                            ) {
                                Text(
                                    text = latestAssistantReply,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (missingArabicTts) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = onInstallArabicTts,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.tts_install_voice_btn))
                    }
                }

                if (!canSend) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.chat_open_settings))
                    }
                }
            }

            // Bottom action controls: Mute/Resume + Interrupt (when speaking) + End
            Row(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (phase == HandsFreePhase.PAUSED_SILENCE || phase == HandsFreePhase.PAUSED_CALL || phase == HandsFreePhase.ERROR) {
                    FilledTonalButton(
                        onClick = onTapOrb,
                        enabled = canSend,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.voice_mode_action_resume),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(if (isMuted) R.string.voice_mode_action_unmute else R.string.voice_mode_action_mute),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onEnd,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.voice_mode_action_end),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Preview(name = "Voice Listening Light 360dp", widthDp = 360, heightDp = 760)
@Composable
private fun PreviewVoiceListeningLight() {
    AivoTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        VoiceConversationContent(
            phase = HandsFreePhase.LISTENING,
            isUncensored = false,
            canSend = true,
            modelLabel = "Gemini 3.8 Flash",
            rmsLevel = 0.6f,
            livePartialTranscript = "What's the weather in Cairo today?",
            lastUserUtterance = "",
            latestAssistantReply = "",
            turnsCount = 2,
            isMuted = false,
            errorMessage = null,
            missingArabicTts = false,
            onTapOrb = {},
            onToggleMute = {},
            onInstallArabicTts = {},
            onOpenSettings = {},
            onEnd = {}
        )
    }
}

@Preview(name = "Voice Speaking Arabic AMOLED 1.5x", widthDp = 360, heightDp = 760, locale = "ar", fontScale = 1.5f)
@Composable
private fun PreviewVoiceSpeakingArabicAmoled() {
    AivoTheme(themeMode = ThemeMode.AMOLED, dynamicColor = false) {
        VoiceConversationContent(
            phase = HandsFreePhase.SPEAKING,
            isUncensored = false,
            canSend = true,
            modelLabel = "DeepSeek R1",
            rmsLevel = 0f,
            livePartialTranscript = "",
            lastUserUtterance = "اشرح لي الفرق بين StateFlow و SharedFlow بسرعة",
            latestAssistantReply = "الفرق الأساسي هو أن StateFlow يحتفظ دائماً بآخر قيمة ويبثها للمشتركين الجدد...",
            turnsCount = 4,
            isMuted = false,
            errorMessage = null,
            missingArabicTts = false,
            onTapOrb = {},
            onToggleMute = {},
            onInstallArabicTts = {},
            onOpenSettings = {},
            onEnd = {}
        )
    }
}
