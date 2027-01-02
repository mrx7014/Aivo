package com.mrx7014.aivo.core.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.googlecode.tesseract.android.TessBaseAPI
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/**
 * Pure text normalization helper for OCR outputs (Arabic + English).
 */
object OcrTextNormalizer {
    fun cleanOcrOutput(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lines()
            .map { it.trimEnd() }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }
}

/**
 * Fully on-device OCR engine backed by Tesseract 5 LSTM (`tesseract4android`) with bundled
 * official `tessdata_fast` Arabic (`ara.traineddata`) and English (`eng.traineddata`) models.
 *
 * - Runs 100% locally on [Dispatchers.Default] with zero network requests.
 * - Lazily extracts bundled `.traineddata` assets to `filesDir/tessdata/` once.
 * - Uses `TessBaseAPI.OEM_LSTM_ONLY` and `"ara+eng"` so both Arabic and English (including mixed
 *   Arabic/English screenshots and documents) are recognized offline.
 */
@Singleton
class OnDeviceOcrEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val OCR_LANGUAGES = "ara+eng"
        private const val ASSET_TESSDATA_DIR = "tessdata"
        private val REQUIRED_MODELS = listOf("ara.traineddata", "eng.traineddata")
        private const val MAX_OCR_IMAGE_DIM = 2048
    }

    suspend fun extractText(uri: Uri): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            val dataPath = ensureTessdataPrepared()
            val bitmap = decodeBitmapForOcr(uri)
                ?: throw IllegalStateException("OCR_DECODE_FAILED")

            val tess = TessBaseAPI()
            try {
                val ok = tess.init(dataPath.absolutePath, OCR_LANGUAGES, TessBaseAPI.OEM_LSTM_ONLY)
                if (!ok) {
                    throw IllegalStateException("OCR_INIT_FAILED")
                }
                tess.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                tess.setImage(bitmap)
                OcrTextNormalizer.cleanOcrOutput(tess.utF8Text)
            } finally {
                runCatching { tess.recycle() }
                runCatching { bitmap.recycle() }
            }
        }
    }

    private fun ensureTessdataPrepared(): File {
        val baseDir = File(context.filesDir, "ocr_root").apply { mkdirs() }
        val tessDir = File(baseDir, ASSET_TESSDATA_DIR).apply { mkdirs() }

        for (fileName in REQUIRED_MODELS) {
            val target = File(tessDir, fileName)
            if (!target.exists() || target.length() < 100_000L) {
                context.assets.open("$ASSET_TESSDATA_DIR/$fileName").use { input ->
                    target.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
        }
        return baseDir
    }

    private fun openUriStream(uri: Uri) =
        if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
            File(uri.path!!).takeIf { it.exists() }?.inputStream()
        } else {
            context.contentResolver.openInputStream(uri)
        }

    private fun decodeBitmapForOcr(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openUriStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        var longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / 2 >= MAX_OCR_IMAGE_DIM) {
            sample *= 2
            longest /= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = openUriStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        return if (decoded.config == Bitmap.Config.ARGB_8888) {
            decoded
        } else {
            val copy = decoded.copy(Bitmap.Config.ARGB_8888, false)
            decoded.recycle()
            copy
        }
    }
}
