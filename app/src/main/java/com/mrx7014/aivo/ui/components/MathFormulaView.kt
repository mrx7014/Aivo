package com.mrx7014.aivo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.core.markdown.InlineMathRole
import com.mrx7014.aivo.core.markdown.LatexMathParser
import com.mrx7014.aivo.core.markdown.MathAccentKind
import com.mrx7014.aivo.core.markdown.MathMatrixKind
import com.mrx7014.aivo.core.markdown.MathNode
import com.mrx7014.aivo.core.markdown.MathParseResult
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebSurfaceLow
import com.mrx7014.aivo.ui.theme.DarkwebTextPrimary
import com.mrx7014.aivo.ui.theme.LocalAmoledMode
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode

/**
 * Appends an inline LaTeX math span into an [AnnotatedString.Builder].
 * If parsing fails, appends [rawFallback] verbatim so broken expressions never vanish or crash.
 */
internal fun AnnotatedString.Builder.appendInlineLatexMath(
    latex: String,
    rawFallback: String,
    baseFontSize: TextUnit,
    mathColor: Color,
    operatorColor: Color
) {
    val runs = LatexMathParser.formatInline(latex)
    if (runs == null) {
        append(rawFallback)
        return
    }
    val scriptSize = if (baseFontSize != TextUnit.Unspecified) {
        (baseFontSize.value * 0.72f).coerceAtLeast(10f).sp
    } else {
        11.sp
    }
    // Wrap in LRI ... PDI Unicode isolate so inline math stays LTR inside Arabic RTL sentences
    append('\u2066')
    for (run in runs) {
        val style = when (run.role) {
            InlineMathRole.NORMAL -> SpanStyle(
                fontFamily = FontFamily.Serif,
                color = mathColor
            )
            InlineMathRole.ITALIC -> SpanStyle(
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                color = mathColor
            )
            InlineMathRole.BOLD -> SpanStyle(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = mathColor
            )
            InlineMathRole.OPERATOR -> SpanStyle(
                fontFamily = FontFamily.Serif,
                color = operatorColor
            )
            InlineMathRole.SUPERSCRIPT -> SpanStyle(
                fontFamily = FontFamily.Serif,
                fontSize = scriptSize,
                baselineShift = BaselineShift.Superscript,
                color = mathColor
            )
            InlineMathRole.SUBSCRIPT -> SpanStyle(
                fontFamily = FontFamily.Serif,
                fontSize = scriptSize,
                baselineShift = BaselineShift.Subscript,
                color = mathColor
            )
        }
        withStyle(style) {
            append(run.text)
        }
    }
    append('\u2069')
}

/**
 * Offline 2D display math formula renderer for `$$...$$` and `\[...\]` blocks.
 * Falls back cleanly to raw text when parsing fails, scrolls horizontally on narrow screens,
 * and always renders LTR even inside Arabic RTL conversations.
 */
@Composable
fun MathFormulaBlock(
    latex: String,
    rawFallback: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val isUncensored = LocalUncensoredMode.current
    val isAmoled = LocalAmoledMode.current
    val parseResult = remember(latex) { LatexMathParser.parse(latex) }

    val containerColor = when {
        isUncensored -> DarkwebSurfaceLow
        isAmoled -> Color(0xFF0A0C10)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        isUncensored -> DarkwebBorder
        isAmoled -> Color(0xFF232933)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val fgColor = if (isUncensored) DarkwebTextPrimary else textColor

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (isUncensored) 10.dp else 14.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                when (parseResult) {
                    is MathParseResult.Success -> {
                        MathNodeView(
                            node = parseResult.root,
                            fontSize = 18.sp,
                            color = fgColor
                        )
                    }
                    is MathParseResult.Failure -> {
                        Text(
                            text = rawFallback,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = fgColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MathNodeView(
    node: MathNode,
    fontSize: TextUnit,
    color: Color
) {
    val scaledScript = (fontSize.value * 0.72f).coerceAtLeast(10f).sp
    val scaledFraction = (fontSize.value * 0.86f).coerceAtLeast(11f).sp

    when (node) {
        is MathNode.Row -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                node.items.forEach { child ->
                    MathNodeView(node = child, fontSize = fontSize, color = color)
                }
            }
        }

        is MathNode.Symbol -> {
            val horizontalPad = if (node.isOperator && node.text in DISPLAY_SPACED_OPERATORS) 4.dp else 0.dp
            Text(
                text = node.text,
                fontFamily = FontFamily.Serif,
                fontSize = fontSize,
                fontStyle = if (node.isItalic) FontStyle.Italic else FontStyle.Normal,
                fontWeight = if (node.isBold) FontWeight.Bold else FontWeight.Normal,
                color = color,
                softWrap = false,
                modifier = Modifier.padding(horizontal = horizontalPad)
            )
        }

        is MathNode.NumberLiteral -> {
            Text(
                text = node.value,
                fontFamily = FontFamily.Serif,
                fontSize = fontSize,
                color = color,
                softWrap = false
            )
        }

        is MathNode.TextRun -> {
            Text(
                text = node.text,
                fontFamily = if (node.isMonospace) FontFamily.Monospace else FontFamily.Serif,
                fontSize = fontSize,
                fontWeight = if (node.isBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (node.isItalic) FontStyle.Italic else FontStyle.Normal,
                color = color,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        is MathNode.Space -> {
            if (node.widthEm > 0f) {
                Spacer(modifier = Modifier.width((fontSize.value * node.widthEm * 0.55f).dp))
            }
        }

        is MathNode.Fraction -> {
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MathNodeView(node = node.numerator, fontSize = scaledFraction, color = color)
                }
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.2.dp,
                    color = color
                )
                Box(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MathNodeView(node = node.denominator, fontSize = scaledFraction, color = color)
                }
            }
        }

        is MathNode.Binomial -> {
            MathBracketWrapper(left = "(", right = ")", color = color) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    MathNodeView(node = node.top, fontSize = scaledFraction, color = color)
                    MathNodeView(node = node.bottom, fontSize = scaledFraction, color = color)
                }
            }
        }

        is MathNode.Sqrt -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                if (node.index != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Top)
                            .padding(end = 1.dp)
                    ) {
                        MathNodeView(
                            node = node.index,
                            fontSize = (fontSize.value * 0.62f).coerceAtLeast(9.5f).sp,
                            color = color
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .drawBehind {
                            val strokePx = 1.3.dp.toPx()
                            val radicalWidth = 11.dp.toPx()
                            val topY = strokePx
                            val midY = size.height * 0.60f
                            val botY = size.height - strokePx
                            val path = Path().apply {
                                moveTo(0f, midY)
                                lineTo(radicalWidth * 0.28f, midY - 1.dp.toPx())
                                lineTo(radicalWidth * 0.52f, botY)
                                lineTo(radicalWidth, topY)
                                lineTo(size.width, topY)
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(
                                    width = strokePx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                        .padding(start = 13.dp, end = 4.dp, top = 4.dp, bottom = 1.dp)
                ) {
                    MathNodeView(node = node.radicand, fontSize = fontSize, color = color)
                }
            }
        }

        is MathNode.Script -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MathNodeView(node = node.base, fontSize = fontSize, color = color)
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.padding(start = 1.dp)
                ) {
                    if (node.sup != null) {
                        Box(modifier = Modifier.padding(bottom = if (node.sub != null) 1.dp else 6.dp)) {
                            MathNodeView(node = node.sup, fontSize = scaledScript, color = color)
                        }
                    }
                    if (node.sub != null) {
                        Box(modifier = Modifier.padding(top = if (node.sup != null) 1.dp else 6.dp)) {
                            MathNodeView(node = node.sub, fontSize = scaledScript, color = color)
                        }
                    }
                }
            }
        }

        is MathNode.BigOperator -> {
            val opFontSize = if (node.isWordOperator) fontSize else (fontSize.value * 1.45f).sp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                if (node.upper != null) {
                    MathNodeView(node = node.upper, fontSize = scaledScript, color = color)
                }
                Text(
                    text = node.symbol,
                    fontFamily = FontFamily.Serif,
                    fontSize = opFontSize,
                    color = color,
                    softWrap = false
                )
                if (node.lower != null) {
                    MathNodeView(node = node.lower, fontSize = scaledScript, color = color)
                }
            }
        }

        is MathNode.Delimited -> {
            MathBracketWrapper(left = node.left, right = node.right, color = color) {
                MathNodeView(node = node.content, fontSize = fontSize, color = color)
            }
        }

        is MathNode.Accent -> {
            when (node.kind) {
                MathAccentKind.OVERLINE -> {
                    Column(
                        modifier = Modifier.width(IntrinsicSize.Max),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalDivider(thickness = 1.1.dp, color = color)
                        Spacer(modifier = Modifier.height(1.dp))
                        MathNodeView(node = node.content, fontSize = fontSize, color = color)
                    }
                }
                MathAccentKind.UNDERLINE -> {
                    Column(
                        modifier = Modifier.width(IntrinsicSize.Max),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MathNodeView(node = node.content, fontSize = fontSize, color = color)
                        Spacer(modifier = Modifier.height(1.dp))
                        HorizontalDivider(thickness = 1.1.dp, color = color)
                    }
                }
                MathAccentKind.HAT,
                MathAccentKind.VEC,
                MathAccentKind.TILDE,
                MathAccentKind.DOT,
                MathAccentKind.DDOT -> {
                    val mark = when (node.kind) {
                        MathAccentKind.HAT -> "^"
                        MathAccentKind.VEC -> "→"
                        MathAccentKind.TILDE -> "~"
                        MathAccentKind.DOT -> "·"
                        MathAccentKind.DDOT -> "··"
                        MathAccentKind.OVERLINE,
                        MathAccentKind.UNDERLINE -> ""
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = mark,
                            fontFamily = FontFamily.Serif,
                            fontSize = (fontSize.value * 0.62f).coerceAtLeast(9.sp.value).sp,
                            lineHeight = (fontSize.value * 0.55f).coerceAtLeast(8.sp.value).sp,
                            color = color,
                            softWrap = false
                        )
                        MathNodeView(node = node.content, fontSize = fontSize, color = color)
                    }
                }
            }
        }

        is MathNode.Matrix -> {
            val (left, right) = when (node.kind) {
                MathMatrixKind.PLAIN, MathMatrixKind.ALIGNED -> "" to ""
                MathMatrixKind.PARENS -> "(" to ")"
                MathMatrixKind.BRACKETS -> "[" to "]"
                MathMatrixKind.BRACES -> "{" to "}"
                MathMatrixKind.BARS -> "|" to "|"
                MathMatrixKind.DOUBLE_BARS -> "‖" to "‖"
                MathMatrixKind.CASES -> "{" to ""
            }
            val cellSize = if (node.kind == MathMatrixKind.ALIGNED) fontSize else scaledFraction
            MathBracketWrapper(left = left, right = right, color = color) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = if (node.kind == MathMatrixKind.CASES || node.kind == MathMatrixKind.ALIGNED) {
                        Alignment.Start
                    } else {
                        Alignment.CenterHorizontally
                    },
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    node.rows.forEach { rowCells ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowCells.forEach { cell ->
                                MathNodeView(node = cell, fontSize = cellSize, color = color)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draws clean, full-height scalable mathematical delimiters around multi-line structures
 * (fractions, matrices, binomials, cases, `\left...\right`).
 */
@Composable
private fun MathBracketWrapper(
    left: String,
    right: String,
    color: Color,
    content: @Composable () -> Unit
) {
    val startPad = if (left.isNotEmpty()) 9.dp else 0.dp
    val endPad = if (right.isNotEmpty()) 9.dp else 0.dp
    Box(
        modifier = Modifier
            .drawBehind {
                val strokePx = 1.25.dp.toPx()
                val w = 6.dp.toPx()
                if (left.isNotEmpty()) {
                    drawDelimiter(left, isLeft = true, widthPx = w, heightPx = size.height, color = color, strokePx = strokePx)
                }
                if (right.isNotEmpty()) {
                    drawDelimiter(right, isLeft = false, widthPx = w, heightPx = size.height, color = color, strokePx = strokePx)
                }
            }
            .padding(start = startPad, end = endPad)
    ) {
        content()
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDelimiter(
    delim: String,
    isLeft: Boolean,
    widthPx: Float,
    heightPx: Float,
    color: Color,
    strokePx: Float
) {
    val x0 = if (isLeft) strokePx else size.width - widthPx - strokePx
    val xMid = x0 + widthPx * 0.5f
    val xRight = x0 + widthPx
    val top = strokePx
    val bottom = (heightPx - strokePx).coerceAtLeast(top + 2f)
    val midY = (top + bottom) * 0.5f
    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (delim) {
        "(" -> {
            val path = Path().apply {
                moveTo(xRight, top)
                quadraticTo(x0, midY, xRight, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        ")" -> {
            val path = Path().apply {
                moveTo(x0, top)
                quadraticTo(xRight, midY, x0, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        "[" -> {
            val path = Path().apply {
                moveTo(xRight, top)
                lineTo(x0, top)
                lineTo(x0, bottom)
                lineTo(xRight, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        "]" -> {
            val path = Path().apply {
                moveTo(x0, top)
                lineTo(xRight, top)
                lineTo(xRight, bottom)
                lineTo(x0, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        "{" -> {
            val path = Path().apply {
                moveTo(xRight, top)
                quadraticTo(xMid, top, xMid, top + (bottom - top) * 0.25f)
                lineTo(xMid, midY - strokePx * 2f)
                quadraticTo(xMid, midY, x0, midY)
                quadraticTo(xMid, midY, xMid, midY + strokePx * 2f)
                lineTo(xMid, bottom - (bottom - top) * 0.25f)
                quadraticTo(xMid, bottom, xRight, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        "}" -> {
            val path = Path().apply {
                moveTo(x0, top)
                quadraticTo(xMid, top, xMid, top + (bottom - top) * 0.25f)
                lineTo(xMid, midY - strokePx * 2f)
                quadraticTo(xMid, midY, xRight, midY)
                quadraticTo(xMid, midY, xMid, midY + strokePx * 2f)
                lineTo(xMid, bottom - (bottom - top) * 0.25f)
                quadraticTo(xMid, bottom, x0, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        "|" -> {
            drawLine(color = color, start = Offset(xMid, top), end = Offset(xMid, bottom), strokeWidth = strokePx)
        }
        "‖" -> {
            val gap = strokePx * 1.4f
            drawLine(color = color, start = Offset(xMid - gap, top), end = Offset(xMid - gap, bottom), strokeWidth = strokePx)
            drawLine(color = color, start = Offset(xMid + gap, top), end = Offset(xMid + gap, bottom), strokeWidth = strokePx)
        }
        "⟨" -> {
            val path = Path().apply {
                moveTo(xRight, top)
                lineTo(x0, midY)
                lineTo(xRight, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        "⟩" -> {
            val path = Path().apply {
                moveTo(x0, top)
                lineTo(xRight, midY)
                lineTo(x0, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        "⌊" -> {
            val path = Path().apply {
                moveTo(x0, top)
                lineTo(x0, bottom)
                lineTo(xRight, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        "⌋" -> {
            val path = Path().apply {
                moveTo(xRight, top)
                lineTo(xRight, bottom)
                lineTo(x0, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        "⌈" -> {
            val path = Path().apply {
                moveTo(xRight, top)
                lineTo(x0, top)
                lineTo(x0, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
        "⌉" -> {
            val path = Path().apply {
                moveTo(x0, top)
                lineTo(xRight, top)
                lineTo(xRight, bottom)
            }
            drawPath(path, color = color, style = stroke)
        }
    }
}

private val DISPLAY_SPACED_OPERATORS = setOf(
    "+", "−", "=", "<", ">", "≤", "≥", "≠", "≈", "≡", "∼", "≃", "≅", "∝",
    "±", "∓", "×", "÷", "→", "←", "↔", "⇒", "⇐", "⇔", "↦", "∈", "∉",
    "⊂", "⊆", "⊃", "⊇", "∪", "∩", "∧", "∨"
)
