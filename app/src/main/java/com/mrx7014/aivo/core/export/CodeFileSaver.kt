package com.mrx7014.aivo.core.export

import com.mrx7014.aivo.core.markdown.MarkdownBlock
import com.mrx7014.aivo.core.markdown.MarkdownParser
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExtractedCodeFile(
    val fileName: String,
    val language: String,
    val mimeType: String,
    val content: String
)

/**
 * Pure Kotlin helper for saving single code snippets with proper file extensions,
 * sanitizing filenames against path traversal/invalid chars, and packaging all code
 * blocks in a reply into a clean ZIP archive.
 */
object CodeFileSaver {

    private val EXTENSION_BY_LANGUAGE = mapOf(
        "kotlin" to "kt",
        "kt" to "kt",
        "kts" to "kts",
        "java" to "java",
        "python" to "py",
        "py" to "py",
        "javascript" to "js",
        "js" to "js",
        "jsx" to "jsx",
        "typescript" to "ts",
        "ts" to "ts",
        "tsx" to "tsx",
        "bash" to "sh",
        "sh" to "sh",
        "shell" to "sh",
        "zsh" to "sh",
        "powershell" to "ps1",
        "ps1" to "ps1",
        "json" to "json",
        "xml" to "xml",
        "html" to "html",
        "htm" to "html",
        "svg" to "svg",
        "css" to "css",
        "scss" to "scss",
        "c" to "c",
        "h" to "h",
        "cpp" to "cpp",
        "c++" to "cpp",
        "cc" to "cpp",
        "cxx" to "cpp",
        "hpp" to "hpp",
        "csharp" to "cs",
        "c#" to "cs",
        "cs" to "cs",
        "go" to "go",
        "golang" to "go",
        "rust" to "rs",
        "rs" to "rs",
        "swift" to "swift",
        "dart" to "dart",
        "ruby" to "rb",
        "rb" to "rb",
        "php" to "php",
        "sql" to "sql",
        "yaml" to "yaml",
        "yml" to "yml",
        "toml" to "toml",
        "ini" to "ini",
        "markdown" to "md",
        "md" to "md",
        "gradle" to "gradle",
        "groovy" to "groovy",
        "dockerfile" to "dockerfile",
        "docker" to "dockerfile",
        "makefile" to "mk",
        "csv" to "csv",
        "diff" to "diff",
        "patch" to "patch",
        "txt" to "txt",
        "text" to "txt"
    )

    private val FIRST_LINE_FILENAME_REGEX = Regex(
        """^\s*(?://|#|/\*|<!--|--)\s*(?:file(?:name)?\s*[:=]\s*)?([A-Za-z0-9._-]+\.[A-Za-z0-9]{1,10})\s*(?:\*/|-->)?\s*$"""
    )

    fun extensionForLanguage(language: String): String {
        val norm = language.trim().lowercase(Locale.ROOT)
        if (norm.isEmpty()) return "txt"
        return EXTENSION_BY_LANGUAGE[norm] ?: norm.filter { it.isLetterOrDigit() }.take(8).ifBlank { "txt" }
    }

    fun mimeTypeForExtension(extension: String): String = when (extension.lowercase(Locale.ROOT)) {
        "json" -> "application/json"
        "xml" -> "application/xml"
        "html", "htm" -> "text/html"
        "svg" -> "image/svg+xml"
        "css" -> "text/css"
        "md" -> "text/markdown"
        "csv" -> "text/csv"
        else -> "text/plain"
    }

    /**
     * Strictly sanitizes any candidate filename against path traversal (`..`, `/`, `\`),
     * control chars, and invalid filesystem symbols.
     */
    fun sanitizeFileName(
        rawName: String?,
        fallbackBase: String = "snippet",
        extension: String = "txt"
    ): String {
        val cleanExt = extension.trim().lowercase(Locale.ROOT)
            .filter { it.isLetterOrDigit() }
            .take(10)
            .ifBlank { "txt" }

        val candidate = rawName.orEmpty()
            .replace('\\', '/')
            .substringAfterLast('/')
            .replace("..", "")
            .filter { ch ->
                ch.code >= 0x20 && ch !in charArrayOf('/', '\\', ':', '*', '?', '"', '<', '>', '|', '\u0000')
            }
            .trim()
            .trim('.')
            .replace(Regex("\\s+"), "_")

        if (candidate.isBlank()) {
            val safeBase = fallbackBase.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "snippet" }
            return "$safeBase.$cleanExt"
        }

        val capped = if (candidate.length > 64) {
            val dot = candidate.lastIndexOf('.')
            if (dot in 1 until candidate.lastIndex) {
                val base = candidate.substring(0, dot).take(54)
                val ext = candidate.substring(dot + 1).take(9)
                "$base.$ext"
            } else {
                candidate.take(54)
            }
        } else {
            candidate
        }

        return if ('.' in capped && capped.substringAfterLast('.').isNotBlank()) {
            capped
        } else {
            "$capped.$cleanExt"
        }
    }

    fun suggestFileName(language: String, code: String, index: Int = 1): String {
        val ext = extensionForLanguage(language)
        val firstLine = code.lineSequence().firstOrNull().orEmpty()
        val hinted = FIRST_LINE_FILENAME_REGEX.matchEntire(firstLine)?.groupValues?.getOrNull(1)
        val fallbackBase = if (index <= 1) "code" else "code_$index"
        return sanitizeFileName(hinted, fallbackBase = fallbackBase, extension = ext)
    }

    fun extractCodeFiles(markdown: String): List<ExtractedCodeFile> {
        val codeBlocks = MarkdownParser.parse(markdown).filterIsInstance<MarkdownBlock.CodeBlock>()
            .filter { it.code.isNotBlank() }
        if (codeBlocks.isEmpty()) return emptyList()

        val usedNames = HashSet<String>()
        return codeBlocks.mapIndexed { idx, block ->
            val ext = extensionForLanguage(block.language)
            val baseSuggested = suggestFileName(block.language, block.code, index = idx + 1)
            val uniqueName = deduplicateFileName(baseSuggested, usedNames)
            usedNames.add(uniqueName.lowercase(Locale.ROOT))
            ExtractedCodeFile(
                fileName = uniqueName,
                language = block.language,
                mimeType = mimeTypeForExtension(ext),
                content = block.code
            )
        }
    }

    fun buildZipBytes(files: List<ExtractedCodeFile>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            val used = HashSet<String>()
            files.forEachIndexed { idx, file ->
                val sanitized = sanitizeFileName(file.fileName, fallbackBase = "code_${idx + 1}")
                val entryName = deduplicateFileName(sanitized, used)
                used.add(entryName.lowercase(Locale.ROOT))
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(file.content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun deduplicateFileName(candidate: String, usedLower: Set<String>): String {
        if (candidate.lowercase(Locale.ROOT) !in usedLower) return candidate
        val dot = candidate.lastIndexOf('.')
        val base = if (dot > 0) candidate.substring(0, dot) else candidate
        val ext = if (dot > 0) candidate.substring(dot) else ""
        var counter = 2
        while (true) {
            val attempt = "${base}_$counter$ext"
            if (attempt.lowercase(Locale.ROOT) !in usedLower) return attempt
            counter++
        }
    }
}
