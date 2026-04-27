package com.example.pdfscannerapp.domain.model

import android.graphics.Bitmap
import android.net.Uri

/**
 * Domain model representing a single scanned page.
 *
 * @param id          Unique identifier for this page
 * @param uri         Original source URI (from gallery or camera)
 * @param originalBitmap The unmodified source bitmap
 * @param filteredBitmap Bitmap with the current scan filter applied (null = not processed yet)
 * @param scanMode    The scan mode currently applied to this page
 */
data class ScannedPage(
    val id: String,
    val uri: Uri,
    val originalBitmap: Bitmap,
    val filteredBitmap: Bitmap? = null,
    val scanMode: ScanMode = ScanMode.CLEAN_SCAN
)
