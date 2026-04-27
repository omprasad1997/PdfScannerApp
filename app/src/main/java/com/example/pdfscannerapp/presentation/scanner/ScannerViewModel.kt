package com.example.pdfscannerapp.presentation.scanner

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pdfscannerapp.domain.model.ScanMode
import com.example.pdfscannerapp.domain.usecase.ApplyFilterUseCase
import com.example.pdfscannerapp.domain.usecase.ExportToPdfUseCase
import com.example.pdfscannerapp.domain.usecase.LoadPageFromUriUseCase
import com.example.pdfscannerapp.domain.usecase.RemovePageUseCase
import com.example.pdfscannerapp.domain.usecase.ReorderPagesUseCase
import com.pdfscanner.domain.model.PdfExportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val loadPageFromUri: LoadPageFromUriUseCase,
    private val applyFilter: ApplyFilterUseCase,
    private val removePage: RemovePageUseCase,
    private val reorderPages: ReorderPagesUseCase,
    private val exportToPdf: ExportToPdfUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    // ── Image picker ─────────────────────────────────────────────────────────

    /** Called when the user picks one or more images from the gallery / camera. */
    fun onImagesSelected(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val mode = _uiState.value.globalScanMode
                val newPages = uris.map { uri -> loadPageFromUri(uri, mode) }
                _uiState.update { state ->
                    state.copy(pages = state.pages + newPages, isLoading = false)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = "Failed to load image: ${e.message}")
                }
            }
        }
    }

    // ── Scan mode ────────────────────────────────────────────────────────────

    /** Changes the global scan mode and re-processes every page. */
    fun onScanModeChanged(mode: ScanMode) {
        viewModelScope.launch {
            _uiState.update { it.copy(globalScanMode = mode, isLoading = true) }
            try {
                val updated = _uiState.value.pages.map { page ->
                    applyFilter(page, mode)
                }
                _uiState.update { it.copy(pages = updated, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = "Filter error: ${e.message}")
                }
            }
        }
    }

    // ── Page management ──────────────────────────────────────────────────────

    fun onPageRemoved(pageId: String) {
        _uiState.update { state ->
            state.copy(pages = removePage(state.pages, pageId))
        }
    }

    fun onPagesReordered(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            state.copy(pages = reorderPages(state.pages, fromIndex, toIndex))
        }
    }

    fun onClearAll() {
        _uiState.update { ScannerUiState(globalScanMode = it.globalScanMode) }
    }

    // ── PDF export ───────────────────────────────────────────────────────────

    fun onExportPdf(fileName: String = "scanned_document") {
        if (!_uiState.value.canExport) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            when (val result = exportToPdf(_uiState.value.pages, fileName)) {
                is PdfExportResult.Success -> _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportSuccess = ScannerUiState.ExportSuccess(result.pageCount, result.uri)
                    )
                }
                is PdfExportResult.Failure -> _uiState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = "Export failed: ${result.error.message}"
                    )
                }
            }
        }
    }

    // ── One-shot event consumers ─────────────────────────────────────────────

    fun onErrorShown()         = _uiState.update { it.copy(errorMessage = null) }
    fun onExportSuccessShown() = _uiState.update { it.copy(exportSuccess = null) }
}
