package com.mrx7014.aivo.core.attachments

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.min

/**
 * Pure, dependency-free extractors for Office Open XML (DOCX, XLSX, PPTX) and
 * safe ZIP/APK archive inspection with strict zip-bomb and path-traversal guards.
 */
object DocumentExtractors {

    const val MAX_ARCHIVE_ENTRIES = 400
    const val MAX_TOTAL_UNCOMPRESSED_BYTES = 2 * 1024 * 1024 // 2 MB cap against zip bombs
    const val MAX_SINGLE_ENTRY_BYTES = 256 * 1024 // 256 KB per entry
    const val MAX_EXTRACTED_OUTPUT_CHARS = 120_000
    const val MAX_TEXT_SNIPPETS_IN_ARCHIVE = 6
    const val MAX_TEXT_SNIPPET_CHARS = 6_000

    private val READABLE_ARCHIVE_TEXT_EXTENSIONS = setOf(
        "txt", "md", "markdown", "json", "yaml", "yml", "xml", "csv", "tsv",
        "properties", "gradle", "kts", "kt", "java", "py", "js", "ts", "tsx",
        "jsx", "html", "htm", "css", "sh", "sql", "ini", "toml", "cfg", "log",
        "c", "h", "cpp", "hpp", "rs", "go", "rb", "php", "swift", "dart"
    )

    fun isSafeZipEntryPath(rawName: String): Boolean {
        if (rawName.isBlank()) return false
        if (rawName.contains('\u0000')) return false
        val normalized = rawName.replace('\\', '/')
        if (normalized.startsWith("/")) return false
        val segments = normalized.split('/')
        if (segments.any { it == ".." }) return false
        return true
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 0L) return "0 B"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }

    fun extractDocx(input: InputStream, fileName: String): Result<String> = runCatching {
        val parts = readSelectedZipEntries(input) { name ->
            name == "word/document.xml" ||
                (name.startsWith("word/header") && name.endsWith(".xml")) ||
                (name.startsWith("word/footer") && name.endsWith(".xml"))
        }
        val orderedKeys = parts.keys.sortedWith(
            compareBy<String> { if (it == "word/document.xml") 0 else 1 }.thenBy { it }
        )
        val sb = StringBuilder()
        sb.append("[DOCX Document: ").append(fileName).append("]\n\n")
        for (key in orderedKeys) {
            val xml = parts[key]?.toString(Charsets.UTF_8).orEmpty()
            val text = extractWordXmlText(xml)
            if (text.isNotBlank()) {
                sb.append(text).append("\n\n")
            }
            if (sb.length >= MAX_EXTRACTED_OUTPUT_CHARS) break
        }
        val result = sb.toString().trim()
        if (result == "[DOCX Document: $fileName]") {
            error("No readable text found in DOCX")
        }
        truncateOutput(result)
    }

    fun extractXlsx(input: InputStream, fileName: String): Result<String> = runCatching {
        val parts = readSelectedZipEntries(input) { name ->
            name == "xl/sharedStrings.xml" ||
                (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml"))
        }
        val sharedStrings = parts["xl/sharedStrings.xml"]
            ?.toString(Charsets.UTF_8)
            ?.let { parseSharedStrings(it) }
            .orEmpty()

        val sheetKeys = parts.keys
            .filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
            .sortedBy { extractTrailingNumber(it) }

        val sb = StringBuilder()
        sb.append("[XLSX Spreadsheet: ").append(fileName).append("]\n\n")
        for ((idx, key) in sheetKeys.withIndex()) {
            val xml = parts[key]?.toString(Charsets.UTF_8).orEmpty()
            val rows = parseWorksheetRows(xml, sharedStrings)
            if (rows.isNotEmpty()) {
                sb.append("--- Sheet ").append(idx + 1).append(" ---\n")
                for (row in rows) {
                    sb.append(row.joinToString(" | ")).append('\n')
                    if (sb.length >= MAX_EXTRACTED_OUTPUT_CHARS) break
                }
                sb.append('\n')
            }
            if (sb.length >= MAX_EXTRACTED_OUTPUT_CHARS) break
        }
        val result = sb.toString().trim()
        if (result == "[XLSX Spreadsheet: $fileName]") {
            error("No readable cells found in XLSX")
        }
        truncateOutput(result)
    }

    fun extractPptx(input: InputStream, fileName: String): Result<String> = runCatching {
        val parts = readSelectedZipEntries(input) { name ->
            name.startsWith("ppt/slides/slide") && name.endsWith(".xml")
        }
        val slideKeys = parts.keys.sortedBy { extractTrailingNumber(it) }
        val sb = StringBuilder()
        sb.append("[PPTX Presentation: ").append(fileName).append(" · ")
            .append(slideKeys.size).append(" slides]\n\n")
        for ((idx, key) in slideKeys.withIndex()) {
            val xml = parts[key]?.toString(Charsets.UTF_8).orEmpty()
            val slideText = extractDrawingTextRuns(xml)
            if (slideText.isNotBlank()) {
                sb.append("--- Slide ").append(idx + 1).append(" ---\n")
                sb.append(slideText).append("\n\n")
            }
            if (sb.length >= MAX_EXTRACTED_OUTPUT_CHARS) break
        }
        val result = sb.toString().trim()
        if (slideKeys.isEmpty() || result.endsWith("slides]")) {
            error("No readable slide text found in PPTX")
        }
        truncateOutput(result)
    }

    /**
     * Safely lists ZIP / APK archive contents and extracts readable text entries while guarding
     * against path traversal (`../`) and zip bombs (entry count & total uncompressed byte caps).
     */
    fun inspectArchiveSafely(input: InputStream, fileName: String, isApk: Boolean): Result<String> = runCatching {
        val entries = mutableListOf<String>()
        val textSnippets = mutableListOf<Pair<String, String>>()
        var totalEntries = 0
        var totalUncompressedRead = 0L
        var skippedUnsafe = 0
        var hitCap = false

        ZipInputStream(input).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                totalEntries++
                if (totalEntries > MAX_ARCHIVE_ENTRIES) {
                    hitCap = true
                    break
                }
                val rawName = entry.name.orEmpty()
                if (!isSafeZipEntryPath(rawName)) {
                    skippedUnsafe++
                    zis.closeEntry()
                    continue
                }
                val sizeInfo = if (entry.size >= 0) " (${formatFileSize(entry.size)})" else ""
                entries.add(if (entry.isDirectory) "$rawName/" else "$rawName$sizeInfo")

                if (!entry.isDirectory && textSnippets.size < MAX_TEXT_SNIPPETS_IN_ARCHIVE) {
                    val ext = rawName.substringAfterLast('.', "").lowercase(Locale.US)
                    val remainingBudget = (MAX_TOTAL_UNCOMPRESSED_BYTES - totalUncompressedRead).toInt()
                    if (ext in READABLE_ARCHIVE_TEXT_EXTENSIONS && remainingBudget > 256) {
                        val readCap = min(MAX_SINGLE_ENTRY_BYTES, remainingBudget)
                        val bytes = readBounded(zis, readCap + 1)
                        val truncated = bytes.size > readCap
                        val slice = if (truncated) bytes.copyOf(readCap) else bytes
                        totalUncompressedRead += slice.size
                        if (!AttachmentContentHelper.isLikelyBinary(slice)) {
                            val content = slice.toString(Charsets.UTF_8).trim()
                            if (content.isNotBlank()) {
                                val clipped = if (content.length > MAX_TEXT_SNIPPET_CHARS) {
                                    content.take(MAX_TEXT_SNIPPET_CHARS) + "\n[…truncated]"
                                } else {
                                    content
                                }
                                textSnippets.add(rawName to clipped)
                            }
                        }
                    }
                }
                zis.closeEntry()
            }
        }

        val kindLabel = if (isApk) "APK Package" else "ZIP Archive"
        val sb = StringBuilder()
        sb.append("[$kindLabel: ").append(fileName).append(" · ").append(entries.size).append(" entries")
        if (hitCap) sb.append(" (listing capped at $MAX_ARCHIVE_ENTRIES)")
        if (skippedUnsafe > 0) sb.append(" · skipped $skippedUnsafe unsafe path(s)")
        sb.append("]\n\n")

        sb.append("Files:\n")
        entries.take(120).forEach { sb.append("- ").append(it).append('\n') }
        if (entries.size > 120) {
            sb.append("… and ").append(entries.size - 120).append(" more entries.\n")
        }

        if (textSnippets.isNotEmpty()) {
            sb.append("\nReadable text excerpts:\n")
            for ((path, body) in textSnippets) {
                sb.append("\n--- ").append(path).append(" ---\n")
                sb.append(body).append('\n')
                if (sb.length >= MAX_EXTRACTED_OUTPUT_CHARS) break
            }
        }

        truncateOutput(sb.toString().trim())
    }

    private fun readSelectedZipEntries(
        input: InputStream,
        selector: (String) -> Boolean
    ): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        var totalEntries = 0
        var totalUncompressed = 0L

        ZipInputStream(input).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                totalEntries++
                if (totalEntries > MAX_ARCHIVE_ENTRIES) break
                val name = entry.name.orEmpty().replace('\\', '/')
                if (!entry.isDirectory && isSafeZipEntryPath(name) && selector(name)) {
                    val remaining = (MAX_TOTAL_UNCOMPRESSED_BYTES - totalUncompressed).toInt()
                    if (remaining <= 0) break
                    val cap = min(MAX_SINGLE_ENTRY_BYTES * 2, remaining)
                    val bytes = readBounded(zis, cap)
                    totalUncompressed += bytes.size
                    result[name] = bytes
                }
                zis.closeEntry()
            }
        }
        return result
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0
        while (total < maxBytes) {
            val read = input.read(buf, 0, min(buf.size, maxBytes - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    private val WORD_PARAGRAPH_REGEX = Regex("""<w:p\b[^>]*>([\s\S]*?)</w:p>""")
    private val WORD_TEXT_TOKEN_REGEX = Regex("""<w:t(?:\s[^>]*)?>([\s\S]*?)</w:t>|<w:tab\s*/>|<w:br\s*/>""")

    private fun extractWordXmlText(xml: String): String {
        val paragraphs = mutableListOf<String>()
        for (pMatch in WORD_PARAGRAPH_REGEX.findAll(xml)) {
            val pBody = pMatch.groupValues[1]
            val line = StringBuilder()
            for (token in WORD_TEXT_TOKEN_REGEX.findAll(pBody)) {
                val full = token.value
                when {
                    full.startsWith("<w:tab") -> line.append('\t')
                    full.startsWith("<w:br") -> line.append('\n')
                    else -> line.append(decodeXmlEntities(token.groupValues[1]))
                }
            }
            val cleaned = line.toString().trim()
            if (cleaned.isNotEmpty()) paragraphs.add(cleaned)
        }
        return paragraphs.joinToString("\n")
    }

    private val SI_REGEX = Regex("""<si\b[^>]*>([\s\S]*?)</si>""")
    private val T_TAG_REGEX = Regex("""<t(?:\s[^>]*)?>([\s\S]*?)</t>""")
    private val ROW_REGEX = Regex("""<row\b[^>]*>([\s\S]*?)</row>""")
    private val CELL_REGEX = Regex("""<c\b([^>]*)>([\s\S]*?)</c>""")
    private val V_TAG_REGEX = Regex("""<v>([\s\S]*?)</v>""")

    private fun parseSharedStrings(xml: String): List<String> {
        val list = mutableListOf<String>()
        for (si in SI_REGEX.findAll(xml)) {
            val combined = T_TAG_REGEX.findAll(si.groupValues[1])
                .joinToString("") { decodeXmlEntities(it.groupValues[1]) }
            list.add(combined)
        }
        return list
    }

    private fun parseWorksheetRows(xml: String, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        for (rowMatch in ROW_REGEX.findAll(xml)) {
            val cells = mutableListOf<String>()
            for (cellMatch in CELL_REGEX.findAll(rowMatch.groupValues[1])) {
                val attrs = cellMatch.groupValues[1]
                val body = cellMatch.groupValues[2]
                val isShared = attrs.contains("""t="s"""") || attrs.contains("t='s'")
                val isInline = attrs.contains("""t="inlineStr"""") || attrs.contains("t='inlineStr'")
                val value = when {
                    isInline -> T_TAG_REGEX.findAll(body)
                        .joinToString("") { decodeXmlEntities(it.groupValues[1]) }
                    isShared -> {
                        val idx = V_TAG_REGEX.find(body)?.groupValues?.getOrNull(1)?.trim()?.toIntOrNull()
                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                    }
                    else -> V_TAG_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { decodeXmlEntities(it) }.orEmpty()
                }.trim()
                if (value.isNotEmpty()) cells.add(value)
            }
            if (cells.isNotEmpty()) rows.add(cells)
        }
        return rows
    }

    private val DRAWING_P_REGEX = Regex("""<a:p\b[^>]*>([\s\S]*?)</a:p>""")
    private val DRAWING_T_REGEX = Regex("""<a:t(?:\s[^>]*)?>([\s\S]*?)</a:t>""")

    private fun extractDrawingTextRuns(xml: String): String {
        val lines = mutableListOf<String>()
        for (p in DRAWING_P_REGEX.findAll(xml)) {
            val line = DRAWING_T_REGEX.findAll(p.groupValues[1])
                .joinToString("") { decodeXmlEntities(it.groupValues[1]) }
                .trim()
            if (line.isNotEmpty()) lines.add(line)
        }
        return lines.joinToString("\n")
    }

    private fun extractTrailingNumber(path: String): Int {
        val digits = Regex("""(\d+)\.xml$""").find(path)?.groupValues?.getOrNull(1)
        return digits?.toIntOrNull() ?: Int.MAX_VALUE
    }

    private fun decodeXmlEntities(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&#10;", "\n")
        .replace("&#13;", "")
        .replace("&#9;", "\t")

    private fun truncateOutput(text: String): String =
        if (text.length <= MAX_EXTRACTED_OUTPUT_CHARS) text
        else text.take(MAX_EXTRACTED_OUTPUT_CHARS) + "\n\n[Truncated due to size limit]"
}
