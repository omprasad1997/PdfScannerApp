package com.example.pdfscannerapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ── Palette ───────────────────────────────────────────────────────────────────

private val primaryLight         = Color(0xFF1A56DB)
private val onPrimaryLight       = Color(0xFFFFFFFF)
private val primaryContainerLight = Color(0xFFD9E8FF)
private val secondaryLight       = Color(0xFF4B5563)
private val backgroundLight      = Color(0xFFF9FAFB)
private val surfaceLight         = Color(0xFFFFFFFF)
private val surfaceVariantLight  = Color(0xFFEDF2F7)
private val errorLight           = Color(0xFFDC2626)

private val primaryDark          = Color(0xFF93C5FD)
private val onPrimaryDark        = Color(0xFF1E3A5F)
private val primaryContainerDark = Color(0xFF1E40AF)
private val secondaryDark        = Color(0xFF9CA3AF)
private val backgroundDark       = Color(0xFF111827)
private val surfaceDark          = Color(0xFF1F2937)
private val surfaceVariantDark   = Color(0xFF374151)
private val errorDark            = Color(0xFFF87171)

private val LightColorScheme = lightColorScheme(
    primary            = primaryLight,
    onPrimary          = onPrimaryLight,
    primaryContainer   = primaryContainerLight,
    onPrimaryContainer = Color(0xFF1E3A5F),
    secondary          = secondaryLight,
    onSecondary        = Color(0xFFFFFFFF),
    background         = backgroundLight,
    onBackground       = Color(0xFF111827),
    surface            = surfaceLight,
    onSurface          = Color(0xFF111827),
    surfaceVariant     = surfaceVariantLight,
    onSurfaceVariant   = Color(0xFF374151),
    error              = errorLight,
    onError            = Color(0xFFFFFFFF),
    errorContainer     = Color(0xFFFEE2E2),
    onErrorContainer   = Color(0xFF7F1D1D),
    outline            = Color(0xFFD1D5DB)
)

private val DarkColorScheme = darkColorScheme(
    primary            = primaryDark,
    onPrimary          = onPrimaryDark,
    primaryContainer   = primaryContainerDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary          = secondaryDark,
    onSecondary        = Color(0xFF1F2937),
    background         = backgroundDark,
    onBackground       = Color(0xFFF9FAFB),
    surface            = surfaceDark,
    onSurface          = Color(0xFFF9FAFB),
    surfaceVariant     = surfaceVariantDark,
    onSurfaceVariant   = Color(0xFFD1D5DB),
    error              = errorDark,
    onError            = Color(0xFF7F1D1D),
    errorContainer     = Color(0xFF7F1D1D),
    onErrorContainer   = Color(0xFFFEE2E2),
    outline            = Color(0xFF4B5563)
)

// ── Theme entry-point ─────────────────────────────────────────────────────────

@Composable
fun PDFScannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkColorScheme
        else      -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography(),
        content     = content
    )
}
