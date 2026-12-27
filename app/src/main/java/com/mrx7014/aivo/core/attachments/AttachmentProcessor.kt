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
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/**
 * Pure helper for reading and validating text file attachments without Android framework dependencies.
 */
object AttachmentContentHelper {
    const val MAX_TEXT_BYTES = 180_000
    const val MAX_IMAGE_DIMENSION = 1280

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
    suspend fun processImageUri(uri: Uri): Result<MessageAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val meta = queryMetadata(uri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: error("Cannot open image stream")

            val sampleSize = AttachmentContentHelper.calculateSampleSize(bounds.outWidth, bounds.outHeight)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Cannot decode image")

            val scaled = scaleDownIfNeeded(decoded, AttachmentContentHelper.MAX_IMAGE_DIMENSION)
            if (scaled !== decoded) decoded.recycle()

            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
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

    suspend fun processFileUri(uri: Uri): Result<MessageAttachment> = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri).orEmpty()
        if (mime.startsWith("image/", ignoreCase = true)) {
            return@withContext processImageUri(uri)
        }
        runCatching {
            val meta = queryMetadata(uri)
            val fileName = meta.first.ifBlank { "attachment.txt" }
            val isPdfHint = mime.equals("application/pdf", ignoreCase = true) ||
                fileName.endsWith(".pdf", ignoreCase = true)
            val maxReadBytes = if (isPdfHint) 12 * 1024 * 1024 else AttachmentContentHelper.MAX_TEXT_BYTES + 1

            val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0
                while (total < maxReadBytes) {
                    val read = stream.read(chunk, 0, minOf(chunk.size, maxReadBytes - total))
                    if (read <= 0) break
                    buffer.write(chunk, 0, read)
                    total += read
                }
                buffer.toByteArray()
            } ?: error("Cannot open file stream")

            if (PdfTextExtractor.isPdf(rawBytes, mime, fileName)) {
                val extractedText = PdfTextExtractor.extractText(rawBytes)
                if (extractedText.isNotBlank()) {
                    val pageCount = countPdfPages(uri)
                    val header = if (pageCount > 0) "[PDF Document: $fileName · $pageCount pages]\n\n" else "[PDF Document: $fileName]\n\n"
                    return@runCatching MessageAttachment(
                        id = UUID.randomUUID().toString(),
                        type = AttachmentType.FILE,
                        displayName = fileName,
                        mimeType = "application/pdf",
                        sizeBytes = if (meta.second > 0) meta.second else rawBytes.size.toLong(),
                        localPathOrUri = uri.toString(),
                        textContent = header + extractedText
                    )
                }
                // Scanned image-only PDF fallback: render page 1 via Android PdfRenderer for Vision models
                val renderedImage = renderFirstPdfPageAsImage(uri, fileName)
                if (renderedImage != null) {
                    return@runCatching renderedImage
                }
                error("PDF contains no extractable text")
            }

            val text = AttachmentContentHelper.decodeSafeUtf8Text(rawBytes).getOrThrow()
            MessageAttachment(
                id = UUID.randomUUID().toString(),
                type = AttachmentType.FILE,
                displayName = fileName,
                mimeType = mime.ifBlank { "text/plain" },
                sizeBytes = if (meta.second > 0) meta.second else rawBytes.size.toLong(),
                localPathOrUri = uri.toString(),
                textContent = text
            )
        }
    }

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
