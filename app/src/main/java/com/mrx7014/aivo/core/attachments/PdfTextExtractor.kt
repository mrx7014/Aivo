package com.mrx7014.aivo.core.attachments

import java.io.ByteArrayOutputStream
import java.util.zip.Inflater

/**
 * Pure-Kotlin on-device PDF text extractor with zero external dependencies.
 *
 * Supports:
 * - Uncompressed and `/FlateDecode` zlib-compressed content streams
 * - `BT ... ET` text blocks with `Tj`, `TJ`, `'`, and `"` operators
 * - Literal strings `(...)` (with PDF escapes and octal sequences) and hex strings `<...>`
 * - UTF-16BE BOM strings and PDF `ToUnicode` CMaps (`beginbfchar` & `beginbfrange`) for Arabic & Unicode PDFs
 */
object PdfTextExtractor {

    const val MAX_EXTRACTED_CHARS = 120_000

    fun isPdf(bytes: ByteArray, mimeType: String = "", fileName: String = ""): Boolean {
        if (mimeType.equals("application/pdf", ignoreCase = true)) return true
        if (fileName.endsWith(".pdf", ignoreCase = true)) return true
        return bytes.size >= 5 &&
            bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[4] == '-'.code.toByte()
    }

    fun extractText(pdfBytes: ByteArray, maxChars: Int = MAX_EXTRACTED_CHARS): String {
        if (pdfBytes.size < 8) return ""
        val rawLatin = pdfBytes.toString(Charsets.ISO_8859_1)

        val streams = extractStreams(pdfBytes, rawLatin)
        val cmap = HashMap<Int, String>(256)
        val contentStreams = mutableListOf<String>()

        for (streamText in streams) {
            if (streamText.contains("beginbfchar") || streamText.contains("beginbfrange")) {
                parseToUnicodeCMap(streamText, cmap)
            } else if (streamText.contains("BT") && (streamText.contains("Tj") || streamText.contains("TJ"))) {
                contentStreams.add(streamText)
            }
        }

        // Also scan uncompressed raw PDF body if no FlateDecode content streams were found
        if (contentStreams.isEmpty() && rawLatin.contains("BT") && (rawLatin.contains("Tj") || rawLatin.contains("TJ"))) {
            contentStreams.add(rawLatin)
        }

        val out = StringBuilder()
        for (content in contentStreams) {
            if (out.length >= maxChars) break
            extractTextOperators(content, cmap, out, maxChars)
            if (out.isNotEmpty() && !out.endsWith("\n")) {
                out.append("\n")
            }
        }

        val cleaned = out.toString()
            .replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()

        return if (cleaned.length > maxChars) {
            cleaned.take(maxChars) + "\n\n[Truncated PDF text at ${maxChars / 1000}K chars]"
        } else {
            cleaned
        }
    }

    private fun extractStreams(pdfBytes: ByteArray, rawLatin: String): List<String> {
        val result = mutableListOf<String>()
        var searchFrom = 0
        while (searchFrom < rawLatin.length) {
            val streamIdx = rawLatin.indexOf("stream", searchFrom)
            if (streamIdx < 0) break
            val headerStart = (streamIdx - 512).coerceAtLeast(0)
            val dictWindow = rawLatin.substring(headerStart, streamIdx)

            // Skip keyword false positives like "endstream"
            if (streamIdx >= 3 && rawLatin.substring(streamIdx - 3, streamIdx) == "end") {
                searchFrom = streamIdx + 6
                continue
            }

            var dataStart = streamIdx + 6
            if (dataStart < pdfBytes.size && pdfBytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < pdfBytes.size && pdfBytes[dataStart] == '\n'.code.toByte()) dataStart++

            val endIdx = rawLatin.indexOf("endstream", dataStart)
            if (endIdx < 0) break

            var dataEnd = endIdx
            while (dataEnd > dataStart && (pdfBytes[dataEnd - 1] == '\n'.code.toByte() || pdfBytes[dataEnd - 1] == '\r'.code.toByte())) {
                dataEnd--
            }

            val isFlate = dictWindow.contains("/FlateDecode")
            val isImage = dictWindow.contains("/Subtype /Image") || dictWindow.contains("/Subtype/Image")
            if (!isImage && dataEnd > dataStart && (dataEnd - dataStart) <= 8 * 1024 * 1024) {
                val slice = pdfBytes.copyOfRange(dataStart, dataEnd)
                val decodedBytes = if (isFlate) inflateSafely(slice) else slice
                if (decodedBytes != null && decodedBytes.isNotEmpty()) {
                    result.add(decodedBytes.toString(Charsets.ISO_8859_1))
                }
            }
            searchFrom = endIdx + 9
        }
        return result
    }

    private fun inflateSafely(compressed: ByteArray): ByteArray? {
        return try {
            val inflater = Inflater()
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream(compressed.size * 2)
            val buf = ByteArray(4096)
            var guard = 0
            while (!inflater.finished() && guard < 4096) {
                val n = inflater.inflate(buf)
                if (n == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    out.write(buf, 0, n)
                }
                guard++
            }
            inflater.end()
            out.toByteArray().takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseToUnicodeCMap(cmapText: String, map: MutableMap<Int, String>) {
        // beginbfchar ... endbfchar: <srcHex> <dstUnicodeHex>
        val bfCharRegex = Regex("""<([0-9A-Fa-f]{2,4})>\s*<([0-9A-Fa-f]{2,16})>""")
        val bfCharBlock = Regex("""beginbfchar(.*?)endbfchar""", RegexOption.DOT_MATCHES_ALL)
        for (block in bfCharBlock.findAll(cmapText)) {
            for (m in bfCharRegex.findAll(block.groupValues[1])) {
                val src = m.groupValues[1].toIntOrNull(16) ?: continue
                val dst = decodeUtf16Hex(m.groupValues[2])
                if (dst.isNotEmpty()) map[src] = dst
            }
        }

        // beginbfrange ... endbfrange: <start> <end> <dstStart>
        val bfRangeRegex = Regex("""<([0-9A-Fa-f]{2,4})>\s*<([0-9A-Fa-f]{2,4})>\s*<([0-9A-Fa-f]{2,8})>""")
        val bfRangeBlock = Regex("""beginbfrange(.*?)endbfrange""", RegexOption.DOT_MATCHES_ALL)
        for (block in bfRangeBlock.findAll(cmapText)) {
            for (m in bfRangeRegex.findAll(block.groupValues[1])) {
                val start = m.groupValues[1].toIntOrNull(16) ?: continue
                val end = m.groupValues[2].toIntOrNull(16) ?: continue
                val dstStart = m.groupValues[3].toIntOrNull(16) ?: continue
                val count = (end - start).coerceIn(0, 512)
                for (offset in 0..count) {
                    val cp = dstStart + offset
                    if (Character.isValidCodePoint(cp)) {
                        map[start + offset] = String(Character.toChars(cp))
                    }
                }
            }
        }
    }

    private fun extractTextOperators(
        content: String,
        cmap: Map<Int, String>,
        out: StringBuilder,
        maxChars: Int
    ) {
        val btBlockRegex = Regex("""\bBT\b(.*?)\bET\b""", RegexOption.DOT_MATCHES_ALL)
        val opRegex = Regex("""(\((?:\\.|[^\\)])*\)|<[0-9A-Fa-f\s]+>|\[(?:\\.|[^\]])*\])\s*(Tj|TJ|'|")|\b(T\*|Td|TD)\b""")

        for (bt in btBlockRegex.findAll(content)) {
            if (out.length >= maxChars) break
            val block = bt.groupValues[1]
            for (m in opRegex.findAll(block)) {
                if (out.length >= maxChars) break
                val lineBreakOp = m.groupValues[3]
                if (lineBreakOp.isNotEmpty()) {
                    if (out.isNotEmpty() && !out.endsWith("\n") && !out.endsWith(" ")) {
                        out.append(if (lineBreakOp == "T*") "\n" else " ")
                    }
                    continue
                }
                val operand = m.groupValues[1]
                val op = m.groupValues[2]
                when (op) {
                    "Tj", "'", "\"" -> {
                        if (op == "'" || op == "\"") out.append('\n')
                        out.append(decodePdfToken(operand, cmap))
                    }
                    "TJ" -> {
                        decodeTjArray(operand, cmap, out)
                    }
                }
            }
            if (out.isNotEmpty() && !out.endsWith("\n")) {
                out.append('\n')
            }
        }
    }

    private fun decodeTjArray(arrayToken: String, cmap: Map<Int, String>, out: StringBuilder) {
        val inner = arrayToken.removePrefix("[").removeSuffix("]")
        val itemRegex = Regex("""\((?:\\.|[^\\)])*\)|<[0-9A-Fa-f\s]+>|-?\d+(?:\.\d+)?""")
        for (item in itemRegex.findAll(inner)) {
            val tok = item.value
            when {
                tok.startsWith("(") || tok.startsWith("<") -> out.append(decodePdfToken(tok, cmap))
                else -> {
                    val kern = tok.toDoubleOrNull() ?: 0.0
                    if (kern <= -140.0 && out.isNotEmpty() && !out.endsWith(" ") && !out.endsWith("\n")) {
                        out.append(' ')
                    }
                }
            }
        }
    }

    private fun decodePdfToken(token: String, cmap: Map<Int, String>): String {
        return when {
            token.startsWith("(") && token.endsWith(")") -> decodeLiteralString(token.substring(1, token.length - 1), cmap)
            token.startsWith("<") && token.endsWith(">") -> decodeHexString(token.substring(1, token.length - 1), cmap)
            else -> ""
        }
    }

    private fun decodeLiteralString(raw: String, cmap: Map<Int, String>): String {
        val bytes = ByteArrayOutputStream(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                i++
                when (val esc = raw[i]) {
                    'n' -> bytes.write('\n'.code)
                    'r' -> bytes.write('\r'.code)
                    't' -> bytes.write('\t'.code)
                    'b' -> bytes.write('\b'.code)
                    'f' -> bytes.write(0x0C)
                    '(', ')', '\\' -> bytes.write(esc.code)
                    '\r', '\n' -> {
                        if (esc == '\r' && i + 1 < raw.length && raw[i + 1] == '\n') i++
                    }
                    in '0'..'7' -> {
                        var oct = esc.digitToInt()
                        var digits = 1
                        while (digits < 3 && i + 1 < raw.length && raw[i + 1] in '0'..'7') {
                            i++
                            oct = oct * 8 + raw[i].digitToInt()
                            digits++
                        }
                        bytes.write(oct and 0xFF)
                    }
                    else -> bytes.write(esc.code)
                }
            } else {
                bytes.write(c.code and 0xFF)
            }
            i++
        }
        val data = bytes.toByteArray()
        if (data.size >= 2 && (data[0].toInt() and 0xFF) == 0xFE && (data[1].toInt() and 0xFF) == 0xFF) {
            return String(data, 2, data.size - 2, Charsets.UTF_16BE)
        }
        if (cmap.isNotEmpty()) {
            val mapped = StringBuilder()
            var anyMapped = false
            for (b in data) {
                val code = b.toInt() and 0xFF
                val hit = cmap[code]
                if (hit != null) {
                    mapped.append(hit)
                    anyMapped = true
                } else {
                    mapped.append(code.toChar())
                }
            }
            if (anyMapped) return mapped.toString()
        }
        return data.toString(Charsets.ISO_8859_1)
    }

    private fun decodeHexString(hexRaw: String, cmap: Map<Int, String>): String {
        val clean = hexRaw.replace(Regex("\\s+"), "")
        if (clean.isEmpty()) return ""
        val padded = if (clean.length % 2 == 1) "${clean}0" else clean
        if (padded.startsWith("FEFF", ignoreCase = true) && padded.length >= 8) {
            return decodeUtf16Hex(padded.substring(4))
        }
        if (cmap.isNotEmpty()) {
            // Try 2-byte CID glyphs first if length is even multiple of 4
            if (padded.length % 4 == 0) {
                val sb = StringBuilder()
                var hits = 0
                var i = 0
                while (i + 4 <= padded.length) {
                    val code = padded.substring(i, i + 4).toIntOrNull(16) ?: 0
                    val hit = cmap[code]
                    if (hit != null) {
                        sb.append(hit)
                        hits++
                    } else if (code in 32..126) {
                        sb.append(code.toChar())
                    }
                    i += 4
                }
                if (hits > 0) return sb.toString()
            }
            // Try 1-byte glyphs
            val sb = StringBuilder()
            var hits = 0
            var i = 0
            while (i + 2 <= padded.length) {
                val code = padded.substring(i, i + 2).toIntOrNull(16) ?: 0
                val hit = cmap[code]
                if (hit != null) {
                    sb.append(hit)
                    hits++
                } else if (code in 32..126) {
                    sb.append(code.toChar())
                }
                i += 2
            }
            if (hits > 0) return sb.toString()
        }
        return decodeUtf16Hex(padded)
    }

    private fun decodeUtf16Hex(hex: String): String {
        val clean = hex.replace(Regex("\\s+"), "")
        if (clean.length == 2) {
            val b = clean.toIntOrNull(16) ?: return ""
            return if (b in 9..126 || b >= 160) b.toChar().toString() else ""
        }
        val bytes = ByteArray(clean.length / 2) { idx ->
            clean.substring(idx * 2, idx * 2 + 2).toIntOrNull(16)?.toByte() ?: 0
        }
        return if (bytes.size >= 2 && bytes.size % 2 == 0) {
            String(bytes, Charsets.UTF_16BE).filter { it.code >= 9 }
        } else {
            bytes.toString(Charsets.ISO_8859_1)
        }
    }
}
