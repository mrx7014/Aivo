package com.mrx7014.aivo.core.attachments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DocumentExtractorsTest {

    private fun buildZip(entries: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            entries.forEach { (name, bytes) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun `extractDocx extracts Arabic and English paragraphs cleanly`() {
        val docXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:r><w:t>Hello Aivo &amp; Friends</w:t></w:r></w:p>
                <w:p><w:r><w:t>مرحباً بكم في مستند وورد</w:t></w:r></w:p>
              </w:body>
            </w:document>
        """.trimIndent()
        val zip = buildZip(mapOf("word/document.xml" to docXml.toByteArray(Charsets.UTF_8)))

        val res = DocumentExtractors.extractDocx(ByteArrayInputStream(zip), "notes.docx")
        assertTrue(res.isSuccess)
        val text = res.getOrThrow()
        assertTrue(text.contains("Hello Aivo & Friends"))
        assertTrue(text.contains("مرحباً بكم في مستند وورد"))
    }

    @Test
    fun `extractXlsx resolves shared strings and numeric cells`() {
        val sharedXml = """
            <sst><si><t>Model</t></si><si><t>Speed</t></si><si><t>Gemini</t></si></sst>
        """.trimIndent()
        val sheetXml = """
            <worksheet><sheetData>
              <row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c></row>
              <row r="2"><c r="A2" t="s"><v>2</v></c><c r="B2"><v>98.5</v></c></row>
            </sheetData></worksheet>
        """.trimIndent()
        val zip = buildZip(
            mapOf(
                "xl/sharedStrings.xml" to sharedXml.toByteArray(),
                "xl/worksheets/sheet1.xml" to sheetXml.toByteArray()
            )
        )

        val res = DocumentExtractors.extractXlsx(ByteArrayInputStream(zip), "bench.xlsx")
        assertTrue(res.isSuccess)
        val text = res.getOrThrow()
        assertTrue(text.contains("Model | Speed"))
        assertTrue(text.contains("Gemini | 98.5"))
    }

    @Test
    fun `extractPptx orders slides numerically and reads text runs`() {
        val slide1 = "<p:sld><a:p><a:r><a:t>Intro Slide</a:t></a:r></a:p></p:sld>"
        val slide2 = "<p:sld><a:p><a:r><a:t>Conclusion Slide</a:t></a:r></a:p></p:sld>"
        val zip = buildZip(
            mapOf(
                "ppt/slides/slide2.xml" to slide2.toByteArray(),
                "ppt/slides/slide1.xml" to slide1.toByteArray()
            )
        )

        val res = DocumentExtractors.extractPptx(ByteArrayInputStream(zip), "deck.pptx")
        assertTrue(res.isSuccess)
        val text = res.getOrThrow()
        assertTrue(text.indexOf("Intro Slide") < text.indexOf("Conclusion Slide"))
    }

    @Test
    fun `inspectArchiveSafely lists files, reads text snippets, and blocks path traversal`() {
        val zip = buildZip(
            mapOf(
                "README.md" to "# Hello Archive\nUseful info".toByteArray(),
                "../evil.txt" to "traversal".toByteArray(),
                "bin/app.so" to byteArrayOf(0x7F, 0x45, 0x4C, 0x46, 0x00, 0x01)
            )
        )

        val res = DocumentExtractors.inspectArchiveSafely(ByteArrayInputStream(zip), "bundle.zip", isApk = false)
        assertTrue(res.isSuccess)
        val text = res.getOrThrow()
        assertTrue(text.contains("README.md"))
        assertTrue(text.contains("Useful info"))
        assertTrue(text.contains("skipped 1 unsafe path"))
        assertFalse(text.contains("traversal"))
    }

    @Test
    fun `isSafeZipEntryPath rejects traversal and absolute paths`() {
        assertTrue(DocumentExtractors.isSafeZipEntryPath("src/main/App.kt"))
        assertFalse(DocumentExtractors.isSafeZipEntryPath("../secret.txt"))
        assertFalse(DocumentExtractors.isSafeZipEntryPath("foo/../../bar.txt"))
        assertFalse(DocumentExtractors.isSafeZipEntryPath("/etc/passwd"))
        assertEquals("2.0 KB", DocumentExtractors.formatFileSize(2048L))
    }
}
