package com.mrx7014.aivo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.markdown.CodeDiffEngine
import com.mrx7014.aivo.core.markdown.DiffLineKind

/**
 * Accessible line-by-line code diff viewer that never relies on color alone:
 * - Explicit `+`, `-`, and ` ` gutter markers
 * - Dual old/new line numbers
 * - Strikethrough on removed lines, bold weight + leading indicator bar on added lines
 * - Always renders code LTR with horizontal scroll
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeDiffSheet(
    language: String,
    oldCode: String,
    newCode: String,
    onDismiss: () -> Unit
) {
    val diffResult = remember(oldCode, newCode) {
        CodeDiffEngine.diff(oldCode, newCode)
    }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val addedBg = if (isDark) Color(0xFF143521) else Color(0xFFE6F6EC)
    val addedBar = if (isDark) Color(0xFF5AD288) else Color(0xFF1A7F37)
    val addedFg = if (isDark) Color(0xFFC5F7D5) else Color(0xFF0E4429)

    val removedBg = if (isDark) Color(0xFF3E181D) else Color(0xFFFDECEE)
    val removedBar = if (isDark) Color(0xFFFF7B85) else Color(0xFFCF222E)
    val removedFg = if (isDark) Color(0xFFFFD1D5) else Color(0xFF82071E)

    val horizontalScroll = rememberScrollState()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.code_diff_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (language.isNotBlank()) {
                            Text(
                                text = language.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_close))
                }
            }

            // Summary chips with explicit +/- signs so meaning is clear without color
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = addedBg,
                    modifier = Modifier.border(1.dp, addedBar.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = stringResource(R.string.code_diff_added_badge, diffResult.addedCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = addedFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = removedBg,
                    modifier = Modifier.border(1.dp, removedBar.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = stringResource(R.string.code_diff_removed_badge, diffResult.removedCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = removedFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider()

            if (!diffResult.hasChanges) {
                Text(
                    text = stringResource(R.string.code_diff_identical),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(14.dp)
                            )
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .horizontalScroll(horizontalScroll)
                                .padding(vertical = 6.dp)
                        ) {
                            items(diffResult.lines) { line ->
                                val bg = when (line.kind) {
                                    DiffLineKind.ADDED -> addedBg
                                    DiffLineKind.REMOVED -> removedBg
                                    DiffLineKind.CONTEXT -> Color.Transparent
                                }
                                val bar = when (line.kind) {
                                    DiffLineKind.ADDED -> addedBar
                                    DiffLineKind.REMOVED -> removedBar
                                    DiffLineKind.CONTEXT -> Color.Transparent
                                }
                                val fg = when (line.kind) {
                                    DiffLineKind.ADDED -> addedFg
                                    DiffLineKind.REMOVED -> removedFg
                                    DiffLineKind.CONTEXT -> MaterialTheme.colorScheme.onSurface
                                }
                                val marker = when (line.kind) {
                                    DiffLineKind.ADDED -> "+"
                                    DiffLineKind.REMOVED -> "-"
                                    DiffLineKind.CONTEXT -> " "
                                }
                                val oldNum = line.oldLineNumber?.toString()?.padStart(3, ' ') ?: "   "
                                val newNum = line.newLineNumber?.toString()?.padStart(3, ' ') ?: "   "

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(bg)
                                        .padding(vertical = 2.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(18.dp)
                                            .background(bar)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$oldNum $newNum",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = marker,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.sp
                                        ),
                                        color = fg
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = line.text.ifEmpty { " " },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (line.kind == DiffLineKind.ADDED) FontWeight.SemiBold else FontWeight.Normal,
                                            textDecoration = if (line.kind == DiffLineKind.REMOVED) TextDecoration.LineThrough else TextDecoration.None,
                                            fontSize = 12.sp
                                        ),
                                        color = fg,
                                        softWrap = false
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
