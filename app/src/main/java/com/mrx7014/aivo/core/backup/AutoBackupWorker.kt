package com.mrx7014.aivo.core.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mrx7014.aivo.core.preferences.AppPreferences
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AutoBackupFileRef(
    val documentId: String,
    val displayName: String,
    val lastModifiedMs: Long
)

object AutoBackupRetention {
    const val FILE_PREFIX = "aivo-auto-"
    const val FILE_SUFFIX = ".aivo-backup"
    const val DEFAULT_RETENTION_COUNT = 4

    fun buildBackupFileName(timestampMs: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(timestampMs))
        return "$FILE_PREFIX$stamp$FILE_SUFFIX"
    }

    fun isManagedBackupFile(displayName: String): Boolean =
        displayName.startsWith(FILE_PREFIX) && displayName.endsWith(FILE_SUFFIX)

    /**
     * Selects the oldest managed auto-backup files to remove so at most [keepCount] remain.
     * Unrelated user files in the same folder are never touched.
     */
    fun selectFilesToDelete(
        files: List<AutoBackupFileRef>,
        keepCount: Int
    ): List<AutoBackupFileRef> {
        val safeKeep = keepCount.coerceIn(1, 50)
        val managed = files
            .filter { isManagedBackupFile(it.displayName) }
            .sortedWith(
                compareByDescending<AutoBackupFileRef> { it.lastModifiedMs }
                    .thenByDescending { it.displayName }
            )
        return if (managed.size <= safeKeep) emptyList() else managed.drop(safeKeep)
    }
}

object AutoBackupScheduler {
    private const val WORK_NAME = "aivo_weekly_auto_backup"

    fun syncSchedule(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiresStorageNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS)
            .setConstraints(constraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    suspend fun runImmediateBackup(
        context: Context,
        preferences: AppPreferences,
        backupManager: EncryptedBackupManager
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = preferences.settingsFlow.first()
            val folderUriRaw = settings.autoBackupFolderUri
                .takeIf { it.isNotBlank() }
                ?: error("No backup folder configured")
            val passphrase = preferences.getAutoBackupPassphrase()
                .takeIf { it.length >= 4 }
                ?: error("No backup passphrase configured")
            val treeUri = Uri.parse(folderUriRaw)
            val encryptedBytes = backupManager.exportEncrypted(passphrase).getOrThrow()

            val resolver = context.contentResolver
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val nowMs = System.currentTimeMillis()
            val fileName = AutoBackupRetention.buildBackupFileName(nowMs)
            val createdUri = DocumentsContract.createDocument(
                resolver,
                parentDocUri,
                "application/octet-stream",
                fileName
            ) ?: error("Could not create backup document in selected folder")

            resolver.openOutputStream(createdUri)?.use { out ->
                out.write(encryptedBytes)
                out.flush()
            } ?: error("Could not open backup output stream")

            pruneOldAutoBackups(context, treeUri, treeDocId, settings.autoBackupRetentionCount)
            preferences.setAutoBackupLastRunAt(nowMs)
            fileName
        }
    }

    private fun pruneOldAutoBackups(
        context: Context,
        treeUri: Uri,
        treeDocId: String,
        retentionCount: Int
    ) {
        runCatching {
            val resolver = context.contentResolver
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            val found = mutableListOf<AutoBackupFileRef>()
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else null
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    val modified = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                    if (!docId.isNullOrBlank() && !name.isNullOrBlank()) {
                        found += AutoBackupFileRef(docId, name, modified)
                    }
                }
            }
            val toDelete = AutoBackupRetention.selectFilesToDelete(found, retentionCount)
            toDelete.forEach { ref ->
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, ref.documentId)
                runCatching { DocumentsContract.deleteDocument(resolver, docUri) }
            }
        }
    }
}

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WorkerEntryPoint {
        fun preferences(): AppPreferences
        fun backupManager(): EncryptedBackupManager
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            WorkerEntryPoint::class.java
        )
        val prefs = entryPoint.preferences()
        val settings = prefs.settingsFlow.first()
        if (!settings.autoBackupEnabled) return Result.success()
        if (settings.autoBackupFolderUri.isBlank() || !settings.hasAutoBackupPassphrase) {
            return Result.success()
        }
        val outcome = AutoBackupScheduler.runImmediateBackup(
            context = applicationContext,
            preferences = prefs,
            backupManager = entryPoint.backupManager()
        )
        return if (outcome.isSuccess) Result.success() else Result.retry()
    }
}
