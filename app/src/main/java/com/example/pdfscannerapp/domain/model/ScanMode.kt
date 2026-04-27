package com.example.pdfscannerapp.domain.model

/**
 * Represents different scan filter presets.
 * Each mode defines a set of image processing parameters.
 *
 * @param label         Display name shown in the UI
 * @param grayscale     Grayscale intensity  0f (color) → 1f (full B&W)
 * @param contrast      Contrast multiplier  1f = normal
 * @param brightness    Brightness offset    0f = no change  (range: -255..255)
 * @param saturation    Saturation scale     0f = gray, 1f = normal, >1 = vivid
 */
enum class ScanMode(
    val label: String,
    val grayscale: Float,
    val contrast: Float,
    val brightness: Float,
    val saturation: Float
) {
    ORIGINAL(
        label = "Original",
        grayscale = 0f,
        contrast = 1f,
        brightness = 0f,
        saturation = 1f
    ),
    CLEAN_SCAN(
        label = "Clean Scan",
        grayscale = 1f,
        contrast = 1.4f,
        brightness = 15f,
        saturation = 0f
    ),
    BLACK_AND_WHITE(
        label = "B & W",
        grayscale = 1f,
        contrast = 1.8f,
        brightness = 20f,
        saturation = 0f
    ),
    AGED_PAPER(
        label = "Aged Paper",
        grayscale = 0.3f,
        contrast = 1.2f,
        brightness = 10f,
        saturation = 0.5f
    ),
    VIVID(
        label = "Vivid",
        grayscale = 0f,
        contrast = 1.3f,
        brightness = 5f,
        saturation = 1.5f
    )
}
