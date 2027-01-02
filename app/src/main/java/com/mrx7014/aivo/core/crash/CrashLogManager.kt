package com.mrx7014.aivo.core.crash

import android.content.Context
import android.os.Build
import com.mrx7014.aivo.BuildConfig
import com.mrx7014.aivo.core.crypto.SecretRedactor
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class CrashLogEntry(
    val id: String,
    val timestampMs: Long,
    val summary: String,
    val content: String
)

/**
 * Local crash log recorder that captures uncaught exceptions to private app storage,
 * redacting API keys, tokens, and passphrases before writing a single byte.
 */
object CrashLogManager {
    private const val DIR_NAME = "crash_logs"
    private const val MAX_LOGS = 20
    private val installed = AtomicBoolean(false)

    fun install(context: Context) {
        if (!installed.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                recordException(appContext, thread.name, throwable)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun recordException(
        context: Context,
        threadName: String,
        throwable: Throwable,
        nowMs: Long = System.currentTimeMillis()
    ): File? {
        return runCatching {
            val dir = crashDir(context).apply { mkdirs() }
            val content = formatRedactedCrashReport(
                threadName = threadName,
                throwable = throwable,
                appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                androidRelease = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                timestampMs = nowMs
            )
            val file = File(dir, "crash_${nowMs}.log")
            file.writeText(content)
            pruneOldLogs(dir)
            file
        }.getOrNull()
    }

    fun listLogs(context: Context): List<CrashLogEntry> {
        val dir = crashDir(context)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".log") }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
            .mapNotNull { file ->
                val text = runCatching { file.readText() }.getOrNull() ?: return@mapNotNull null
                val ts = file.name.removePrefix("crash_").removeSuffix(".log").toLongOrNull()
                    ?: file.lastModified()
                val summaryLine = text.lineSequence()
                    .firstOrNull { it.startsWith("Exception: ") }
                    ?.removePrefix("Exception: ")
                    ?.trim()
                    .orEmpty()
                    .ifBlank { file.name }
                CrashLogEntry(
                    id = file.name,
                    timestampMs = ts,
                    summary = summaryLine,
                    content = text
                )
            }
    }

    fun deleteLog(context: Context, id: String): Boolean {
        val safeName = File(id).name
        if (safeName != id || !safeName.endsWith(".log")) return false
        val target = File(crashDir(context), safeName)
        return target.exists() && target.delete()
    }

    fun clearAll(context: Context) {
        val dir = crashDir(context)
        if (!dir.exists()) return
        dir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    internal fun formatRedactedCrashReport(
        threadName: String,
        throwable: Throwable,
        appVersion: String,
        androidRelease: String,
        timestampMs: Long
    ): String {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val formattedDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(timestampMs))
        val raw = buildString {
            appendLine("=== Aivo Crash Log ===")
            appendLine("Time: $formattedDate")
            appendLine("Version: $appVersion")
            appendLine("Android: $androidRelease")
            appendLine("Thread: $threadName")
            appendLine("Exception: ${throwable.javaClass.name}: ${throwable.message.orEmpty()}")
            appendLine()
            append(sw.toString())
        }
        return SecretRedactor.redact(raw)
    }

    internal fun pruneOldLogs(dir: File, maxLogs: Int = MAX_LOGS) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".log") }
            .orEmpty()
            .sortedByDescending { it.name }
        if (files.size > maxLogs) {
            files.drop(maxLogs).forEach { runCatching { it.delete() } }
        }
    }

    private fun crashDir(context: Context): File = File(context.filesDir, DIR_NAME)
}
