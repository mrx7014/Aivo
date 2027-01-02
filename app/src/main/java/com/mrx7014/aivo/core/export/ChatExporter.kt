package com.mrx7014.aivo.core.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.mrx7014.aivo.core.network.ReadableErrorMapper
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil

enum class ChatExportFormat {
    IMAGE,
    MARKDOWN,
    PDF
}

/**
 * Exports a conversation into Share Image (PNG), Markdown, or multi-page A4 PDF.
 *
 * Security & Terms invariants:
 * - Every exported message is passed through [ReadableErrorMapper.redactTechnicalDetails] so API keys,
 *   Bearer tokens, or sensitive headers can NEVER leak into shared images, Markdown, or PDFs.
 * - Gemini grounding search links/suggestions are never persisted or exported.
 */
object ChatExporter {

    private const val SHARE_IMAGE_WIDTH = 1080
    private const val SHARE_IMAGE_MAX_HEIGHT = 3600
    private const val SHARE_IMAGE_MAX_MESSAGES = 14
    private const val PDF_PAGE_WIDTH = 595 // A4 points @ 72dpi
    private const val PDF_PAGE_HEIGHT = 842

    fun sanitizeText(raw: String): String =
        ReadableErrorMapper.redactTechnicalDetails(raw)

    fun buildSafeFileName(title: String, extension: String): String {
        val cleaned = title
            .replace(Regex("[^a-zA-Z0-9._\\-\\u0600-\\u06FF ]"), "_")
            .trim()
            .take(48)
            .ifBlank { "aivo_chat" }
        return "$cleaned.$extension"
    }

    fun buildMarkdown(
        title: String,
        modelLabel: String?,
        messages: List<ChatMessage>
    ): String {
        val sb = StringBuilder()
        sb.append("# ").append(sanitizeText(title.ifBlank { "Aivo Chat" })).append("\n")
        if (!modelLabel.isNullOrBlank()) {
            sb.append("_Model: ").append(sanitizeText(modelLabel)).append("_\n")
        }
        sb.append("\n")
        for (msg in messages) {
            if (msg.isError || msg.content.isBlank()) continue
            val roleLabel = if (msg.role == MessageRole.USER) "User" else "Assistant"
            sb.append("### ").append(roleLabel)
            if (msg.role == MessageRole.ASSISTANT && !msg.modelId.isNullOrBlank()) {
                sb.append(" (").append(sanitizeText(msg.modelId)).append(")")
            }
            sb.append("\n\n")
            sb.append(sanitizeText(msg.content)).append("\n\n")
            if (!msg.isGeminiGrounded && msg.searchSources.isNotEmpty()) {
                sb.append("**Sources:**\n")
                msg.searchSources.take(6).forEach { src ->
                    val safeTitle = sanitizeText(src.title.ifBlank { src.url })
                    val safeUrl = sanitizeText(src.url)
                    sb.append("- [").append(safeTitle).append("](").append(safeUrl).append(")\n")
                }
                sb.append("\n")
            }
            sb.append("---\n\n")
        }
        return sb.toString().trimEnd()
    }

    fun estimatePdfPageCount(messages: List<ChatMessage>): Int {
        val totalChars = messages
            .filterNot { it.isError || it.content.isBlank() }
            .sumOf { it.content.length + 40 }
        if (totalChars <= 0) return 1
        return ceil(totalChars / 1900.0).toInt().coerceIn(1, 50)
    }

    fun renderShareImage(
        title: String,
        modelLabel: String?,
        messages: List<ChatMessage>,
        darkTheme: Boolean,
        moreMessagesFormatter: (Int) -> String = { "+$it earlier messages" }
    ): Bitmap {
        val cleanMessages = messages.filterNot { it.isError || it.content.isBlank() }
        val hiddenCount = (cleanMessages.size - SHARE_IMAGE_MAX_MESSAGES).coerceAtLeast(0)
        val shown = cleanMessages.takeLast(SHARE_IMAGE_MAX_MESSAGES)

        val bgColor = if (darkTheme) Color.parseColor("#0F1419") else Color.parseColor("#F8FAFC")
        val cardSurface = if (darkTheme) Color.parseColor("#18202A") else Color.parseColor("#FFFFFF")
        val userBubble = if (darkTheme) Color.parseColor("#0D4F4A") else Color.parseColor("#D8F3EF")
        val primaryText = if (darkTheme) Color.parseColor("#F1F5F9") else Color.parseColor("#0F172A")
        val mutedText = if (darkTheme) Color.parseColor("#94A3B8") else Color.parseColor("#475569")
        val accentColor = if (darkTheme) Color.parseColor("#2DD4BF") else Color.parseColor("#00796B")
        val dividerColor = if (darkTheme) Color.parseColor("#263240") else Color.parseColor("#E2E8F0")

        val padX = 56
        val contentWidth = SHARE_IMAGE_WIDTH - padX * 2

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryText
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 24f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryText
            textSize = 30f
        }

        val titleLayout = buildStaticLayout(sanitizeText(title.ifBlank { "Aivo" }), titlePaint, contentWidth)
        val subtitleText = buildString {
            append("Aivo")
            if (!modelLabel.isNullOrBlank()) {
                append(" · ").append(sanitizeText(modelLabel))
            }
        }
        val subtitleLayout = buildStaticLayout(subtitleText, subtitlePaint, contentWidth)

        data class DrawnBlock(
            val isUser: Boolean,
            val roleLayout: StaticLayout,
            val bodyLayout: StaticLayout,
            val blockHeight: Int
        )

        val blocks = mutableListOf<DrawnBlock>()
        val headerHeight = 56 + titleLayout.height + 12 + subtitleLayout.height + 36
        var runningHeight = headerHeight + (if (hiddenCount > 0) 56 else 0)
        val bubblePad = 28
        val bubbleMaxW = (contentWidth * 0.86f).toInt()

        for (msg in shown) {
            val isUser = msg.role == MessageRole.USER
            val maxTextW = if (isUser) bubbleMaxW - bubblePad * 2 else contentWidth - 16
            val roleLabel = if (isUser) "You" else (msg.modelId?.takeIf { it.isNotBlank() }?.let { sanitizeText(it) } ?: "Aivo")
            val roleLayout = buildStaticLayout(roleLabel, metaPaint, maxTextW)
            val snippet = sanitizeText(msg.content).take(900)
            val bodyLayout = buildStaticLayout(snippet, bodyPaint, maxTextW)
            val blockH = roleLayout.height + 8 + bodyLayout.height + (if (isUser) bubblePad * 2 else 18)
            if (runningHeight + blockH + 100 > SHARE_IMAGE_MAX_HEIGHT && blocks.isNotEmpty()) {
                break
            }
            blocks.add(DrawnBlock(isUser, roleLayout, bodyLayout, blockH))
            runningHeight += blockH + 24
        }

        val footerHeight = 76
        val totalHeight = (runningHeight + footerHeight).coerceIn(480, SHARE_IMAGE_MAX_HEIGHT)
        val bitmap = Bitmap.createBitmap(SHARE_IMAGE_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(bgColor)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Top header card
        fillPaint.color = cardSurface
        canvas.drawRoundRect(
            RectF(32f, 28f, (SHARE_IMAGE_WIDTH - 32).toFloat(), (headerHeight - 8).toFloat()),
            28f,
            28f,
            fillPaint
        )

        var y = 52f
        canvas.save()
        canvas.translate(padX.toFloat(), y)
        titleLayout.draw(canvas)
        canvas.restore()
        y += titleLayout.height + 10f

        canvas.save()
        canvas.translate(padX.toFloat(), y)
        subtitleLayout.draw(canvas)
        canvas.restore()
        y = headerHeight + 8f

        if (hiddenCount > 0) {
            val noticeLayout = buildStaticLayout(moreMessagesFormatter(hiddenCount), metaPaint, contentWidth)
            canvas.save()
            canvas.translate(padX.toFloat(), y)
            noticeLayout.draw(canvas)
            canvas.restore()
            y += noticeLayout.height + 24f
        }

        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerColor
            strokeWidth = 2f
        }

        blocks.forEachIndexed { index, block ->
            if (block.isUser) {
                val left = (SHARE_IMAGE_WIDTH - padX - bubbleMaxW).toFloat()
                val right = (SHARE_IMAGE_WIDTH - padX).toFloat()
                fillPaint.color = userBubble
                canvas.drawRoundRect(
                    RectF(left, y, right, y + block.blockHeight),
                    24f,
                    24f,
                    fillPaint
                )
                canvas.save()
                canvas.translate(left + bubblePad, y + bubblePad)
                block.roleLayout.draw(canvas)
                canvas.translate(0f, (block.roleLayout.height + 8).toFloat())
                block.bodyLayout.draw(canvas)
                canvas.restore()
            } else {
                canvas.save()
                canvas.translate(padX.toFloat(), y)
                block.roleLayout.draw(canvas)
                canvas.translate(0f, (block.roleLayout.height + 8).toFloat())
                block.bodyLayout.draw(canvas)
                canvas.restore()
                if (index < blocks.lastIndex) {
                    canvas.drawLine(
                        padX.toFloat(),
                        y + block.blockHeight + 8f,
                        (SHARE_IMAGE_WIDTH - padX).toFloat(),
                        y + block.blockHeight + 8f,
                        divPaint
                    )
                }
            }
            y += block.blockHeight + 24f
        }

        val footerLayout = buildStaticLayout("Exported with Aivo", metaPaint, contentWidth)
        canvas.save()
        canvas.translate(padX.toFloat(), (totalHeight - footerHeight + 20).toFloat())
        footerLayout.draw(canvas)
        canvas.restore()

        return bitmap
    }

    fun writePdf(
        title: String,
        modelLabel: String?,
        messages: List<ChatMessage>,
        outputFile: File
    ): Int {
        val cleanMessages = messages.filterNot { it.isError || it.content.isBlank() }
        val doc = PdfDocument()
        val marginX = 42
        val marginTop = 44
        val marginBottom = 46
        val contentWidth = PDF_PAGE_WIDTH - marginX * 2
        val maxY = PDF_PAGE_HEIGHT - marginBottom

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00796B")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11f
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = marginTop.toFloat()

        fun startNextPage() {
            canvas.drawText("Aivo · Page $pageNum", marginX.toFloat(), (PDF_PAGE_HEIGHT - 20).toFloat(), footerPaint)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = marginTop.toFloat()
        }

        val headerLayout = buildStaticLayout(sanitizeText(title.ifBlank { "Aivo Chat" }), titlePaint, contentWidth)
        canvas.save()
        canvas.translate(marginX.toFloat(), y)
        headerLayout.draw(canvas)
        canvas.restore()
        y += headerLayout.height + 6f

        if (!modelLabel.isNullOrBlank()) {
            val subLayout = buildStaticLayout(sanitizeText(modelLabel), footerPaint, contentWidth)
            canvas.save()
            canvas.translate(marginX.toFloat(), y)
            subLayout.draw(canvas)
            canvas.restore()
            y += subLayout.height + 14f
        } else {
            y += 10f
        }

        for (msg in cleanMessages) {
            val roleLabel = if (msg.role == MessageRole.USER) "User" else {
                msg.modelId?.takeIf { it.isNotBlank() }?.let { "Assistant (${sanitizeText(it)})" } ?: "Assistant"
            }
            val roleLayout = buildStaticLayout(roleLabel, rolePaint, contentWidth)
            if (y + roleLayout.height + 24 > maxY) startNextPage()

            canvas.save()
            canvas.translate(marginX.toFloat(), y)
            roleLayout.draw(canvas)
            canvas.restore()
            y += roleLayout.height + 4f

            // Split long messages paragraph by paragraph so pagination never clips mid-block
            val paragraphs = sanitizeText(msg.content)
                .split(Regex("""\n{2,}"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            for (para in paragraphs) {
                val pLayout = buildStaticLayout(para, bodyPaint, contentWidth)
                if (y + pLayout.height > maxY && y > marginTop + 20f) {
                    startNextPage()
                }
                canvas.save()
                canvas.translate(marginX.toFloat(), y)
                pLayout.draw(canvas)
                canvas.restore()
                y += pLayout.height + 8f
            }
            y += 10f
        }

        canvas.drawText("Aivo · Page $pageNum", marginX.toFloat(), (PDF_PAGE_HEIGHT - 20).toFloat(), footerPaint)
        doc.finishPage(page)

        FileOutputStream(outputFile).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        return pageNum
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .setIncludePad(false)
            .build()
}
