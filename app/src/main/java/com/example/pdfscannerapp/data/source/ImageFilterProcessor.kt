package com.example.pdfscannerapp.data.source

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import com.example.pdfscannerapp.domain.model.ScanMode
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Applies [ScanMode] colour filters to bitmaps using Android's [ColorMatrix] API.
 * All operations run on the calling coroutine dispatcher (use IO).
 */
@Singleton
class ImageFilterProcessor @Inject constructor() {

    fun process(source: Bitmap, mode: ScanMode): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(buildColorMatrix(mode))
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }

    // ── Builds a composite ColorMatrix that combines greyscale + contrast + brightness + saturation
    private fun buildColorMatrix(mode: ScanMode): ColorMatrix {
        val result = ColorMatrix()

        // 1. Saturation (controls greyscale amount)
        val satMatrix = ColorMatrix()
        satMatrix.setSaturation(mode.saturation * (1f - mode.grayscale))
        result.postConcat(satMatrix)

        // 2. Full greyscale via luminance weights when grayscale == 1
        if (mode.grayscale > 0f) {
            val g = mode.grayscale
            val lumR = 0.2126f * g
            val lumG = 0.7152f * g
            val lumB = 0.0722f * g
            val colR = 1f - g
            val grayMatrix = ColorMatrix(
                floatArrayOf(
                    lumR + colR, lumG,        lumB,        0f, 0f,
                    lumR,        lumG + colR, lumB,        0f, 0f,
                    lumR,        lumG,        lumB + colR, 0f, 0f,
                    0f,          0f,          0f,          1f, 0f
                )
            )
            result.postConcat(grayMatrix)
        }

        // 3. Contrast — scale around mid-grey (128)
        val c = mode.contrast
        val contrastTranslate = (-(c - 1f) * 128f)
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                c,  0f, 0f, 0f, contrastTranslate,
                0f, c,  0f, 0f, contrastTranslate,
                0f, 0f, c,  0f, contrastTranslate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(contrastMatrix)

        // 4. Brightness — simple additive offset
        if (mode.brightness != 0f) {
            val b = mode.brightness
            val brightnessMatrix = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, b,
                    0f, 1f, 0f, 0f, b,
                    0f, 0f, 1f, 0f, b,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(brightnessMatrix)
        }

        // 5. Aged Paper: warm sepia tint overlay for AGED_PAPER mode
        if (mode == ScanMode.AGED_PAPER) {
            val sepiaMatrix = ColorMatrix(
                floatArrayOf(
                    0.393f, 0.769f, 0.189f, 0f, 0f,
                    0.349f, 0.686f, 0.168f, 0f, 0f,
                    0.272f, 0.534f, 0.131f, 0f, 0f,
                    0f,     0f,     0f,     1f, 0f
                )
            )
            // Blend 40% sepia over existing
            val blend = ColorMatrix()
            blend.set(sepiaMatrix)
            result.postConcat(blend)
        }

        return result
    }
}
