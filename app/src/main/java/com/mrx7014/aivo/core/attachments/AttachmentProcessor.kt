package com.mrx7014.aivo.core.attachments

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.mrx7014.aivo.domain.model.AttachmentType
import com.mrx7014.aivo.domain.model.MessageAttachment
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

data class ImageCompressionSpec(
    val maxDimension: Int,
    val jpegQuality: Int
)

/**
 * Pure helper for reading and validating text file attachments without Android framework dependencies.
 */
object AttachmentContentHelper {
    const val MAX_TEXT_BYTES = 180_000
    const val MAX_IMAGE_DIMENSION = 1280
    const val DATA_SAVER_IMAGE_DIMENSION = 1024
    const val DATA_SAVER_JPEG_QUALITY = 68
    const val FULL_QUALITY_IMAGE_DIMENSION = 2048
    const val FULL_QUALITY_JPEG_QUALITY = 92
    const val MAX_FILE_SIZE_BYTES = 25L * 1024L * 1024L // 25 MB per file cap

    fun imageCompressionSpec(dataSaverEnabled: Boolean): ImageCompressionSpec =
        if (dataSaverEnabled) {
            ImageCompressionSpec(
                maxDimension = DATA_SAVER_IMAGE_DIMENSION,
                jpegQuality = DATA_SAVER_JPEG_QUALITY
            )
        } else {
            ImageCompressionSpec(
                maxDimension = FULL_QUALITY_IMAGE_DIMENSION,
                jpegQuality = FULL_QUALITY_JPEG_QUALITY
            )
        }

    fun isLikelyBinary(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        val sampleSize = minOf(bytes.size, 4096)
        var nonPrintable = 0
        for (i in 0 until sampleSize) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return true
            if (b < 0x09 || (b in 0x0E..0x1F)) {
                nonPrintable++
            }
        }
        return nonPrintable.toFloat() / sampleSize > 0.15f
    }

    fun decodeSafeUtf8Text(bytes: ByteArray, maxBytes: Int = MAX_TEXT_BYTES): Result<String> {
        if (isLikelyBinary(bytes)) {
            return Result.failure(IllegalArgumentException("BINARY_UNSUPPORTED"))
        }
        val truncated = bytes.size > maxBytes
        val slice = if (truncated) bytes.copyOf(maxBytes) else bytes
        val text = slice.toString(Charsets.UTF_8)
        val finalText = if (truncated) {
            "$text\n\n[Truncated at ${maxBytes / 1024} KB]"
        } else {
            text
        }
        return Result.success(finalText)
    }

    fun calculateSampleSize(width: Int, height: Int, maxDim: Int = MAX_IMAGE_DIMENSION): Int {
        var sample = 1
        var longest = max(width, height)
        while (longest / 2 >= maxDim) {
            sample *= 2
            longest /= 2
        }
        return sample
    }
}

@Singleton
class AttachmentProcessor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun processImageUri(
        uri: Uri,
        dataSaverEnabled: Boolean = true
    ): Result<MessageAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val meta = queryMetadata(uri)
            if (meta.second > AttachmentContentHelper.MAX_FILE_SIZE_BYTES) {
                throw IllegalArgumentException("FILE_TOO_LARGE")
            }

            val spec = AttachmentContentHelper.imageCompressionSpec(dataSaverEnabled)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: error("Cannot open image stream")

            val sampleSize = AttachmentContentHelper.calculateSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                maxDim = spec.maxDimension
            )
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Cannot decode image")

            val scaled = scaleDownIfNeeded(decoded, spec.maxDimension)
            if (scaled !== decoded) decoded.recycle()

            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, spec.jpegQuality, out)
            scaled.recycle()
            val jpegBytes = out.toByteArray()

            val id = UUID.randomUUID().toString()
            val attachmentsDir = File(context.filesDir, "attachments").apply { mkdirs() }
            val localFile = File(attachmentsDir, "$id.jpg")
            localFile.writeBytes(jpegBytes)

            val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
            MessageAttachment(
                id = id,
                type = AttachmentType.IMAGE,
                displayName = meta.first.ifBlank { "image_$id.jpg" },
                mimeType = "image/jpeg",
                sizeBytes = jpegBytes.size.toLong(),
                localPathOrUri = localFile.absolutePath,
                base64Data = b64
            )
        }
    }

    /**
     * Streams and processes ANY user-selected file:
     * - Images -> scaled JPEG vision attachment (honoring Data Saver compression toggle)
     * - PDF -> text extraction (+ page-1 vision fallback for scanned PDFs)
     * - DOCX / XLSX / PPTX -> structured Office text extraction
     * - ZIP / APK / JAR -> safe listing + readable text excerpts (zip-bomb & path-traversal guarded)
     * - Text & source code -> direct bounded UTF-8 read
     * - Audio, video, and other binaries -> metadata-only attachment with `isMetadataOnly = true`
     *   (never silently rejected; UI clearly tells the user the binary content will not be read).
     */
    suspend fun processFileUri(
        uri: Uri,
        dataSaverEnabled: Boolean = true
    ): Result<MessageAttachment> = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri).orEmpty()
        if (mime.startsWith("image/", ignoreCase = true)) {
            return@withContext processImageUri(uri, dataSaverEnabled)
        }
        runCatching {
            val meta = queryMetadata(uri)
            val fileName = meta.first.ifBlank { "attachment" }
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
            val declaredSize = meta.second

            if (declaredSize > AttachmentContentHelper.MAX_FILE_SIZE_BYTES) {
                throw IllegalArgumentException("FILE_TOO_LARGE")
            }

            // 1. Office Open XML (DOCX / XLSX / PPTX) — streamed directly without loading whole file to RAM
            if (isDocx(mime, ext)) {
                val extracted = context.contentResolver.openInputStream(uri)?.use { stream ->
                    DocumentExtractors.extractDocx(stream, fileName)
                }?.getOrNull()
                if (!extracted.isNullOrBlank()) {
                    return@runCatching MessageAttachment(
                        id = UUID.randomUUID().toString(),
                        type = AttachmentType.FILE,
                        displayName = fileName,
                        mimeType = mime.ifBlank { "application/vnd.openxmlformats-officedocument.wordprocessingml.document" },
                        sizeBytes = declaredSize.coerceAtLeast(extracted.length.toLong()),
                        localPathOrUri = uri.toString(),
                        textContent = extracted
                    )
                }
            }
            if (isXlsx(mime, ext)) {
                val extracted = context.contentResolver.openInputStream(uri)?.use { stream ->
                    DocumentExtractors.extractXlsx(stream, fileName)
                }?.getOrNull()
                if (!extracted.isNullOrBlank()) {
                    return@runCatching MessageAttachment(
                        id = UUID.randomUUID().toString(),
                        type = AttachmentType.FILE,
                        displayName = fileName,
                        mimeType = mime.ifBlank { "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" },
                        sizeBytes = declaredSize.coerceAtLeast(extracted.length.toLong()),
                        localPathOrUri = uri.toString(),
                        textContent = extracted
                    )
                }
            }
            if (isPptx(mime, ext)) {
                val extracted = context.contentResolver.openInputStream(uri)?.use { stream ->
                    DocumentExtractors.extractPptx(stream, fileName)
                }?.getOrNull()
                if (!extracted.isNullOrBlank()) {
                    return@runCatching MessageAttachment(
                        id = UUID.randomUUID().toString(),
                        type = AttachmentType.FILE,
                        displayName = fileName,
                        mimeType = mime.ifBlank { "application/vnd.openxmlformats-officedocument.presentationml.presentation" },
                        sizeBytes = declaredSize.coerceAtLeast(extracted.length.toLong()),
                        localPathOrUri = uri.toString(),
                        textContent = extracted
                    )
                }
            }

            // 2. ZIP / APK / JAR — streamed safely with zip-bomb and path-traversal guards
            if (isZipOrApk(mime, ext)) {
                val isApk = ext == "apk" || mime.equals("application/vnd.android.package-archive", ignoreCase = true)
                val summary = context.contentResolver.openInputStream(uri)?.use { stream ->
                    DocumentExtractors.inspectArchiveSafely(stream, fileName, isApk = isApk)
                }?.getOrNull()
                if (!summary.isNullOrBlank()) {
                    return@runCatching MessageAttachment(
                        id = UUID.randomUUID().toString(),
                        type = AttachmentType.FILE,
                        displayName = fileName,
                        mimeType = mime.ifBlank { if (isApk) "application/vnd.android.package-archive" else "application/zip" },
                        sizeBytes = declaredSize.coerceAtLeast(summary.length.toLong()),
                        localPathOrUri = uri.toString(),
                        textContent = summary
                    )
                }
            }

            // 3. PDF — existing extraction + scanned page-1 image fallback
            val isPdfHint = mime.equals("application/pdf", ignoreCase = true) || ext == "pdf"
            if (isPdfHint) {
                val rawBytes = readStreamBounded(uri, 12 * 1024 * 1024)
                if (PdfTextExtractor.isPdf(rawBytes, mime, fileName)) {
                    val extractedText = PdfTextExtractor.extractText(rawBytes)
                    if (extractedText.isNotBlank()) {
                        val pageCount = countPdfPages(uri)
                        val header = if (pageCount > 0) {
                            "[PDF Document: $fileName · $pageCount pages]\n\n"
                        } else {
                            "[PDF Document: $fileName]\n\n"
                        }
                        return@runCatching MessageAttachment(
                            id = UUID.randomUUID().toString(),
                            type = AttachmentType.FILE,
                            displayName = fileName,
                            mimeType = "application/pdf",
                            sizeBytes = if (declaredSize > 0) declaredSize else rawBytes.size.toLong(),
                            localPathOrUri = uri.toString(),
                            textContent = header + extractedText
                        )
                    }
                    val renderedImage = renderFirstPdfPageAsImage(uri, fileName)
                    if (renderedImage != null) {
                        return@runCatching renderedImage
                    }
                    return@runCatching buildMetadataOnlyAttachment(
                        uri = uri,
                        fileName = fileName,
                        mimeType = "application/pdf",
                        sizeBytes = if (declaredSize > 0) declaredSize else rawBytes.size.toLong()
                    )
                }
            }

            // 4. Audio / Video — attach cleanly as metadata-only (since OpenAI-compatible text/vision
            //    endpoints do not universally ingest raw video/audio bytes)
            if (mime.startsWith("audio/", ignoreCase = true) || mime.startsWith("video/", ignoreCase = true)) {
                return@runCatching buildMetadataOnlyAttachment(
                    uri = uri,
                    fileName = fileName,
                    mimeType = mime,
                    sizeBytes = declaredSize
                )
            }

            // 5. Try bounded streaming text/code read; if binary, return honest metadata-only attachment
            val rawSample = readStreamBounded(uri, AttachmentContentHelper.MAX_TEXT_BYTES + 1)
            val effectiveSize = if (declaredSize > 0) declaredSize else rawSample.size.toLong()
            val decodedText = AttachmentContentHelper.decodeSafeUtf8Text(rawSample)
            if (decodedText.isSuccess) {
                return@runCatching MessageAttachment(
                    id = UUID.randomUUID().toString(),
                    type = AttachmentType.FILE,
                    displayName = fileName,
                    mimeType = mime.ifBlank { "text/plain" },
                    sizeBytes = effectiveSize,
                    localPathOrUri = uri.toString(),
                    textContent = decodedText.getOrThrow(),
                    isMetadataOnly = false
                )
            }

            buildMetadataOnlyAttachment(
                uri = uri,
                fileName = fileName,
                mimeType = mime.ifBlank { "application/octet-stream" },
                sizeBytes = effectiveSize
            )
        }
    }

    private fun buildMetadataOnlyAttachment(
        uri: Uri,
        fileName: String,
        mimeType: String,
        sizeBytes: Long
    ): MessageAttachment {
        val formattedSize = DocumentExtractors.formatFileSize(sizeBytes)
        val note = buildString {
            appendLine("[Attached file — metadata only; binary content was NOT read by Aivo]")
            appendLine("File name: $fileName")
            appendLine("MIME type: $mimeType")
            append("Size: $formattedSize")
        }
        return MessageAttachment(
            id = UUID.randomUUID().toString(),
            type = AttachmentType.FILE,
            displayName = fileName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            localPathOrUri = uri.toString(),
            textContent = note,
            isMetadataOnly = true
        )
    }

    private fun readStreamBounded(uri: Uri, maxBytes: Int): ByteArray =
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0
            while (total < maxBytes) {
                val read = stream.read(chunk, 0, minOf(chunk.size, maxBytes - total))
                if (read <= 0) break
                buffer.write(chunk, 0, read)
                total += read
            }
            buffer.toByteArray()
        } ?: error("Cannot open file stream")

    private fun isDocx(mime: String, ext: String): Boolean =
        ext == "docx" || mime.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document", ignoreCase = true)

    private fun isXlsx(mime: String, ext: String): Boolean =
        ext == "xlsx" || mime.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ignoreCase = true)

    private fun isPptx(mime: String, ext: String): Boolean =
        ext == "pptx" || mime.equals("application/vnd.openxmlformats-officedocument.presentationml.presentation", ignoreCase = true)

    private fun isZipOrApk(mime: String, ext: String): Boolean =
        ext in setOf("zip", "apk", "jar") ||
            mime.equals("application/zip", ignoreCase = true) ||
            mime.equals("application/x-zip-compressed", ignoreCase = true) ||
            mime.equals("application/vnd.android.package-archive", ignoreCase = true)

    private fun countPdfPages(uri: Uri): Int = runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            android.graphics.pdf.PdfRenderer(pfd).use { renderer -> renderer.pageCount }
        } ?: 0
    }.getOrDefault(0)

    private fun renderFirstPdfPageAsImage(uri: Uri, fileName: String): MessageAttachment? = runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            android.graphics.pdf.PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount <= 0) return@runCatching null
                renderer.openPage(0).use { page ->
                    val scale = (AttachmentContentHelper.MAX_IMAGE_DIMENSION.toFloat() /
                        max(page.width, page.height).coerceAtLeast(1)).coerceIn(0.5f, 2.0f)
                    val w = (page.width * scale).toInt().coerceAtLeast(1)
                    val h = (page.height * scale).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bmp)
                    canvas.drawColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    val out = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    bmp.recycle()
                    val jpegBytes = out.toByteArray()

                    val id = UUID.randomUUID().toString()
                    val attachmentsDir = File(context.filesDir, "attachments").apply { mkdirs() }
                    val localFile = File(attachmentsDir, "$id.jpg")
                    localFile.writeBytes(jpegBytes)
                    val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

                    MessageAttachment(
                        id = id,
                        type = AttachmentType.IMAGE,
                        displayName = "${fileName.removeSuffix(".pdf")}_p1.jpg",
                        mimeType = "image/jpeg",
                        sizeBytes = jpegBytes.size.toLong(),
                        localPathOrUri = localFile.absolutePath,
                        base64Data = b64
                    )
                }
            }
        }
    }.getOrNull()

    private fun queryMetadata(uri: Uri): Pair<String, Long> {
        var name = ""
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) name = cursor.getString(nameIdx).orEmpty()
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                    }
                }
        }
        return name to size
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
