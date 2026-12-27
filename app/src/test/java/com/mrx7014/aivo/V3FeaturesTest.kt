package com.mrx7014.aivo

import com.mrx7014.aivo.core.attachments.PdfTextExtractor
import com.mrx7014.aivo.core.backup.BackupCrypto
import com.mrx7014.aivo.core.markdown.MarkdownBlock
import com.mrx7014.aivo.core.markdown.MarkdownParser
import com.mrx7014.aivo.core.preferences.PromptTemplatesDefaults
import com.mrx7014.aivo.data.remote.LocalNetworkScanner
import com.mrx7014.aivo.ui.components.buildSandboxedHtml
import com.mrx7014.aivo.ui.components.isPreviewableCodeBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater

class V3FeaturesTest {

    @Test
    fun backupCrypto_encryptDecryptRoundTrip() {
        val secretJson = """{"version":1,"conversations":[{"title":"مرحبا Aivo"}]}"""
        val encrypted = BackupCrypto.encrypt(secretJson, "MyStrongPass#2026")
        assertTrue(encrypted.size > 40)
        // Starts with AIVO magic bytes
        assertEquals('A'.code.toByte(), encrypted[0])
        assertEquals('I'.code.toByte(), encrypted[1])
        assertEquals('V'.code.toByte(), encrypted[2])
        assertEquals('O'.code.toByte(), encrypted[3])

        val decrypted = BackupCrypto.decrypt(encrypted, "MyStrongPass#2026")
        assertEquals(secretJson, decrypted)

        // Random salt + IV guarantees distinct ciphertexts for identical plaintext
        val encrypted2 = BackupCrypto.encrypt(secretJson, "MyStrongPass#2026")
        assertNotEquals(encrypted.toList(), encrypted2.toList())
    }

    @Test(expected = Exception::class)
    fun backupCrypto_wrongPassphraseFailsGcmAuth() {
        val encrypted = BackupCrypto.encrypt("""{"hello":"world"}""", "correct-passphrase")
        BackupCrypto.decrypt(encrypted, "wrong-passphrase")
    }

    @Test(expected = Exception::class)
    fun backupCrypto_tamperedCiphertextFails() {
        val encrypted = BackupCrypto.encrypt("""{"hello":"world"}""", "correct-passphrase")
        encrypted[encrypted.lastIndex] = (encrypted[encrypted.lastIndex].toInt() xor 0xFF).toByte()
        BackupCrypto.decrypt(encrypted, "correct-passphrase")
    }

    @Test
    fun pdfTextExtractor_extractsUncompressedAndFlateStreams() {
        val rawContent = "BT /F1 12 Tf (Hello from Aivo PDF) Tj [(Local ) -10 (Extraction)] TJ ET"
        val plainPdf = "%PDF-1.4\n1 0 obj\n<< /Length ${rawContent.length} >>\nstream\n$rawContent\nendstream\nendobj\n%%EOF"
            .toByteArray(Charsets.ISO_8859_1)

        val extractedPlain = PdfTextExtractor.extractText(plainPdf)
        assertTrue(extractedPlain.contains("Hello from Aivo PDF"))
        assertTrue(extractedPlain.contains("Local Extraction"))

        // FlateDecode compressed stream
        val compressed = deflateBytes("BT (Compressed Stream Text 2026) Tj ET".toByteArray(Charsets.ISO_8859_1))
        val header = "%PDF-1.4\n1 0 obj\n<< /Filter /FlateDecode /Length ${compressed.size} >>\nstream\n"
            .toByteArray(Charsets.ISO_8859_1)
        val footer = "\nendstream\nendobj\n%%EOF".toByteArray(Charsets.ISO_8859_1)
        val flatePdf = ByteArrayOutputStream().apply {
            write(header)
            write(compressed)
            write(footer)
        }.toByteArray()

        val extractedFlate = PdfTextExtractor.extractText(flatePdf)
        assertTrue(extractedFlate.contains("Compressed Stream Text 2026"))
    }

    @Test
    fun pdfTextExtractor_decodesToUnicodeCmapArabic() {
        // Map glyph <0001> -> U+0645 ('م'), <0002> -> U+0631 ('ر'), <0003> -> U+062D ('ح')
        val cmap = """
            begincmap
            3 beginbfchar
            <0001> <0645>
            <0002> <0631>
            <0003> <062D>
            endbfchar
            endcmap
        """.trimIndent()
        val body = "BT <000100020003> Tj ET"
        val pdf = "%PDF-1.5\n1 0 obj\n<< /Length ${cmap.length} >>\nstream\n$cmap\nendstream\nendobj\n" +
            "2 0 obj\n<< /Length ${body.length} >>\nstream\n$body\nendstream\nendobj\n%%EOF"
        val extracted = PdfTextExtractor.extractText(pdf.toByteArray(Charsets.ISO_8859_1))
        assertTrue("Expected decoded Arabic glyphs, got: $extracted", extracted.contains("مرح"))
    }

    @Test
    fun localNetworkScanner_privateLanHostGuardAndParsers() {
        assertTrue(LocalNetworkScanner.isPrivateOrLoopbackHost("localhost"))
        assertTrue(LocalNetworkScanner.isPrivateOrLoopbackHost("127.0.0.1"))
        assertTrue(LocalNetworkScanner.isPrivateOrLoopbackHost("10.0.2.2"))
        assertTrue(LocalNetworkScanner.isPrivateOrLoopbackHost("192.168.1.42"))
        assertTrue(LocalNetworkScanner.isPrivateOrLoopbackHost("172.16.5.10"))
        assertTrue(LocalNetworkScanner.isPrivateOrLoopbackHost("172.31.255.1"))
        assertTrue(LocalNetworkScanner.isPrivateOrLoopbackHost("my-macbook.local"))

        assertFalse(LocalNetworkScanner.isPrivateOrLoopbackHost("example.com"))
        assertFalse(LocalNetworkScanner.isPrivateOrLoopbackHost("8.8.8.8"))
        assertFalse(LocalNetworkScanner.isPrivateOrLoopbackHost("172.32.0.1"))
        assertFalse(LocalNetworkScanner.isPrivateOrLoopbackHost("api.openai.com"))

        val ollamaTags = """{"models":[{"name":"llama3.3:8b"},{"name":"qwen2.5-coder:7b"}]}"""
        assertEquals(listOf("llama3.3:8b", "qwen2.5-coder:7b"), LocalNetworkScanner.parseOllamaTagModels(ollamaTags))

        val lmStudioModels = """{"data":[{"id":"qwen2.5-14b-instruct"},{"id":"deepseek-r1-distill"}]}"""
        assertEquals(listOf("qwen2.5-14b-instruct", "deepseek-r1-distill"), LocalNetworkScanner.parseOpenAiModelIds(lmStudioModels))
    }

    @Test
    fun markdownParser_parsesStandaloneImagesAndPreviewableCodeBlocks() {
        val md = """
            Here is your image:
            ![Sunset over Cairo](https://example.com/cairo.png)
            ```mermaid
            flowchart TD
              A[Start] --> B[End]
            ```
        """.trimIndent()

        val blocks = MarkdownParser.parse(md)
        assertEquals(3, blocks.size)
        assertTrue(blocks[0] is MarkdownBlock.Paragraph)
        val img = blocks[1] as MarkdownBlock.Image
        assertEquals("Sunset over Cairo", img.alt)
        assertEquals("https://example.com/cairo.png", img.url)

        val code = blocks[2] as MarkdownBlock.CodeBlock
        assertEquals("mermaid", code.language)
        assertTrue(isPreviewableCodeBlock(code.language, code.code))
        assertTrue(isPreviewableCodeBlock("html", "<h1>Hi</h1>"))
        assertTrue(isPreviewableCodeBlock("", "<svg width=\"10\"></svg>"))
        assertFalse(isPreviewableCodeBlock("kotlin", "fun main() {}"))

        val htmlDoc = buildSandboxedHtml("mermaid", code.code, darkMode = true)
        assertTrue(htmlDoc.contains("flowchart TD"))
        assertTrue(htmlDoc.contains("<svg"))
    }

    @Test
    fun promptTemplates_defaultsAndNormalization() {
        assertTrue(PromptTemplatesDefaults.DEFAULT_LIST.size >= 6)
        assertEquals("/email", PromptTemplatesDefaults.normalizeCommand("email"))
        assertEquals("/fix_bug", PromptTemplatesDefaults.normalizeCommand("  /Fix Bug "))
    }

    private fun deflateBytes(input: ByteArray): ByteArray {
        val deflater = Deflater()
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            out.write(buf, 0, n)
        }
        deflater.end()
        return out.toByteArray()
    }
}
