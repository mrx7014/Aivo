package com.mrx7014.aivo.core

import com.mrx7014.aivo.core.backup.AutoBackupFileRef
import com.mrx7014.aivo.core.backup.AutoBackupRetention
import com.mrx7014.aivo.core.backup.ChatGptExportImporter
import com.mrx7014.aivo.core.crash.CrashLogManager
import com.mrx7014.aivo.core.update.UpdateCheckResult
import com.mrx7014.aivo.core.update.UpdateChecker
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class Phase3ReliabilityDataTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun updateCheckerComparesSemverAndDailyIntervalCorrectly() {
        assertTrue(UpdateChecker.isNewerVersion("v3.2.0", "3.1.0"))
        assertTrue(UpdateChecker.isNewerVersion("4.0.0", "3.9.9"))
        assertTrue(UpdateChecker.isNewerVersion("v3.1.1", "3.1.0"))
        assertFalse(UpdateChecker.isNewerVersion("v3.1.0", "3.1.0"))
        assertFalse(UpdateChecker.isNewerVersion("v3.0.9", "3.1.0"))

        val now = 1_700_000_000_000L
        assertFalse(UpdateChecker.shouldRunAutomaticCheck(enabled = false, lastCheckedAtMs = 0L, nowMs = now))
        assertTrue(UpdateChecker.shouldRunAutomaticCheck(enabled = true, lastCheckedAtMs = 0L, nowMs = now))
        assertFalse(
            UpdateChecker.shouldRunAutomaticCheck(
                enabled = true,
                lastCheckedAtMs = now - (12L * 3600L * 1000L),
                nowMs = now
            )
        )
        assertTrue(
            UpdateChecker.shouldRunAutomaticCheck(
                enabled = true,
                lastCheckedAtMs = now - UpdateChecker.DAILY_INTERVAL_MS - 1L,
                nowMs = now
            )
        )
    }

    @Test
    fun updateCheckerParsesLatestReleaseApkDownloadUrl() {
        val checker = UpdateChecker(OkHttpClient(), json)
        val payload = """
            {
              "tag_name": "v3.2.0",
              "name": "Aivo 3.2.0",
              "body": "Fixes and offline OCR",
              "html_url": "https://github.com/mrx7014/Aivo/releases/tag/v3.2.0",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "aivo-3.2.0.apk",
                  "browser_download_url": "https://github.com/mrx7014/Aivo/releases/download/v3.2.0/aivo-3.2.0.apk"
                }
              ]
            }
        """.trimIndent()
        val res = checker.parseReleaseResponse(payload, "3.1.0")
        assertTrue(res is UpdateCheckResult.UpdateAvailable)
        val update = (res as UpdateCheckResult.UpdateAvailable).update
        assertEquals("v3.2.0", update.versionTag)
        assertEquals("https://github.com/mrx7014/Aivo/releases/download/v3.2.0/aivo-3.2.0.apk", update.downloadUrl)
    }

    @Test
    fun crashLogRedactsApiKeysAndTokensBeforePersisting() {
        val ex = IllegalStateException(
            "Request failed with Authorization: Bearer sk-or-v1-1234567890abcdef and key=AIzaSyA1234567890abcdefghijk and hf_abcdef123456789012345"
        )
        val report = CrashLogManager.formatRedactedCrashReport(
            threadName = "main",
            throwable = ex,
            appVersion = "3.1.0 (5)",
            androidRelease = "15 (API 35)",
            timestampMs = 1_700_000_000_000L
        )
        assertFalse(report.contains("sk-or-v1-1234567890abcdef"))
        assertFalse(report.contains("AIzaSyA1234567890abcdefghijk"))
        assertFalse(report.contains("hf_abcdef123456789012345"))
        assertTrue(report.contains("[REDACTED]"))
    }

    @Test
    fun autoBackupRetentionPrunesOnlyOldestManagedBackups() {
        val files = listOf(
            AutoBackupFileRef("d1", "aivo-auto-20270101-100000.aivo-backup", 1000L),
            AutoBackupFileRef("d2", "aivo-auto-20270108-100000.aivo-backup", 2000L),
            AutoBackupFileRef("d3", "aivo-auto-20270115-100000.aivo-backup", 3000L),
            AutoBackupFileRef("d4", "aivo-auto-20270122-100000.aivo-backup", 4000L),
            AutoBackupFileRef("d5", "notes.txt", 500L),
            AutoBackupFileRef("d6", "manual_backup.aivo-backup", 100L)
        )
        val toDelete = AutoBackupRetention.selectFilesToDelete(files, keepCount = 2)
        assertEquals(listOf("d2", "d1"), toDelete.map { it.documentId })
    }

    @Test
    fun chatGptImporterParsesTreeZipAndDetectsDuplicates() {
        val sampleJson = """
            [
              {
                "id": "conv-1",
                "title": "Kotlin Coroutines",
                "create_time": 1700000000.0,
                "update_time": 1700000100.0,
                "current_node": "n3",
                "mapping": {
                  "n1": { "id": "n1", "parent": null, "message": { "author": { "role": "system" }, "content": { "parts": [""] } } },
                  "n2": { "id": "n2", "parent": "n1", "message": { "author": { "role": "user" }, "create_time": 1700000010.0, "content": { "parts": ["Explain Flow vs StateFlow"] } } },
                  "n3": { "id": "n3", "parent": "n2", "message": { "author": { "role": "assistant" }, "create_time": 1700000020.0, "metadata": { "model_slug": "gpt-4o" }, "content": { "parts": ["Flow is cold; StateFlow is hot."] } } }
                }
              }
            ]
        """.trimIndent()

        // Package inside a real ZIP archive
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("export/conversations.json"))
            zos.write(sampleJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        val extracted = ChatGptExportImporter.extractConversationsJson(baos.toByteArray())
        val parsed = ChatGptExportImporter.parseConversationsJson(extracted, json)
        assertEquals(1, parsed.conversations.size)
        val conv = parsed.conversations.first()
        assertEquals("Kotlin Coroutines", conv.title)
        assertEquals(2, conv.messages.size)
        assertEquals("USER", conv.messages[0].role)
        assertEquals("ASSISTANT", conv.messages[1].role)
        assertEquals("gpt-4o", conv.messages[1].modelSlug)
        assertEquals(
            ChatGptExportImporter.computeSignature("Kotlin Coroutines", "Explain Flow vs StateFlow", 2),
            conv.signature
        )
    }

    @Test(expected = IOException::class)
    fun chatGptImporterBlocksZipPathTraversal() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("../evil/conversations.json"))
            zos.write("[]".toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        ChatGptExportImporter.extractConversationsJson(baos.toByteArray())
    }
}
