package com.example.pdfscannerapp.data.source

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.pdfscannerapp.domain.model.ScannedPage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Converts a list of [ScannedPage] bitmaps into a high-quality multi-page PDF.
 *
 * KEY QUALITY FIX:
 * Android's PdfDocument renders at 72 DPI by default (screen resolution).
 * To get sharp print-quality output we render the page canvas at 300 DPI
 * (the print standard), which is ~4× larger in each dimension.
 *
 * Strategy:
 *   - Page canvas size = A4 at 300 DPI  (2480 × 3508 px for portrait)
 *   - Draw the full-resolution bitmap onto this large canvas
 *   - PdfDocument internally stores it as a vector/raster at that resolution
 *   - Result: crisp, sharp PDF that looks good both on screen and printed
 */
@Singleton
class PdfGenerator @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        // 300 DPI — standard print quality
        private const val DPI = 300

        // A4 dimensions in inches
        private const val A4_WIDTH_INCH  = 8.27f
        private const val A4_HEIGHT_INCH = 11.69f

        // A4 at 300 DPI in pixels
        private val A4_WIDTH_PX  = (A4_WIDTH_INCH  * DPI).toInt()   // 2480
        private val A4_HEIGHT_PX = (A4_HEIGHT_INCH * DPI).toInt()   // 3508

        // Margin in pixels at 300 DPI (~0.4 inch margin on each side)
        private val MARGIN_PX = (0.4f * DPI).toInt()                // 120 px
    }

    /**
     * Generates a high-quality PDF from [pages] and saves it to the app cache.
     * @return [Uri] via FileProvider so it can be shared or opened by other apps.
     */
    fun generate(pages: List<ScannedPage>, fileName: String): Uri {
        val pdfDocument = PdfDocument()

        pages.forEachIndexed { index, page ->
            val bitmap = page.filteredBitmap ?: page.originalBitmap

            // Choose orientation based on bitmap aspect ratio
            val isLandscape = bitmap.width > bitmap.height
            val pageW = if (isLandscape) A4_HEIGHT_PX else A4_WIDTH_PX
            val pageH = if (isLandscape) A4_WIDTH_PX  else A4_HEIGHT_PX

            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
            val pdfPage  = pdfDocument.startPage(pageInfo)

            // Fill white background (transparent bitmaps look bad on PDF viewers)
            pdfPage.canvas.drawColor(android.graphics.Color.WHITE)

            // Draw bitmap centred with margin, maintaining aspect ratio
            drawBitmapFitCenter(pdfPage.canvas, bitmap, pageW, pageH)

            pdfDocument.finishPage(pdfPage)
        }

        // Save to cache/pdfs/
        val outputDir  = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outputFile = File(outputDir, "$fileName.pdf")

        FileOutputStream(outputFile).use { fos ->
            pdfDocument.writeTo(fos)
        }
        pdfDocument.close()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile
        )
    }

    /**
     * Draws [bitmap] onto [canvas] centred and scaled to fill the page
     * minus [MARGIN_PX] on each side, maintaining the original aspect ratio.
     */
    private fun drawBitmapFitCenter(
        canvas: Canvas,
        bitmap: Bitmap,
        pageW: Int,
        pageH: Int
    ) {
        val availableW = pageW - MARGIN_PX * 2
        val availableH = pageH - MARGIN_PX * 2

        val scale = minOf(
            availableW.toFloat() / bitmap.width,
            availableH.toFloat() / bitmap.height
        )

        val drawW = (bitmap.width  * scale).toInt()
        val drawH = (bitmap.height * scale).toInt()

        // Centre the image within the available area
        val left = MARGIN_PX + (availableW - drawW) / 2
        val top  = MARGIN_PX + (availableH - drawH) / 2

        val destRect = Rect(left, top, left + drawW, top + drawH)
        val paint    = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        canvas.drawBitmap(bitmap, null, destRect, paint)
    }
}