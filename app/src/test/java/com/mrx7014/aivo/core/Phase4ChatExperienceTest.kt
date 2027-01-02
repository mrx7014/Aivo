package com.mrx7014.aivo.core

import com.mrx7014.aivo.core.attachments.AttachmentContentHelper
import com.mrx7014.aivo.core.chat.ContinuationHelper
import com.mrx7014.aivo.core.export.CodeFileSaver
import com.mrx7014.aivo.core.markdown.CodeDiffEngine
import com.mrx7014.aivo.core.markdown.DiffLineKind
import com.mrx7014.aivo.domain.model.Persona
import com.mrx7014.aivo.domain.model.SystemPromptBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class Phase4ChatExperienceTest {

    @Test
    fun continuationHelperDetectsTruncatedReasons() {
        assertTrue(ContinuationHelper.isTruncatedFinishReason("length"))
        assertTrue(ContinuationHelper.isTruncatedFinishReason("MAX_TOKENS"))
        assertTrue(ContinuationHelper.isTruncatedFinishReason("max_output_tokens"))
        assertFalse(ContinuationHelper.isTruncatedFinishReason("stop"))
        assertFalse(ContinuationHelper.isTruncatedFinishReason(null))
    }

    @Test
    fun continuationHelperMergesWithoutRepeatingOverlappingSeam() {
        val existing = "Here is a function:\nfun greet(name: String) {\n    println(\"Hello"
        val repeatedAddition = "println(\"Hello, \$name!\")\n}"
        val merged = ContinuationHelper.mergeContinuation(existing, repeatedAddition)
        assertEquals("Here is a function:\nfun greet(name: String) {\n    println(\"Hello, \$name!\")\n}", merged)
    }

    @Test
    fun continuationHelperStripsIntroPreamble() {
        val existing = "Step 1: Prepare data.\nStep 2: Train"
        val addition = "Sure, continuing from where I left off: the model carefully."
        val merged = ContinuationHelper.mergeContinuation(existing, addition)
        assertFalse(merged.contains("Sure, continuing"))
        assertTrue(merged.endsWith("the model carefully."))
    }

    @Test
    fun dataSaverSpecCompressesMoreAggressivelyThanFullQuality() {
        val saver = AttachmentContentHelper.imageCompressionSpec(dataSaverEnabled = true)
        val full = AttachmentContentHelper.imageCompressionSpec(dataSaverEnabled = false)
        assertTrue(saver.maxDimension < full.maxDimension)
        assertTrue(saver.jpegQuality < full.jpegQuality)
    }

    @Test
    fun codeDiffEngineDetectsAddedRemovedAndContextLines() {
        val oldCode = "fun a() {\n    val x = 1\n    return x\n}"
        val newCode = "fun a() {\n    val x = 2\n    val y = 3\n    return x + y\n}"
        val diff = CodeDiffEngine.diff(oldCode, newCode)

        assertTrue(diff.hasChanges)
        assertEquals(3, diff.addedCount)
        assertEquals(2, diff.removedCount)
        assertEquals(DiffLineKind.CONTEXT, diff.lines.first().kind)
        assertEquals(1, diff.lines.first().oldLineNumber)
        assertEquals(1, diff.lines.first().newLineNumber)
        assertEquals(DiffLineKind.CONTEXT, diff.lines.last().kind)
    }

    @Test
    fun codeFileSaverSanitizesPathTraversalAndMapsExtensions() {
        assertEquals("kt", CodeFileSaver.extensionForLanguage("kotlin"))
        assertEquals("py", CodeFileSaver.extensionForLanguage("python"))
        assertEquals("sh", CodeFileSaver.extensionForLanguage("bash"))

        val safe = CodeFileSaver.sanitizeFileName("../../etc/passwd:evil*.kt", extension = "kt")
        assertFalse(safe.contains(".."))
        assertFalse(safe.contains('/'))
        assertFalse(safe.contains(':'))
        assertFalse(safe.contains('*'))
        assertTrue(safe.endsWith(".kt"))
    }

    @Test
    fun codeFileSaverExtractsBlocksAndBuildsValidZip() {
        val markdown = """
            ```kotlin
            // Main.kt
            fun main() = println("Hi")
            ```
            Some explanation.
            ```python
            print("Hello")
            ```
        """.trimIndent()

        val files = CodeFileSaver.extractCodeFiles(markdown)
        assertEquals(2, files.size)
        assertEquals("Main.kt", files[0].fileName)
        assertTrue(files[1].fileName.endsWith(".py"))

        val zipBytes = CodeFileSaver.buildZipBytes(files)
        val entries = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries.add(entry.name)
                entry = zis.nextEntry
            }
        }
        assertEquals(listOf("Main.kt", "code_2.py"), entries)
    }

    @Test
    fun folderSystemPromptTakesPrecedenceOverPersonaInSystemPromptBuilder() {
        val persona = Persona(
            id = "p1",
            name = "Coder",
            avatar = "💻",
            identity = "You are a Python tutor.",
            userInfo = "",
            abilities = "Be concise.",
            allowedTools = emptySet()
        )
        val prompt = SystemPromptBuilder.build(
            persona = persona,
            folderSystemPrompt = "Always answer in Kotlin for Android."
        )
        val folderIdx = prompt.indexOf("Folder instructions")
        val personaIdx = prompt.indexOf("Identity:")
        assertTrue(folderIdx >= 0)
        assertTrue(personaIdx > folderIdx)
        assertTrue(prompt.contains("Always answer in Kotlin for Android."))
    }
}
