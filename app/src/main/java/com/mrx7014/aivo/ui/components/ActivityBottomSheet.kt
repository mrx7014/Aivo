package com.mrx7014.aivo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.ActivityEvent
import com.mrx7014.aivo.domain.model.ActivityEventType
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimson
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebObsidian
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebTextMuted
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ActivityFilter(val labelRes: Int) {
    ALL(R.string.activity_filter_all),
    NETWORK(R.string.activity_filter_network),
    TOOLS(R.string.activity_filter_tools),
    REASONING(R.string.activity_filter_reasoning),
    ERRORS(R.string.activity_filter_errors)
}

private val TerminalBg = Color(0xFF0C1212)
private val TerminalCard = Color(0xFF151E1E)
private val TerminalText = Color(0xFFDCE6E4)
private val TerminalMuted = Color(0xFF8AA09D)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityBottomSheet(
    events: List<ActivityEvent>,
    onCopyLog: () -> String,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val isUncensored = LocalUncensoredMode.current
    val bgColor = if (isUncensored) DarkwebObsidian else TerminalBg
    val cardColor = if (isUncensored) DarkwebSurface else TerminalCard
    val textColor = if (isUncensored) DarkwebTextPrimary else TerminalText
    val mutedColor = if (isUncensored) DarkwebTextMuted else TerminalMuted
    val accentColor = if (isUncensored) DarkwebCrimson else Color(0xFF66E2D5)

    val sheetState = rememberBottomSheetState(
        SheetValue.Hidden,
        setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    var selectedFilter by remember { mutableStateOf(ActivityFilter.ALL) }

    val filtered = remember(events, selectedFilter) {
        when (selectedFilter) {
            ActivityFilter.ALL -> events
            ActivityFilter.NETWORK -> events.filter {
                it.type == ActivityEventType.REQUEST ||
                    it.type == ActivityEventType.RESPONSE ||
                    it.type == ActivityEventType.FALLBACK
            }
            ActivityFilter.TOOLS -> events.filter {
                it.type == ActivityEventType.TOOL_CALL ||
                    it.type == ActivityEventType.TOOL_RESULT ||
                    it.type == ActivityEventType.TERMUX
            }
            ActivityFilter.REASONING -> events.filter { it.type == ActivityEventType.REASONING }
            ActivityFilter.ERRORS -> events.filter { it.type == ActivityEventType.ERROR }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bgColor,
        contentColor = textColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 600.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.activity_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { clipboard.setText(AnnotatedString(onCopyLog())) },
                    enabled = events.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.activity_copy_log),
                        tint = textColor
                    )
                }
                IconButton(onClick = onClear, enabled = events.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.activity_clear),
                        tint = textColor
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = stringResource(filter.labelRes),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = cardColor,
                            labelColor = mutedColor,
                            selectedContainerColor = if (isUncensored) DarkwebBlood else Color(0xFF1D3E3B),
                            selectedLabelColor = if (isUncensored) DarkwebCrimsonBright else Color(0xFF8FF2E8)
                        )
                    )
                }
            }

            HorizontalDivider(color = if (isUncensored) DarkwebBorder else Color(0xFF223030))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.activity_empty),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = mutedColor
                    )
                }
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { event ->
                            TerminalEventRow(
                                event = event,
                                cardColor = cardColor,
                                textColor = textColor,
                                mutedColor = mutedColor,
                                isUncensored = isUncensored
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalEventRow(
    event: ActivityEvent,
    cardColor: Color,
    textColor: Color,
    mutedColor: Color,
    isUncensored: Boolean
) {
    var expanded by remember(event.id) { mutableStateOf(event.type == ActivityEventType.ERROR) }
    val timeText = remember(event.timestamp) {
        SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(event.timestamp))
    }
    val (tag, tagColor) = when (event.type) {
        ActivityEventType.REQUEST -> "REQ" to (if (isUncensored) DarkwebCrimsonBright else Color(0xFF64B5F6))
        ActivityEventType.RESPONSE -> "RES" to (if (isUncensored) DarkwebCrimson else Color(0xFF66E2D5))
        ActivityEventType.FALLBACK -> "FBCK" to Color(0xFFFFB74D)
        ActivityEventType.TOOL_CALL -> "TOOL" to Color(0xFFCE93D8)
        ActivityEventType.TOOL_RESULT -> "OUT" to Color(0xFF81C784)
        ActivityEventType.REASONING -> "THNK" to Color(0xFF90CAF9)
        ActivityEventType.TERMUX -> "SH" to Color(0xFFFFD54F)
        ActivityEventType.ERROR -> "ERR" to Color(0xFFEF5350)
    }

    Surface(
        shape = if (isUncensored) RoundedCornerShape(4.dp) else RoundedCornerShape(12.dp),
        color = cardColor,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = event.detail.isNotBlank()) { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = timeText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = mutedColor
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tagColor.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = tag,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = tagColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                event.statusCode?.let { code ->
                    Text(
                        text = "HTTP $code",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = if (code in 200..299) Color(0xFF81C784) else Color(0xFFFF8A65)
                    )
                }
                event.durationMs?.let { ms ->
                    Text(
                        text = "${ms}ms",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = mutedColor
                    )
                }
            }
            Text(
                text = event.title,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = textColor
            )
            AnimatedVisibility(visible = expanded && event.detail.isNotBlank()) {
                Text(
                    text = event.detail,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = mutedColor,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
