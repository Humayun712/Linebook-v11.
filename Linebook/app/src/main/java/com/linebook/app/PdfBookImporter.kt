package com.linebook.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

object PdfBookImporter {
    /** Uses embedded PDF text when available and on-device OCR for scanned/image pages. */
    fun importPdf(
        context: Context,
        pdfFile: File,
        title: String,
        onProgress: (page: Int, totalPages: Int) -> Unit
    ): Book {
        PDFBoxResourceLoader.init(context.applicationContext)

        val sentences = mutableListOf<BookLine>()
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        var descriptor: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null

        try {
            val document = PDDocument.load(pdfFile)
            try {
                val totalPages = document.numberOfPages
                descriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = runCatching { PdfRenderer(descriptor!!) }.getOrNull()

                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                    lineSeparator = "\n"
                    wordSeparator = " "
                }

                for (pageIndex in 0 until totalPages) {
                    stripper.startPage = pageIndex + 1
                    stripper.endPage = pageIndex + 1
                    val extractedText = stripper.getText(document)
                    val digitalSentences = splitIntoSentences(extractedText)
                    val usefulTextLength = extractedText.count(Char::isLetterOrDigit)

                    val pageSentences = if (usefulTextLength >= 12 || renderer == null) {
                        digitalSentences
                    } else {
                        val recognizedText = runCatching {
                            recognizePage(renderer!!, pageIndex, recognizer).joinToString(" ")
                        }.getOrDefault("")
                        val ocrSentences = splitIntoSentences(recognizedText)
                        if (ocrSentences.isNotEmpty()) ocrSentences else digitalSentences
                    }

                    pageSentences.forEach { sentence -> sentences += BookLine(sentence, pageIndex + 1) }
                    onProgress(pageIndex + 1, totalPages)
                }
            } finally {
                document.close()
            }
        } finally {
            runCatching { renderer?.close() }
            runCatching { descriptor?.close() }
            runCatching { recognizer.close() }
        }

        if (sentences.isEmpty()) {
            throw IllegalArgumentException(
                "No readable text was found. The PDF may be blank, protected, or use a script not supported by the built-in OCR model."
            )
        }

        return Book(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank { "Untitled book" },
            createdAt = System.currentTimeMillis(),
            lines = sentences
        )
    }

    /** A reader card is one sentence, normally ending at a full stop, question mark, or exclamation mark. */
    private fun splitIntoSentences(text: String): List<String> {
        val normalized = text
            .replace('\u00A0', ' ')
            .replace(Regex("[\\t ]+"), " ")
            .replace(Regex("\\s*\\n+\\s*"), " ")
            .trim()

        if (normalized.isBlank()) return emptyList()

        return normalized
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    private fun recognizePage(
        renderer: PdfRenderer,
        pageIndex: Int,
        recognizer: com.google.mlkit.vision.text.TextRecognizer
    ): List<String> {
        val page = renderer.openPage(pageIndex)
        val bitmap: Bitmap
        try {
            val scale = minOf(2.4f, 1800f / page.width.toFloat())
            val width = (page.width * scale).roundToInt().coerceAtLeast(1)
            val height = (page.height * scale).roundToInt().coerceAtLeast(1)
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        } finally {
            page.close()
        }

        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = Tasks.await(recognizer.process(image))
            result.textBlocks
                .flatMap { block -> block.lines }
                .map { it.text.replace(Regex("\\s+"), " ").trim() }
                .filter { it.isNotBlank() }
        } finally {
            bitmap.recycle()
        }
    }
}
