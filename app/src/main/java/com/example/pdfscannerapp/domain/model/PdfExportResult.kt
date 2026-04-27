package com.pdfscanner.domain.model

import android.net.Uri

/** Sealed result type for PDF export operations. */
sealed class PdfExportResult {
    data class Success(val uri: Uri, val pageCount: Int) : PdfExportResult()
    data class Failure(val error: Throwable) : PdfExportResult()
}
