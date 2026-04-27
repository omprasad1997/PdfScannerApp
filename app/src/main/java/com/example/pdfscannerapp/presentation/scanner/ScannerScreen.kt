package com.example.pdfscannerapp.presentation.scanner

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pdfscannerapp.domain.model.ScanMode
import com.example.pdfscannerapp.presentation.components.DropZone
import com.example.pdfscannerapp.presentation.components.PageCard
import com.example.pdfscannerapp.presentation.components.ScanModeSelector
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.io.File

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showSourceDialog by remember { mutableStateOf(false) }

    // ── Permissions ───────────────────────────────────────────────────────────
    val cameraPermission = rememberPermissionState(
        android.Manifest.permission.CAMERA
    )
    val mediaPermission = rememberPermissionState(
        android.Manifest.permission.READ_MEDIA_IMAGES
    )

    // Flag: auto-launch camera once permission is granted
    var pendingCameraLaunch by remember { mutableStateOf(false) }

    // ── Camera URI — full-resolution output file ──────────────────────────────
    // We create the destination file BEFORE launching so the system camera app
    // writes the full-resolution JPEG directly into it (NOT a tiny thumbnail).
    var cameraOutputUri by remember { mutableStateOf<Uri?>(null) }

    fun createCameraOutputUri(): Uri {
        val photoFile = File(
            context.cacheDir,
            "cam_${System.currentTimeMillis()}.jpg"
        )
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        ).also { cameraOutputUri = it }
    }

    // ── Camera launcher — TakePicture writes full-res JPEG to the URI ─────────
    // KEY FIX: TakePicture() instead of TakePicturePreview().
    // TakePicturePreview returns a ~160x120 thumbnail — causes the blur.
    // TakePicture saves the full-resolution photo directly to our FileProvider URI.
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraOutputUri?.let { uri ->
                viewModel.onImagesSelected(listOf(uri))
            }
        }
    }

    // ── Gallery launcher ──────────────────────────────────────────────────────
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> -> viewModel.onImagesSelected(uris) }

    // ── Auto-launch camera after permission is granted ────────────────────────
    LaunchedEffect(cameraPermission.status.isGranted) {
        if (cameraPermission.status.isGranted && pendingCameraLaunch) {
            pendingCameraLaunch = false
            cameraLauncher.launch(createCameraOutputUri())
        }
    }

    // ── Snackbar ──────────────────────────────────────────────────────────────
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onErrorShown()
        }
    }

    LaunchedEffect(uiState.exportSuccess) {
        uiState.exportSuccess?.let { success ->
            val result = snackbarHostState.showSnackbar(
                message     = "PDF saved — ${success.pageCount} page${if (success.pageCount > 1) "s" else ""}",
                actionLabel = "Share",
                duration    = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, success.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share PDF"))
            }
            viewModel.onExportSuccessShown()
        }
    }

    // ── Scaffold ──────────────────────────────────────────────────────────────
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text       = "PDF Scanner",
                            style      = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.pageCount > 0) {
                            Text(
                                text  = "${uiState.pageCount} page${if (uiState.pageCount > 1) "s" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    AnimatedVisibility(visible = uiState.pageCount > 0) {
                        IconButton(onClick = { viewModel.onClearAll() }) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = "Clear all pages",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    IconButton(onClick = { showSourceDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add images")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = uiState.pageCount > 0,
                enter   = slideInVertically(initialOffsetY = { it }),
                exit    = slideOutVertically(targetOffsetY = { it })
            ) {
                ExportBottomBar(
                    isExporting = uiState.isExporting,
                    pageCount   = uiState.pageCount,
                    onExport    = { viewModel.onExportPdf() }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScanModeSection(
                selectedMode   = uiState.globalScanMode,
                onModeSelected = viewModel::onScanModeChanged,
                isLoading      = uiState.isLoading
            )

            if (uiState.pages.isEmpty()) {
                DropZone(
                    onAddImages = { showSourceDialog = true },
                    modifier    = Modifier.fillMaxWidth()
                )
            } else {
                PagesSection(
                    uiState   = uiState,
                    onDelete  = viewModel::onPageRemoved,
                    onReorder = viewModel::onPagesReordered,
                    onAddMore = { showSourceDialog = true }
                )
            }

            AnimatedVisibility(visible = uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(80.dp))
        }
    }

    // ── Source picker dialog ──────────────────────────────────────────────────
    if (showSourceDialog) {
        ImageSourceDialog(
            onGallery = {
                showSourceDialog = false
                if (mediaPermission.status.isGranted) {
                    galleryLauncher.launch("image/*")
                } else {
                    mediaPermission.launchPermissionRequest()
                }
            },
            onCamera = {
                showSourceDialog = false
                if (cameraPermission.status.isGranted) {
                    // Permission already granted → open camera immediately
                    cameraLauncher.launch(createCameraOutputUri())
                } else {
                    // Request permission; LaunchedEffect will auto-launch after grant
                    pendingCameraLaunch = true
                    cameraPermission.launchPermissionRequest()
                }
            },
            onDismiss = { showSourceDialog = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Sub-composables
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ScanModeSection(
    selectedMode: ScanMode,
    onModeSelected: (ScanMode) -> Unit,
    isLoading: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text  = "SCAN MODE",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ScanModeSelector(
            selectedMode   = selectedMode,
            onModeSelected = { if (!isLoading) onModeSelected(it) }
        )
    }
}

@Composable
private fun PagesSection(
    uiState: ScannerUiState,
    onDelete: (String) -> Unit,
    onReorder: (Int, Int) -> Unit,
    onAddMore: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text  = "PAGES",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding        = PaddingValues(end = 8.dp)
        ) {
            itemsIndexed(
                items = uiState.pages,
                key   = { _, page -> page.id }
            ) { index, page ->
                PageCard(
                    page       = page,
                    pageNumber = index + 1,
                    isDragging = false,
                    onDelete   = { onDelete(page.id) }
                )
            }
            item { AddMoreCard(onClick = onAddMore) }
        }
    }
}

@Composable
private fun AddMoreCard(onClick: () -> Unit) {
    OutlinedCard(
        onClick  = onClick,
        modifier = Modifier
            .width(100.dp)
            .height(196.dp)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector        = Icons.Default.Add,
                    contentDescription = "Add more",
                    tint               = MaterialTheme.colorScheme.primary,
                    modifier           = Modifier.size(28.dp)
                )
                Text(
                    text  = "Add",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ExportBottomBar(
    isExporting: Boolean,
    pageCount: Int,
    onExport: () -> Unit
) {
    Surface(
        tonalElevation  = 3.dp,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = "Ready to export",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text  = "$pageCount page${if (pageCount > 1) "s" else ""} · A4 PDF",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Button(
                onClick  = onExport,
                enabled  = !isExporting,
                modifier = Modifier.height(48.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier    = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color       = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector        = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        modifier           = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Export PDF")
                }
            }
        }
    }
}

@Composable
private fun ImageSourceDialog(
    onGallery: () -> Unit,
    onCamera:  () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title            = { Text("Add Images") },
        text             = { Text("Choose a source for your document pages.") },
        confirmButton    = { TextButton(onClick = onGallery) { Text("Gallery") } },
        dismissButton    = { TextButton(onClick = onCamera)  { Text("Camera") } }
    )
}