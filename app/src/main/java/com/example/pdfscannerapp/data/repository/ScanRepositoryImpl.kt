package com.pdfscanner.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.example.pdfscannerapp.data.source.ImageFilterProcessor
import com.example.pdfscannerapp.data.source.PdfGenerator
import com.example.pdfscannerapp.domain.model.ScanMode
import com.example.pdfscannerapp.domain.model.ScannedPage
import com.example.pdfscannerapp.domain.repository.ScanRepository
import com.pdfscanner.domain.model.PdfExportResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScanRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val filterProcessor: ImageFilterProcessor,
    private val pdfGenerator: PdfGenerator
) : ScanRepository {

    // ── Load & auto-rotate bitmap from URI ───────────────────────────────────
    override suspend fun loadBitmapFromUri(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: error("Cannot open stream for $uri")

        val raw = BitmapFactory.decodeStream(inputStream)
            ?: error("Failed to decode bitmap from $uri")
        inputStream.close()

        // Read EXIF rotation
        val exifStream = context.contentResolver.openInputStream(uri) ?: return@withContext raw
        val exif = ExifInterface(exifStream)
        exifStream.close()

        val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
        return@withContext rotateBitmap(raw, orientation)
    }

    // ── Apply colour filter ──────────────────────────────────────────────────
    override suspend fun applyFilter(bitmap: Bitmap, mode: ScanMode): Bitmap =
        withContext(Dispatchers.Default) {
            filterProcessor.process(bitmap, mode)
        }

    // ── Export PDF ───────────────────────────────────────────────────────────
    override suspend fun exportToPdf(
        pages: List<ScannedPage>,
        fileName: String
    ): PdfExportResult = withContext(Dispatchers.IO) {
        runCatching {
            val uri = pdfGenerator.generate(pages, fileName)
            PdfExportResult.Success(uri = uri, pageCount = pages.size)
        }.getOrElse { PdfExportResult.Failure(it) }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private fun rotateBitmap(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90  -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else                                  -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
