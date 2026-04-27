package com.example.pdfscannerapp.presentation.scanner

import com.example.pdfscannerapp.domain.model.ScanMode
import com.example.pdfscannerapp.domain.model.ScannedPage


/**
 * Immutable snapshot of the Scanner screen's UI state.
 * The ViewModel exposes a StateFlow of this class; the Composable simply renders it.
 */
data class ScannerUiState(
    val pages: List<ScannedPage>          = emptyList(),
    val globalScanMode: ScanMode = ScanMode.CLEAN_SCAN,
    val isLoading: Boolean                = false,
    val isExporting: Boolean              = false,
    val exportSuccess: ExportSuccess?     = null,
    val errorMessage: String?             = null
) {
    val pageCount: Int get() = pages.size
    val canExport: Boolean get() = pages.isNotEmpty() && !isExporting

    data class ExportSuccess(val pageCount: Int, val uri: android.net.Uri)
}
