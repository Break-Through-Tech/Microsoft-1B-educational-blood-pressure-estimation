package com.example.myapplication.signal

import kotlin.math.min

/**
 * Extracts PPG signal intensity from camera frames.
 *
 * Expects RGBA_8888 image data where each pixel is 4 bytes: red, green, blue, alpha.
 * The green channel is used because hemoglobin absorbs green light strongly and
 * smartphone sensors have twice as many green photosites, giving the best SNR for PPG.
 *
 * No Android imports — pure Kotlin, JVM-testable.
 */
class CameraPpgExtractor(
    private val width: Int,
    private val height: Int,
    private val roiFraction: Double = 0.5, // center 50% of frame used as ROI
) {

    /**
     * Extract the average green channel intensity over the center ROI from an RGBA_8888 frame.
     *
     * @param rgba Flat byte array of length width * height * 4, ordered row-major.
     *             Each pixel: [alpha, red, green, blue].
     * @return Average green channel value (0-255) over the center ROI, or -1.0 if data is invalid.
     */
    fun extractGreenIntensity(rgba: ByteArray): Double {
        val expectedSize = width * height * 4
        if (rgba.size != expectedSize) {
            return -1.0
        }

        // Compute ROI bounds (center square of roiFraction * min(width, height))
        val roiSize = (min(width, height) * roiFraction).toInt().coerceAtLeast(1)
        val startX = (width - roiSize) / 2
        val startY = (height - roiSize) / 2
        val endX = startX + roiSize
        val endY = startY + roiSize

        var sum = 0L
        var count = 0

        for (y in startY until endY) {
            val rowOffset = y * width * 4
            for (x in startX until endX) {
                val pixelOffset = rowOffset + x * 4
                // Green is at offset +1 in [red, green, blue, alpha]
                val green = rgba[pixelOffset + 1].toInt() and 0xFF
                sum += green
                count++
            }
        }

        return if (count == 0) -1.0 else sum.toDouble() / count
    }

    /**
     * Convenience: extract a single Double sample from the frame.
     * Returns -1.0 if the frame is invalid.
     */
    fun extractSample(rgba: ByteArray): Double = extractGreenIntensity(rgba)
}
