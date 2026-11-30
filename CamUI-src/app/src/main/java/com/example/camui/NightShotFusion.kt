package com.example.camui

/**
 * Pixel policy for Night Shot's running temporal average.
 *
 * This is a pure extraction of the NIGHT_AVERAGE branch that was previously
 * embedded in NightShotProcessor. It intentionally does not share or alter
 * any LunaDream model blend function.
 */
internal object NightShotFusion {
    fun blendPixel(referenceColor: Int, nextColor: Int, frameIndex: Int): Int {
        require(frameIndex >= 1) { "Night Shot frameIndex must start at 1" }

        val ar = (referenceColor ushr 16) and 0xFF
        val ag = (referenceColor ushr 8) and 0xFF
        val ab = referenceColor and 0xFF
        val br = (nextColor ushr 16) and 0xFF
        val bg = (nextColor ushr 8) and 0xFF
        val bb = nextColor and 0xFF

        val oldLuma = luma(ar, ag, ab)
        val newLuma = luma(br, bg, bb)
        val lumaDelta = kotlin.math.abs(oldLuma - newLuma)
        val colorDelta = maxOf(
            kotlin.math.abs(ar - br),
            maxOf(kotlin.math.abs(ag - bg), kotlin.math.abs(ab - bb))
        )
        val threshold = (22 + (oldLuma + newLuma) / 36).coerceIn(22, 34)

        return when {
            lumaDelta <= threshold && colorDelta <= threshold * 2 -> {
                val divisor = frameIndex + 1
                packRgb(
                    (ar * frameIndex + br) / divisor,
                    (ag * frameIndex + bg) / divisor,
                    (ab * frameIndex + bb) / divisor
                )
            }
            lumaDelta <= threshold * 2 && colorDelta <= threshold * 3 -> {
                packRgb(
                    (ar * 7 + br) / 8,
                    (ag * 7 + bg) / 8,
                    (ab * 7 + bb) / 8
                )
            }
            else -> referenceColor
        }
    }

    private fun luma(red: Int, green: Int, blue: Int): Int =
        (red * 3 + green * 6 + blue) / 10

    private fun packRgb(red: Int, green: Int, blue: Int): Int =
        (0xFF shl 24) or
            ((red.coerceIn(0, 255) and 0xFF) shl 16) or
            ((green.coerceIn(0, 255) and 0xFF) shl 8) or
            (blue.coerceIn(0, 255) and 0xFF)
}
