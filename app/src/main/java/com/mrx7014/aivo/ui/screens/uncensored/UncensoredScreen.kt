package com.mrx7014.aivo.ui.screens.uncensored

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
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
import coil3.compose.AsyncImage
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.crypto.SecurityQuestion
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.core.preferences.UncensoredModel
import com.mrx7014.aivo.ui.components.labelRes
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode

@Composable
fun UncensoredScreen(
    extraBottomPadding: Dp = 0.dp,
    isUnlocked: Boolean = true,
    onUnlocked: () -> Unit = {},
    onLock: () -> Unit = {},
    onOpenChats: (() -> Unit)? = null,
    viewModel: UncensoredViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isUncensored = LocalUncensoredMode.current || settings.uncensoredMode

    if (settings.hasUncensoredPassword && !isUnlocked) {
        UncensoredLockGate(
            recoveryQuestion = SecurityQuestion.fromId(settings.uncensoredRecoveryQuestionId),
            isUncensored = isUncensored,
            extraBottomPadding = extraBottomPadding,
            onVerifyPassword = { pass, cb -> viewModel.verifyPassword(pass, cb) },
            onResetWithAnswer = { answer, newPass, cb ->
                viewModel.resetPasswordWithAnswer(answer, newPass, cb)
            },
            onUnlocked = onUnlocked
        )
        return
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingModel by remember { mutableStateOf<UncensoredModel?>(null) }
    var infoModel by remember { mutableStateOf<UncensoredModel?>(null) }

    val activeModel = settings.activeUncensoredModel

    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = if (isUncensored) {
                    TopAppBarDefaults.topAppBarColors(containerColor = DarkwebSurface.copy(alpha = 0.90f))
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_nav_uncensored),
                            contentDescription = null,
                            tint = DarkwebCrimson,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = if (isUncensored) {
                                "${activeModel.name.uppercase()}://HUB"
                            } else {
                                stringResource(R.string.nav_uncensored)
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = if (isUncensored) FontFamily.Monospace else FontFamily.Default,
                                fontWeight = FontWeight.Bold
                            ),
                            color = DarkwebCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (settings.hasUncensoredPassword) {
                        IconButton(onClick = onLock) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.uncensored_lock_now),
                                tint = DarkwebCrimsonBright
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = DarkwebBlood,
                            contentColor = DarkwebCrimsonBright
                        ),
                        shape = RoundedCornerShape(if (isUncensored) 8.dp else 18.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.uncensored_add_model),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = 24.dp + extraBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(settings.uncensoredModels, key = { it.id }) { model ->
                val isModelActive = settings.uncensoredMode && settings.activeUncensoredModelId == model.id
                UncensoredModelBar(
                    model = model,
                    isActive = isModelActive,
                    onActivate = { viewModel.activateModel(model.id) },
                    onDeactivate = viewModel::deactivateUncensoredMode,
                    onEdit = { editingModel = model },
                    onInfo = { infoModel = model },
                    onOpenChats = if (isModelActive) onOpenChats else null
                )
            }

            // Active mode controls & warning card
            item(key = "uncensored_options") {
                Card(
                    shape = RoundedCornerShape(if (isUncensored) 8.dp else 22.dp),
                    border = BorderStroke(1.dp, DarkwebCrimson.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = DarkwebSurface.copy(alpha = 0.92f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(if (isUncensored) 4.dp else 12.dp),
                            color = DarkwebBlood.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, DarkwebBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = DarkwebCrimsonBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.settings_uncensored_warning),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkwebTextPrimary.copy(alpha = 0.92f)
                                )
                            }
                        }

                        AnimatedVisibility(visible = settings.uncensoredMode) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = DarkwebBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_uncensored_web),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkwebTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = settings.uncensoredWebSearch,
                                        onCheckedChange = viewModel::setWebSearchEnabled,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = DarkwebTextPrimary,
                                            checkedTrackColor = DarkwebCrimson,
                                            checkedBorderColor = DarkwebCrimsonBright
                                        )
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_uncensored_sanitize),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkwebTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = settings.uncensoredSanitizePii,
                                        onCheckedChange = viewModel::setSanitizePiiEnabled,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = DarkwebTextPrimary,
                                            checkedTrackColor = DarkwebCrimson,
                                            checkedBorderColor = DarkwebCrimsonBright
                                        )
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.xortron_locked_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkwebTextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        UncensoredModelEditorDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, rawUrl, logoUrl, onInvalid ->
                viewModel.addModel(name = name, rawUrl = rawUrl, logoUrl = logoUrl) { ok ->
                    if (ok) showAddDialog = false else onInvalid()
                }
            }
        )
    }

    editingModel?.let { target ->
        UncensoredModelEditorDialog(
            initial = target,
            onDismiss = { editingModel = null },
            onSave = { name, rawUrl, logoUrl, onInvalid ->
                viewModel.updateModel(
                    modelId = target.id,
                    newName = name,
                    rawUrl = rawUrl,
                    logoUrl = logoUrl
                ) { ok ->
                    if (ok) editingModel = null else onInvalid()
                }
            },
            onDelete = if (!target.isBuiltIn) {
                {
                    viewModel.deleteModel(target.id)
                    editingModel = null
                }
            } else null,
            onResetBuiltIn = if (target.isBuiltIn) {
                {
                    viewModel.resetBuiltInXortron()
                    editingModel = null
                }
            } else null
        )
    }

    infoModel?.let { target ->
        UncensoredModelInfoDialog(
            model = target,
            isActive = settings.uncensoredMode && settings.activeUncensoredModelId == target.id,
            onCopyLink = { clipboard.setText(AnnotatedString(target.sourceUrl)) },
            onOpenLink = { openUrl(context, target.sourceUrl) },
            onDismiss = { infoModel = null }
        )
    }
}

@Composable
private fun UncensoredModelBar(
    model: UncensoredModel,
    isActive: Boolean,
    onActivate: () -> Unit,
    onDeactivate: () -> Unit,
    onEdit: () -> Unit,
    onInfo: () -> Unit,
    onOpenChats: (() -> Unit)?
) {
    Card(
        shape = RoundedCornerShape(if (isActive) 8.dp else 24.dp),
        border = BorderStroke(
            width = if (isActive) 1.6.dp else 1.1.dp,
            color = if (isActive) DarkwebCrimson else DarkwebCrimson.copy(alpha = 0.55f)
        ),
        colors = CardDefaults.cardColors(containerColor = DarkwebSurface.copy(alpha = 0.95f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar: Model Logo (custom URL or fixed crimson emblem) + Model Name + Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                UncensoredModelLogo(
                    logoUrl = model.logoUrl,
                    isActive = isActive,
                    size = 54.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = model.name,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            ),
                            color = DarkwebCrimsonBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isActive) DarkwebBlood else Color(0xFF1E1315),
                            border = BorderStroke(
                                1.dp,
                                if (isActive) DarkwebCrimson else DarkwebBorder
                            )
                        ) {
                            Text(
                                text = stringResource(
                                    if (isActive) R.string.uncensored_badge_active
                                    else R.string.xortron_status_inactive
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isActive) DarkwebCrimsonBright else DarkwebTextMuted,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = model.hostLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = DarkwebTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Activate / Deactivate primary action button
            if (isActive) {
                OutlinedButton(
                    onClick = onDeactivate,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, DarkwebCrimsonBright),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DarkwebBlood.copy(alpha = 0.72f),
                        contentColor = DarkwebCrimsonBright
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.uncensored_deactivate_model, model.name),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else {
                Button(
                    onClick = onActivate,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkwebCrimson,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.uncensored_activate_model, model.name),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            // Bottom action bar: Pencil (Edit name & link) + Exclamation (Model Info) + optional Open Chats
            HorizontalDivider(color = DarkwebBorder.copy(alpha = 0.7f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = onEdit,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xFF21090E),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.uncensored_edit_model),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onInfo,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xFF21090E),
                            contentColor = DarkwebCrimsonBright
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = stringResource(R.string.uncensored_model_info),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (onOpenChats != null) {
                    FilledTonalButton(
                        onClick = onOpenChats,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = DarkwebBlood,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = DarkwebCrimsonBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.xortron_open_chats),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UncensoredModelLogo(
    logoUrl: String,
    isActive: Boolean,
    size: Dp
) {
    val shape = RoundedCornerShape(if (isActive) 10.dp else 16.dp)
    Surface(
        shape = shape,
        color = DarkwebBlood,
        border = BorderStroke(1.2.dp, DarkwebCrimson),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            // Fixed fallback emblem always underneath so broken/loading URLs gracefully display the crest
            Icon(
                painter = painterResource(R.drawable.ic_nav_uncensored),
                contentDescription = null,
                tint = DarkwebCrimsonBright,
                modifier = Modifier.size(size * 0.58f)
            )
            if (logoUrl.isNotBlank()) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                )
            }
        }
    }
}

@Composable
private fun UncensoredModelEditorDialog(
    initial: UncensoredModel?,
    onDismiss: () -> Unit,
    onSave: (name: String, rawUrl: String, logoUrl: String, onInvalid: () -> Unit) -> Unit,
    onDelete: (() -> Unit)? = null,
    onResetBuiltIn: (() -> Unit)? = null
) {
    var link by remember(initial) { mutableStateOf(initial?.sourceUrl ?: "") }
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var logoUrl by remember(initial) { mutableStateOf(initial?.logoUrl ?: "") }
    var invalidError by remember { mutableStateOf(false) }

    val parsedPreview = remember(link, name) {
        HuggingFaceUrlParser.parse(link, name)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initial == null) R.string.uncensored_add_model_title
                    else R.string.uncensored_edit_model_title
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = link,
                    onValueChange = {
                        link = it
                        invalidError = false
                    },
                    label = { Text(stringResource(R.string.uncensored_hf_link_label)) },
                    placeholder = { Text("https://huggingface.co/spaces/owner/space") },
                    singleLine = true,
                    isError = invalidError,
                    supportingText = if (invalidError) {
                        { Text(stringResource(R.string.uncensored_invalid_link)) }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.uncensored_model_name_label)) },
                    placeholder = {
                        Text(parsedPreview?.suggestedName ?: stringResource(R.string.uncensored_model_name_hint))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = logoUrl,
                    onValueChange = { logoUrl = it },
                    label = { Text(stringResource(R.string.uncensored_model_logo_label)) },
                    placeholder = { Text("https://.../logo.png") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (parsedPreview != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${stringResource(R.string.uncensored_detected_name)}: ${parsedPreview.suggestedName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = parsedPreview.endpointUrl,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_delete))
                    }
                } else if (onResetBuiltIn != null) {
                    TextButton(onClick = onResetBuiltIn) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_reset))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, link, logoUrl) { invalidError = true }
                },
                enabled = link.isNotBlank()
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

@Composable
private fun UncensoredModelInfoDialog(
    model: UncensoredModel,
    isActive: Boolean,
    onCopyLink: () -> Unit,
    onOpenLink: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UncensoredModelLogo(logoUrl = model.logoUrl, isActive = isActive, size = 40.dp)
                Column {
                    Text(text = model.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = stringResource(
                            if (isActive) R.string.uncensored_badge_active
                            else R.string.xortron_status_inactive
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) DarkwebCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (model.description.isNotBlank()) {
                    Text(
                        text = model.description,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.uncensored_info_source_link),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = model.sourceUrl,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.uncensored_info_endpoint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = model.endpointUrl,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopyLink,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_copy))
                    }
                    FilledTonalButton(
                        onClick = onOpenLink,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_open_link))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun UncensoredLockGate(
    recoveryQuestion: SecurityQuestion,
    isUncensored: Boolean,
    extraBottomPadding: Dp,
    onVerifyPassword: (String, (Boolean) -> Unit) -> Unit,
    onResetWithAnswer: (answer: String, newPassword: String, (Boolean) -> Unit) -> Unit,
    onUnlocked: () -> Unit
) {
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var wrongPassword by remember { mutableStateOf(false) }
    var inRecoveryMode by remember { mutableStateOf(false) }

    var recoveryAnswer by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    var recoveryError by remember { mutableStateOf<String?>(null) }

    val errWrongAnswer = stringResource(R.string.uncensored_pass_wrong_answer)
    val errShortPass = stringResource(R.string.uncensored_pass_too_short)
    val errMismatch = stringResource(R.string.uncensored_pass_mismatch)

    Scaffold(
        containerColor = if (isUncensored) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = if (isUncensored) {
                    TopAppBarDefaults.topAppBarColors(containerColor = DarkwebSurface.copy(alpha = 0.90f))
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = DarkwebCrimson
                        )
                        Text(
                            text = stringResource(R.string.nav_uncensored),
                            color = DarkwebCrimson,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp + extraBottomPadding),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.4.dp, DarkwebCrimson.copy(alpha = 0.8f)),
                colors = CardDefaults.cardColors(containerColor = DarkwebSurface.copy(alpha = 0.96f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DarkwebBlood,
                        border = BorderStroke(1.2.dp, DarkwebCrimson),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = DarkwebCrimsonBright,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(
                            if (inRecoveryMode) R.string.uncensored_pass_recover_title
                            else R.string.uncensored_locked_title
                        ),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = DarkwebCrimsonBright,
                        textAlign = TextAlign.Center
                    )

                    if (!inRecoveryMode) {
                        Text(
                            text = stringResource(R.string.uncensored_locked_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkwebTextMuted,
                            textAlign = TextAlign.Center
                        )

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                wrongPassword = false
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_enter_label)) },
                            singleLine = true,
                            isError = wrongPassword,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            supportingText = if (wrongPassword) {
                                { Text(stringResource(R.string.uncensored_pass_wrong)) }
                            } else null,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                onVerifyPassword(passwordInput) { ok ->
                                    if (ok) {
                                        passwordInput = ""
                                        onUnlocked()
                                    } else {
                                        wrongPassword = true
                                    }
                                }
                            },
                            enabled = passwordInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkwebCrimson,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.uncensored_unlock_action),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TextButton(
                            onClick = {
                                inRecoveryMode = true
                                recoveryError = null
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.uncensored_pass_forgot),
                                color = DarkwebCrimsonBright
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DarkwebBlood.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, DarkwebBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.uncensored_pass_security_q_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkwebCrimsonBright
                                )
                                Text(
                                    text = stringResource(recoveryQuestion.labelRes()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkwebTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        OutlinedTextField(
                            value = recoveryAnswer,
                            onValueChange = {
                                recoveryAnswer = it
                                recoveryError = null
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_answer_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = {
                                newPassword = it
                                recoveryError = null
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_new_label)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = confirmNewPassword,
                            onValueChange = {
                                confirmNewPassword = it
                                recoveryError = null
                            },
                            label = { Text(stringResource(R.string.uncensored_pass_confirm_label)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        recoveryError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkwebCrimsonBright
                            )
                        }

                        Button(
                            onClick = {
                                val trimmedNew = newPassword.trim()
                                when {
                                    trimmedNew.length < 4 -> recoveryError = errShortPass
                                    trimmedNew != confirmNewPassword.trim() -> recoveryError = errMismatch
                                    else -> {
                                        onResetWithAnswer(recoveryAnswer, trimmedNew) { ok ->
                                            if (ok) {
                                                onUnlocked()
                                            } else {
                                                recoveryError = errWrongAnswer
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = recoveryAnswer.isNotBlank() && newPassword.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkwebCrimson,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.uncensored_pass_reset_unlock),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TextButton(
                            onClick = {
                                inRecoveryMode = false
                                recoveryError = null
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.action_back),
                                color = DarkwebTextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openUrl(context: Context, url: String) {
    val clean = url.trim()
    if (!clean.startsWith("https://", ignoreCase = true) && !clean.startsWith("http://", ignoreCase = true)) {
        return
    }
    val uri = Uri.parse(clean)
    val launched = runCatching {
        CustomTabsIntent.Builder().build().launchUrl(context, uri)
    }.isSuccess
    if (!launched) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }
}
