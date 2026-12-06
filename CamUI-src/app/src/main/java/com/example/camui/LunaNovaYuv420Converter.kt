package com.example.camui

/**
 * Converts two ARGB bitmap rows into full-range YUV 4:2:0 rows.
 *
 * Uses the same integer BT.601 equations as the original Luna Nova integration,
 * but only keeps two source rows and one output row per plane in memory.
 */
internal object LunaNovaYuv420Converter {
    fun convertTwoRows(
        row0: IntArray,
        row1: IntArray,
        width: Int,
        yRow0: ByteArray,
        yRow1: ByteArray,
        uRow: ByteArray,
        vRow: ByteArray
    ) {
        require(width >= 2 && width % 2 == 0) { "YUV width must be a positive even number." }
        require(row0.size >= width && row1.size >= width) { "ARGB input rows are too short." }
        require(yRow0.size >= width && yRow1.size >= width) { "Y output rows are too short." }
        require(uRow.size >= width / 2 && vRow.size >= width / 2) { "Chroma output rows are too short." }

        var x = 0
        while (x < width) {
            val c00 = row0[x]
            val c01 = row0[x + 1]
            val c10 = row1[x]
            val c11 = row1[x + 1]

            yRow0[x] = luma(c00)
            yRow0[x + 1] = luma(c01)
            yRow1[x] = luma(c10)
            yRow1[x + 1] = luma(c11)

            val uSum = chromaU(c00) + chromaU(c01) + chromaU(c10) + chromaU(c11)
            val vSum = chromaV(c00) + chromaV(c01) + chromaV(c10) + chromaV(c11)
            uRow[x / 2] = (uSum / 4).toByte()
            vRow[x / 2] = (vSum / 4).toByte()
            x += 2
        }
    }

    private fun luma(color: Int): Byte {
        val red = (color ushr 16) and 0xff
        val green = (color ushr 8) and 0xff
        val blue = color and 0xff
        return ((77 * red + 150 * green + 29 * blue + 128) shr 8)
            .coerceIn(0, 255).toByte()
    }

    private fun chromaU(color: Int): Int {
        val red = (color ushr 16) and 0xff
        val green = (color ushr 8) and 0xff
        val blue = color and 0xff
        return (128 + ((-43 * red - 85 * green + 128 * blue) shr 8))
            .coerceIn(0, 255)
    }

    private fun chromaV(color: Int): Int {
        val red = (color ushr 16) and 0xff
        val green = (color ushr 8) and 0xff
        val blue = color and 0xff
        return (128 + ((128 * red - 107 * green - 21 * blue) shr 8))
            .coerceIn(0, 255)
    }
}
