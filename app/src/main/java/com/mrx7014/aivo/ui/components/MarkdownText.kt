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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.chat.ChatSearchMatcher
import com.mrx7014.aivo.core.markdown.CodeHighlightPalette
import com.mrx7014.aivo.core.markdown.CodeSyntaxHighlighter
import com.mrx7014.aivo.core.markdown.InlineSpan
import com.mrx7014.aivo.core.markdown.MarkdownBlock
import com.mrx7014.aivo.core.markdown.MarkdownParser
import com.mrx7014.aivo.core.markdown.MarkdownPlainText
import com.mrx7014.aivo.ui.theme.LocalAmoledMode
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
private fun rememberSpansDirection(spans: List<InlineSpan>): LayoutDirection {
    val fallback = LocalLayoutDirection.current
    val isRtl = remember(spans) {
        MarkdownPlainText.isFirstStrongRtl(MarkdownPlainText.spansToPlainText(spans))
    }
    return when (isRtl) {
        true -> LayoutDirection.Rtl
        false -> LayoutDirection.Ltr
        null -> fallback
    }
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    highlightQuery: String = "",
    onBookmarkCodeBlock: ((language: String, code: String) -> Unit)? = null,
    onSaveCodeBlock: ((language: String, code: String) -> Unit)? = null,
    onDiffCodeBlock: ((language: String, code: String) -> Unit)? = null
) {
    val blocks = remember(markdown) { MarkdownParser.parse(markdown) }
    val uriHandler = LocalUriHandler.current

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            blocks.forEach { block ->
                when (block) {
                    is MarkdownBlock.Heading -> {
                        val style = when (block.level) {
                            1 -> MaterialTheme.typography.headlineSmall
                            2 -> MaterialTheme.typography.titleLarge
                            3 -> MaterialTheme.typography.titleMedium
                            else -> MaterialTheme.typography.titleSmall
                        }
                        val dir = rememberSpansDirection(block.spans)
                        CompositionLocalProvider(LocalLayoutDirection provides dir) {
                            InlineMarkdownText(
                                spans = block.spans,
                                style = style.copy(
                                    color = textColor,
                                    fontWeight = FontWeight.Bold,
                                    textDirection = TextDirection.Content
                                ),
                                highlightQuery = highlightQuery,
                                modifier = Modifier.fillMaxWidth(),
                                onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                            )
                        }
                    }

                    is MarkdownBlock.Paragraph -> {
                        val dir = rememberSpansDirection(block.spans)
                        CompositionLocalProvider(LocalLayoutDirection provides dir) {
                            InlineMarkdownText(
                                spans = block.spans,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = textColor,
                                    textDirection = TextDirection.Content
                                ),
                                highlightQuery = highlightQuery,
                                modifier = Modifier.fillMaxWidth(),
                                onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                            )
                        }
                    }

                    is MarkdownBlock.CodeBlock -> {
                        CodeBlockCard(
                            language = block.language,
                            code = block.code,
                            highlightQuery = highlightQuery,
                            onBookmark = onBookmarkCodeBlock?.let { cb ->
                                { cb(block.language, block.code) }
                            },
                            onSave = onSaveCodeBlock?.let { cb ->
                                { cb(block.language, block.code) }
                            },
                            onDiff = onDiffCodeBlock?.let { cb ->
                                { cb(block.language, block.code) }
                            }
                        )
                    }

                    is MarkdownBlock.MathBlock -> {
                        MathFormulaBlock(
                            latex = block.latex,
                            rawFallback = block.rawFallback,
                            textColor = textColor
                        )
                    }

                    is MarkdownBlock.BlockQuote -> {
                        val dir = rememberSpansDirection(block.spans)
                        CompositionLocalProvider(LocalLayoutDirection provides dir) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                                    .padding(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                InlineMarkdownText(
                                    spans = block.spans,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontStyle = FontStyle.Italic,
                                        textDirection = TextDirection.Content
                                    ),
                                    highlightQuery = highlightQuery,
                                    modifier = Modifier.weight(1f),
                                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                                )
                            }
                        }
                    }

                    is MarkdownBlock.BulletList -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            block.items.forEach { itemSpans ->
                                val dir = rememberSpansDirection(itemSpans)
                                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                        InlineMarkdownText(
                                            spans = itemSpans,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                color = textColor,
                                                textDirection = TextDirection.Content
                                            ),
                                            highlightQuery = highlightQuery,
                                            modifier = Modifier.weight(1f),
                                            onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is MarkdownBlock.NumberedList -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            block.items.forEach { (num, itemSpans) ->
                                val dir = rememberSpansDirection(itemSpans)
                                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "$num.",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                        InlineMarkdownText(
                                            spans = itemSpans,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                color = textColor,
                                                textDirection = TextDirection.Content
                                            ),
                                            highlightQuery = highlightQuery,
                                            modifier = Modifier.weight(1f),
                                            onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is MarkdownBlock.Table -> {
                        MarkdownTable(
                            headers = block.headers,
                            rows = block.rows,
                            textColor = textColor,
                            highlightQuery = highlightQuery,
                            onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                        )
                    }

                    is MarkdownBlock.Image -> {
                        MarkdownImageCard(
                            alt = block.alt,
                            url = block.url
                        )
                    }

                    MarkdownBlock.HorizontalRule -> {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineMarkdownText(
    spans: List<InlineSpan>,
    style: TextStyle,
    highlightQuery: String = "",
    modifier: Modifier = Modifier,
    onOpenUrl: (String) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val codeFg = MaterialTheme.colorScheme.onSurface
    val highlightBg = MaterialTheme.colorScheme.tertiaryContainer
    val highlightFg = MaterialTheme.colorScheme.onTertiaryContainer

    val annotated = remember(spans, primary, codeBg, codeFg, highlightQuery, highlightBg, highlightFg) {
        val base = buildAnnotatedString {
            spans.forEach { span ->
                when (span) {
                    is InlineSpan.Text -> append(span.text)
                    is InlineSpan.Bold -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(span.text)
                    }
                    is InlineSpan.Italic -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(span.text)
                    }
                    is InlineSpan.BoldItalic -> withStyle(
                        SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
                    ) {
                        append(span.text)
                    }
                    is InlineSpan.Strikethrough -> withStyle(
                        SpanStyle(textDecoration = TextDecoration.LineThrough)
                    ) {
                        append(span.text)
                    }
                    is InlineSpan.Code -> withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBg,
                            color = codeFg,
                            fontSize = 13.sp
                        )
                    ) {
                        append(" ${span.code} ")
                    }
                    is InlineSpan.Math -> {
                        appendInlineLatexMath(
                            latex = span.latex,
                            rawFallback = span.rawFallback,
                            baseFontSize = style.fontSize,
                            mathColor = style.color,
                            operatorColor = primary
                        )
                    }
                    is InlineSpan.Link -> {
                        val safeUrl = span.url.trim()
                        if (safeUrl.startsWith("http://") || safeUrl.startsWith("https://")) {
                            withLink(
                                LinkAnnotation.Url(
                                    url = safeUrl,
                                    styles = TextLinkStyles(
                                        style = SpanStyle(
                                            color = primary,
                                            textDecoration = TextDecoration.Underline,
                                            fontWeight = FontWeight.Medium
                                        )
                                    ),
                                    linkInteractionListener = { onOpenUrl(safeUrl) }
                                )
                            ) {
                                append(span.label)
                            }
                        } else {
                            append(span.label)
                        }
                    }
                }
            }
        }
        ChatSearchMatcher.highlightAnnotatedString(
            source = base,
            query = highlightQuery,
            highlightBg = highlightBg,
            highlightFg = highlightFg
        )
    }

    Text(
        text = annotated,
        style = style.copy(textDirection = TextDirection.Content),
        modifier = modifier
    )
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    highlightQuery: String = "",
    onBookmark: (() -> Unit)? = null,
    onSave: (() -> Unit)? = null,
    onDiff: (() -> Unit)? = null
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var bookmarked by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    val canPreview = remember(language, code) { isPreviewableCodeBlock(language, code) }

    val isUncensored = LocalUncensoredMode.current
    val isAmoled = LocalAmoledMode.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = remember(isDark, isAmoled, isUncensored) {
        CodeHighlightPalette.forTheme(
            isDark = isDark,
            isAmoled = isAmoled,
            isUncensored = isUncensored
        )
    }
    val highlightBg = MaterialTheme.colorScheme.tertiaryContainer
    val highlightFg = MaterialTheme.colorScheme.onTertiaryContainer

    // Check LRU cache synchronously so completed blocks never flicker or re-tokenize during streaming;
    // uncached (e.g. actively streaming) blocks are highlighted off the main thread on Dispatchers.Default.
    val cachedHighlighted = remember(code, language, palette) {
        CodeSyntaxHighlighter.getCached(code, language, palette)
    }
    val highlightedText by produceState(
        initialValue = cachedHighlighted ?: AnnotatedString(code),
        key1 = code,
        key2 = language,
        key3 = palette
    ) {
        val hit = CodeSyntaxHighlighter.getCached(code, language, palette)
        if (hit != null) {
            value = hit
        } else {
            value = withContext(Dispatchers.Default) {
                CodeSyntaxHighlighter.highlight(code, language, palette)
            }
        }
    }
    val displayCode = remember(highlightedText, highlightQuery, highlightBg, highlightFg) {
        ChatSearchMatcher.highlightAnnotatedString(
            source = highlightedText,
            query = highlightQuery,
            highlightBg = highlightBg,
            highlightFg = highlightFg
        )
    }

    val languageLabel = remember(language) {
        if (language.isBlank()) "" else CodeSyntaxHighlighter.displayLabel(language)
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    if (showPreview) {
        CodePreviewDialog(
            language = language,
            code = code,
            onDismiss = { showPreview = false }
        )
    }

    val cornerShape = RoundedCornerShape(if (isUncensored) 10.dp else 16.dp)

    // Code blocks always render LTR even inside Arabic RTL chat messages
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cornerShape,
            color = palette.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = palette.border,
                        shape = cornerShape
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.headerBackground)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = languageLabel.ifBlank { stringResource(R.string.chat_code_language_default) },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.comment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (canPreview) {
                            TextButton(onClick = { showPreview = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.action_preview),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.action_preview),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        if (onDiff != null) {
                            IconButton(onClick = onDiff) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                                    contentDescription = stringResource(R.string.code_diff_action_cd),
                                    tint = palette.comment,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (onSave != null) {
                            IconButton(onClick = onSave) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = stringResource(R.string.code_save_action_cd),
                                    tint = palette.comment,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (onBookmark != null) {
                            IconButton(
                                onClick = {
                                    onBookmark()
                                    bookmarked = true
                                }
                            ) {
                                Icon(
                                    imageVector = if (bookmarked) Icons.Rounded.Check else Icons.Rounded.BookmarkAdd,
                                    contentDescription = stringResource(R.string.saved_library_code_bookmark),
                                    tint = if (bookmarked) MaterialTheme.colorScheme.primary else palette.comment,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(code))
                                copied = true
                            }
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.action_copy),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (copied) stringResource(R.string.action_copied) else stringResource(R.string.action_copy),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = displayCode,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        ),
                        color = palette.plain
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownTable(
    headers: List<List<InlineSpan>>,
    rows: List<List<List<InlineSpan>>>,
    textColor: Color,
    highlightQuery: String = "",
    onOpenUrl: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                headers.forEach { cell ->
                    InlineMarkdownText(
                        spans = cell,
                        style = MaterialTheme.typography.labelLarge.copy(color = textColor),
                        highlightQuery = highlightQuery,
                        modifier = Modifier.width(120.dp),
                        onOpenUrl = onOpenUrl
                    )
                }
            }
            rows.forEach { row ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    row.forEach { cell ->
                        InlineMarkdownText(
                            spans = cell,
                            style = MaterialTheme.typography.bodyMedium.copy(color = textColor),
                            highlightQuery = highlightQuery,
                            modifier = Modifier.width(120.dp),
                            onOpenUrl = onOpenUrl
                        )
                    }
                }
            }
        }
    }
}
