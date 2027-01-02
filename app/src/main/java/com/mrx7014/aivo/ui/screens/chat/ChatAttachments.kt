package com.mrx7014.aivo.ui.screens.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.attachments.DocumentExtractors
import com.mrx7014.aivo.domain.model.AttachmentType
import com.mrx7014.aivo.domain.model.MessageAttachment
import java.io.File
import java.util.Locale

internal fun attachmentIconFor(attachment: MessageAttachment): ImageVector {
    val name = attachment.displayName.lowercase(Locale.ROOT)
    val mime = attachment.mimeType.lowercase(Locale.ROOT)
    return when {
        mime == "application/pdf" || name.endsWith(".pdf") -> Icons.Rounded.PictureAsPdf
        mime.startsWith("audio/") || name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".m4a") || name.endsWith(".ogg") -> Icons.Rounded.AudioFile
        mime.startsWith("video/") || name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".webm") || name.endsWith(".mov") -> Icons.Rounded.VideoFile
        mime.contains("zip") || mime.contains("android.package-archive") || name.endsWith(".zip") || name.endsWith(".apk") || name.endsWith(".jar") -> Icons.Rounded.FolderZip
        name.endsWith(".kt") || name.endsWith(".java") || name.endsWith(".py") || name.endsWith(".js") || name.endsWith(".ts") ||
            name.endsWith(".json") || name.endsWith(".xml") || name.endsWith(".html") || name.endsWith(".css") || name.endsWith(".sh") ||
            name.endsWith(".c") || name.endsWith(".cpp") || name.endsWith(".rs") || name.endsWith(".go") || name.endsWith(".sql") -> Icons.Rounded.Code
        mime.startsWith("text/") || name.endsWith(".docx") || name.endsWith(".xlsx") || name.endsWith(".pptx") || name.endsWith(".md") -> Icons.Rounded.Description
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile
    }
}

@Composable
internal fun PendingAttachmentChip(
    attachment: MessageAttachment,
    onRemove: () -> Unit,
    onOcrExtract: (() -> Unit)? = null
) {
    val isPdf = attachment.mimeType.equals("application/pdf", ignoreCase = true) ||
        attachment.displayName.endsWith(".pdf", ignoreCase = true)
    val formattedSize = remember(attachment.sizeBytes) {
        DocumentExtractors.formatFileSize(attachment.sizeBytes)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (attachment.type == AttachmentType.IMAGE && attachment.localPathOrUri.isNotBlank()) {
                AsyncImage(
                    model = File(attachment.localPathOrUri),
                    contentDescription = attachment.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Icon(
                    imageVector = attachmentIconFor(attachment),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = when {
                        isPdf -> MaterialTheme.colorScheme.error
                        attachment.isMetadataOnly -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            }
            Column(modifier = Modifier.widthIn(max = 144.dp)) {
                Text(
                    text = attachment.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildList {
                    if (formattedSize.isNotBlank()) add(formattedSize)
                    if (attachment.isMetadataOnly) add(stringResource(R.string.attachment_metadata_only_tag))
                }.joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (attachment.isMetadataOnly) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (attachment.type == AttachmentType.IMAGE && attachment.localPathOrUri.isNotBlank() && onOcrExtract != null) {
                IconButton(onClick = onOcrExtract) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.DocumentScanner,
                        contentDescription = stringResource(R.string.ocr_chip_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.attachment_remove),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MessageAttachmentsGrid(
    attachments: List<MessageAttachment>
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        attachments.forEach { att ->
            if (att.type == AttachmentType.IMAGE && att.localPathOrUri.isNotBlank()) {
                AsyncImage(
                    model = File(att.localPathOrUri),
                    contentDescription = att.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                val isPdf = att.mimeType.equals("application/pdf", ignoreCase = true) ||
                    att.displayName.endsWith(".pdf", ignoreCase = true)
                val formattedSize = remember(att.sizeBytes) {
                    DocumentExtractors.formatFileSize(att.sizeBytes)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = attachmentIconFor(att),
                            contentDescription = null,
                            tint = when {
                                isPdf -> MaterialTheme.colorScheme.error
                                att.isMetadataOnly -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.widthIn(max = 200.dp)) {
                            Text(
                                text = att.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = buildList {
                                if (formattedSize.isNotBlank()) add(formattedSize)
                                if (att.isMetadataOnly) add(stringResource(R.string.attachment_metadata_only_tag))
                            }.joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (att.isMetadataOnly) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
