package com.mrx7014.aivo.ui.screens.chat

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.export.ChatExportFormat
import com.mrx7014.aivo.core.export.ChatExporter
import com.mrx7014.aivo.domain.model.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Interactive Export Chat preview sheet supporting Share Image (PNG), Markdown, and A4 PDF.
 * Always shows a live preview BEFORE sharing and redacts API keys & secrets automatically.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatExportSheet(
    chatTitle: String,
    modelLabel: String?,
    messages: List<ChatMessage>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedFormat by remember { mutableStateOf(ChatExportFormat.IMAGE) }
    var darkCard by remember { mutableStateOf(true) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }

    val moreMessagesTemplate = stringResource(R.string.export_chat_more_messages)
    val exportFailedMsg = stringResource(R.string.export_chat_failed)

    val markdownPreview = remember(chatTitle, modelLabel, messages) {
        ChatExporter.buildMarkdown(chatTitle, modelLabel, messages)
    }
    val estimatedPdfPages = remember(messages) {
        ChatExporter.estimatePdfPageCount(messages)
    }

    LaunchedEffect(selectedFormat, darkCard, chatTitle, modelLabel, messages.size) {
        if (selectedFormat == ChatExportFormat.IMAGE && messages.isNotEmpty()) {
            isRendering = true
            val bmp = withContext(Dispatchers.Default) {
                ChatExporter.renderShareImage(
                    title = chatTitle,
                    modelLabel = modelLabel,
                    messages = messages,
                    darkTheme = darkCard,
                    moreMessagesFormatter = { count -> String.format(moreMessagesTemplate, count) }
                )
            }
            previewBitmap = bmp
            isRendering = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.export_chat_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Format selector chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFormat == ChatExportFormat.IMAGE,
                    onClick = { selectedFormat = ChatExportFormat.IMAGE },
                    leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.export_chat_format_image), maxLines = 1) }
                )
                FilterChip(
                    selected = selectedFormat == ChatExportFormat.MARKDOWN,
                    onClick = { selectedFormat = ChatExportFormat.MARKDOWN },
                    leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.export_chat_format_markdown), maxLines = 1) }
                )
                FilterChip(
                    selected = selectedFormat == ChatExportFormat.PDF,
                    onClick = { selectedFormat = ChatExportFormat.PDF },
                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.export_chat_format_pdf), maxLines = 1) }
                )
            }

            if (selectedFormat == ChatExportFormat.IMAGE) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = darkCard,
                        onClick = { darkCard = true },
                        label = { Text(stringResource(R.string.export_chat_theme_dark)) }
                    )
                    FilterChip(
                        selected = !darkCard,
                        onClick = { darkCard = false },
                        label = { Text(stringResource(R.string.export_chat_theme_light)) }
                    )
                }
            }

            // Live Preview Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 340.dp)
            ) {
                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.export_chat_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    when (selectedFormat) {
                        ChatExportFormat.IMAGE -> {
                            val bmp = previewBitmap
                            if (isRendering || bmp == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = stringResource(R.string.export_chat_rendering),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = stringResource(R.string.export_chat_preview_label),
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                        }

                        ChatExportFormat.MARKDOWN -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = markdownPreview,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        textDirection = TextDirection.Content
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        ChatExportFormat.PDF -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = stringResource(R.string.export_chat_pdf_pages, estimatedPdfPages),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = markdownPreview.take(1800),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Redaction privacy note
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.export_chat_keys_redacted_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = {
                    if (isSharing || messages.isEmpty()) return@Button
                    isSharing = true
                    coroutineScope.launch {
                        val shared = withContext(Dispatchers.IO) {
                            runCatching {
                                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                                val (file, mime) = when (selectedFormat) {
                                    ChatExportFormat.IMAGE -> {
                                        val bmp = previewBitmap ?: ChatExporter.renderShareImage(
                                            title = chatTitle,
                                            modelLabel = modelLabel,
                                            messages = messages,
                                            darkTheme = darkCard
                                        )
                                        val outFile = File(exportDir, ChatExporter.buildSafeFileName(chatTitle, "png"))
                                        FileOutputStream(outFile).use { fos ->
                                            bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
                                        }
                                        outFile to "image/png"
                                    }

                                    ChatExportFormat.MARKDOWN -> {
                                        val outFile = File(exportDir, ChatExporter.buildSafeFileName(chatTitle, "md"))
                                        outFile.writeText(markdownPreview)
                                        outFile to "text/markdown"
                                    }

                                    ChatExportFormat.PDF -> {
                                        val outFile = File(exportDir, ChatExporter.buildSafeFileName(chatTitle, "pdf"))
                                        ChatExporter.writePdf(chatTitle, modelLabel, messages, outFile)
                                        outFile to "application/pdf"
                                    }
                                }
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                Intent(Intent.ACTION_SEND).apply {
                                    type = mime
                                    putExtra(Intent.EXTRA_SUBJECT, file.name)
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                            }.getOrNull()
                        }
                        isSharing = false
                        if (shared != null) {
                            runCatching {
                                context.startActivity(Intent.createChooser(shared, chatTitle))
                                onDismiss()
                            }.onFailure {
                                Toast.makeText(context, exportFailedMsg, Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, exportFailedMsg, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = messages.isNotEmpty() && !isSharing && !isRendering,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                if (isSharing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.export_chat_share_btn))
            }
        }
    }
}
