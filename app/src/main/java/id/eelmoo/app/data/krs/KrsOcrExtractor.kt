package id.eelmoo.app.data.krs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class KrsExtractException(message: String) : Exception(message) {
    data object TooManyPages : KrsExtractException("KRS lebih dari 5 halaman")
    data object Unreadable : KrsExtractException("Berkas KRS tidak dapat dibaca")
}

interface KrsOcrExtractor {
    suspend fun extractText(uri: Uri): String
}

class AndroidKrsOcrExtractor(context: Context) : KrsOcrExtractor {
    private val appContext = context.applicationContext

    override suspend fun extractText(uri: Uri): String = withContext(Dispatchers.IO) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            if (isPdf(uri)) extractPdf(uri, recognizer) else extractImage(uri, recognizer)
        } catch (e: KrsExtractException) {
            throw e
        } catch (e: Exception) {
            throw KrsExtractException.Unreadable
        } finally {
            recognizer.close()
        }
    }

    private fun isPdf(uri: Uri): Boolean {
        val type = runCatching { appContext.contentResolver.getType(uri) }.getOrNull()
        if (type == "application/pdf") return true
        val name = runCatching { uri.lastPathSegment }.getOrNull().orEmpty().lowercase()
        return name.endsWith(".pdf")
    }

    private fun extractImage(uri: Uri, recognizer: com.google.mlkit.vision.text.TextRecognizer): String {
        val bitmap = appContext.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        } ?: throw KrsExtractException.Unreadable
        try {
            val scaled = downscale(bitmap)
            try {
                return recognize(scaled, recognizer)
            } finally {
                if (scaled !== bitmap) scaled.recycle()
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun extractPdf(
        uri: Uri,
        recognizer: com.google.mlkit.vision.text.TextRecognizer,
    ): String {
        val descriptor: ParcelFileDescriptor = appContext.contentResolver.openFileDescriptor(uri, "r")
            ?: throw KrsExtractException.Unreadable
        return descriptor.use { pfd ->
            val renderer = runCatching { PdfRenderer(pfd) }.getOrNull()
                ?: throw KrsExtractException.Unreadable
            renderer.use { pdf ->
                if (pdf.pageCount > MAX_PAGES) throw KrsExtractException.TooManyPages
                if (pdf.pageCount == 0) throw KrsExtractException.Unreadable
                val pages = mutableListOf<String>()
                for (index in 0 until pdf.pageCount) {
                    pdf.openPage(index).use { page ->
                        val scale = 2
                        val width = (page.width * scale).coerceAtLeast(1)
                        val height = (page.height * scale).coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        try {
                            bitmap.eraseColor(android.graphics.Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val text = recognize(bitmap, recognizer)
                            if (text.isNotBlank()) pages += text
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
                pages.joinToString("\n")
            }
        }
    }

    private fun recognize(bitmap: Bitmap, recognizer: com.google.mlkit.vision.text.TextRecognizer): String {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = Tasks.await(recognizer.process(image))
        return result.text
    }

    private fun downscale(source: Bitmap): Bitmap {
        val max = maxOf(source.width, source.height)
        if (max <= MAX_IMAGE_DIMENSION) return source
        val scale = MAX_IMAGE_DIMENSION.toFloat() / max.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    }

    private companion object {
        const val MAX_PAGES = 5
        const val MAX_IMAGE_DIMENSION = 2048
    }
}
