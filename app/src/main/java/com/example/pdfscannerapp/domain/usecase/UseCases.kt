package com.example.pdfscannerapp.domain.usecase

import android.net.Uri
import com.example.pdfscannerapp.domain.model.ScanMode
import com.example.pdfscannerapp.domain.model.ScannedPage
import com.example.pdfscannerapp.domain.repository.ScanRepository
import com.pdfscanner.domain.model.PdfExportResult
import java.util.UUID
import javax.inject.Inject

// ─────────────────────────────────────────────
// Load a bitmap from a URI and wrap it in ScannedPage
// ─────────────────────────────────────────────
class LoadPageFromUriUseCase @Inject constructor(
    private val repository: ScanRepository
) {
    suspend operator fun invoke(uri: Uri, defaultMode: ScanMode): ScannedPage {
        val bitmap = repository.loadBitmapFromUri(uri)
        val filtered = repository.applyFilter(bitmap, defaultMode)
        return ScannedPage(
            id = UUID.randomUUID().toString(),
            uri = uri,
            originalBitmap = bitmap,
            filteredBitmap = filtered,
            scanMode = defaultMode
        )
    }
}

// ─────────────────────────────────────────────
// Apply (or re-apply) a filter to an existing page
// ─────────────────────────────────────────────
class ApplyFilterUseCase @Inject constructor(
    private val repository: ScanRepository
) {
    suspend operator fun invoke(page: ScannedPage, mode: ScanMode): ScannedPage {
        val filtered = repository.applyFilter(page.originalBitmap, mode)
        return page.copy(filteredBitmap = filtered, scanMode = mode)
    }
}

// ─────────────────────────────────────────────
// Remove a page from the list
// ─────────────────────────────────────────────
class RemovePageUseCase @Inject constructor() {
    operator fun invoke(pages: List<ScannedPage>, pageId: String): List<ScannedPage> =
        pages.filterNot { it.id == pageId }
}

// ─────────────────────────────────────────────
// Reorder pages via drag-and-drop (from/to index)
// ─────────────────────────────────────────────
class ReorderPagesUseCase @Inject constructor() {
    operator fun invoke(
        pages: List<ScannedPage>,
        fromIndex: Int,
        toIndex: Int
    ): List<ScannedPage> {
        if (fromIndex == toIndex) return pages
        val mutable = pages.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }
}

// ─────────────────────────────────────────────
// Export the page list to a PDF file
// ─────────────────────────────────────────────
class ExportToPdfUseCase @Inject constructor(
    private val repository: ScanRepository
) {
    suspend operator fun invoke(
        pages: List<ScannedPage>,
        fileName: String = "scanned_document"
    ): PdfExportResult = repository.exportToPdf(pages, fileName)
}
