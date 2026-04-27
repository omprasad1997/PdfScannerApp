package com.example.pdfscannerapp.domain.repository

import android.graphics.Bitmap
import android.net.Uri
import com.example.pdfscannerapp.domain.model.ScanMode
import com.example.pdfscannerapp.domain.model.ScannedPage
import com.pdfscanner.domain.model.PdfExportResult

/**
 * Contract for all scan-related data operations.
 * The domain layer depends only on this interface; implementations live in :data.
 */
interface ScanRepository {

    /** Decode a [Uri] into a [Bitmap], respecting EXIF rotation. */
    suspend fun loadBitmapFromUri(uri: Uri): Bitmap

    /**
     * Apply the given [ScanMode] filter to [bitmap] and return the processed result.
     * Heavy processing; always called from IO dispatcher.
     */
    suspend fun applyFilter(bitmap: Bitmap, mode: ScanMode): Bitmap

    /**
     * Render all [pages] (using their [ScannedPage.filteredBitmap] or fallback to original)
     * into a single PDF file and return the output [Uri].
     */
    suspend fun exportToPdf(pages: List<ScannedPage>, fileName: String): PdfExportResult
}
