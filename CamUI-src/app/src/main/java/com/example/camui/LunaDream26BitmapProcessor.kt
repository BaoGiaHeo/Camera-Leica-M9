package com.example.camui

internal fun lunaDreamTopHaloStartRowForNextBand(rowCount: Int, halo: Int): Int {
    require(rowCount > 0 && halo in 1..rowCount) { "Invalid tile halo bounds" }
    return rowCount - halo
}

import android.graphics.Bitmap
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.ThreadPoolExecutor
import kotlin.math.min

/**
 * Bounded Android adapter for the 2.6.2 no-HDR quality core.
 *
 * It works on the already decoded working bitmap (normally RGB_565), never creates
 * a second full-resolution bitmap, and processes one 256-row band at a time. A saved
 * 20-row source halo prevents seams when the preceding band has already been written.
 */
internal object LunaDream26BitmapProcessor {
    private data class TileResult(
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int,
        val pixels: IntArray
    )

    /**
     * Each executor thread owns one reusable tile workspace. The math and pixel order are
     * unchanged; reusing these arrays avoids multi-megabyte allocations for every 256px tile.
     */
    private class TileWorkspace {
        private val capacity = LunaDream26Core.MAX_BLOCK * LunaDream26Core.MAX_BLOCK
        val y = FloatArray(capacity)
        val cb = FloatArray(capacity)
        val cr = FloatArray(capacity)
        val outY = FloatArray(capacity)
        val outCb = FloatArray(capacity)
        val outCr = FloatArray(capacity)
        val coreScratch = LunaDream26Core.Scratch()
    }

    private val workerWorkspaces = ThreadLocal.withInitial { TileWorkspace() }

    data class Result(
        val medianNoiseSigma255: Float,
        val workersUsed: Int,
        val tilesProcessed: Int
    )

    fun process(
        bitmap: Bitmap,
        workers: ExecutorService? = null,
        onProgress: ((Int) -> Unit)? = null,
        checkpoint: (() -> Unit)? = null
    ): Result {
        require(!bitmap.isRecycled && bitmap.isMutable) { "LunaDream 2.6.2 requires a mutable source bitmap" }
        val width = bitmap.width
        val height = bitmap.height
        require(width >= 3 && height >= 3) { "LunaDream source is too small" }

        val ownedExecutor = workers == null
        val executor = workers ?: Executors.newFixedThreadPool(
            min(2, Runtime.getRuntime().availableProcessors().coerceAtLeast(1))
        )
        try {
            val runtime = Runtime.getRuntime()
            val freeHeap = runtime.maxMemory() - (runtime.totalMemory() - runtime.freeMemory())
            val poolLimit = (executor as? ThreadPoolExecutor)?.maximumPoolSize
                ?: Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
            val memoryLimit = when {
                freeHeap >= 192L * 1024L * 1024L -> 4
                freeHeap >= 96L * 1024L * 1024L -> 2
                else -> 1
            }
            val workersUsed = min(min(poolLimit.coerceAtLeast(1), memoryLimit), 4)
            val tileCount = ((width + LunaDream26Core.TILE - 1) / LunaDream26Core.TILE)
            val batchSize = workersUsed.coerceAtMost(tileCount).coerceAtLeast(1)

            // Estimate a per-luma noise curve using full-width 32-row samples. The
            // sampling buffers are reused; only a compact block-statistics list survives.
            val stats = LunaDream26Core.NoiseStats()
            val sampleRows = 32
            val samplePixels = IntArray(width * sampleRows)
            val sampleLuma = FloatArray(width * sampleRows)
            val completeSampleHeight = height / sampleRows * sampleRows
            var sampledTop = 0
            while (sampledTop < completeSampleHeight) {
                checkpoint?.invoke()
                bitmap.getPixels(samplePixels, 0, width, 0, sampledTop, width, sampleRows)
                for (i in samplePixels.indices) {
                    val p = samplePixels[i]
                    val r = ((p ushr 16) and 0xFF) / 255f
                    val g = ((p ushr 8) and 0xFF) / 255f
                    val b = (p and 0xFF) / 255f
                    sampleLuma[i] = 0.299f * r + 0.587f * g + 0.114f * b
                }
                stats.addStrip(sampleLuma, width, sampleRows)
                sampledTop += sampleRows
                onProgress?.invoke((sampledTop * 15 / completeSampleHeight.coerceAtLeast(1)).coerceIn(0, 15))
            }
            val noiseLut = LunaDream26Core.buildNoiseLut(stats)
            val medianNoise = LunaDream26Core.medianSigma255(noiseLut)

            val halo = LunaDream26Core.HALO
            val tileSize = LunaDream26Core.TILE
            val maxBandHeight = tileSize + 2 * halo
            // Reuse the two full-width scanline buffers across every vertical band.
            // Their capacity is fixed to the largest band; only the active prefix is read.
            val bandPixels = IntArray(width * maxBandHeight)
            val readPixels = IntArray(width * maxBandHeight)
            val carryTop = IntArray(width * halo)
            var tilesProcessed = 0
            var top = 0
            while (top < height) {
                checkpoint?.invoke()
                val rowCount = min(tileSize, height - top)
                val bandHeight = rowCount + 2 * halo
                val readTop = (top - halo).coerceAtLeast(0)
                val readBottom = (top + rowCount + halo).coerceAtMost(height)
                val readRows = (readBottom - readTop).coerceAtLeast(1)
                bitmap.getPixels(readPixels, 0, width, 0, readTop, width, readRows)
                for (bandY in 0 until bandHeight) {
                    val sourceY = (top - halo + bandY).coerceIn(0, height - 1)
                    val sourceOffset = (sourceY - readTop) * width
                    readPixels.copyInto(
                        bandPixels,
                        destinationOffset = bandY * width,
                        startIndex = sourceOffset,
                        endIndex = sourceOffset + width
                    )
                }
                // Restore the original top halo that was cached before the preceding band
                // was written. All remaining rows in this band are still unprocessed source.
                if (top > 0) carryTop.copyInto(bandPixels, destinationOffset = 0)

                // Save the next band's untouched top halo before publishing this band's pixels.
                val hasNextBand = top + rowCount < height
                if (hasNextBand) {
                    // The next band begins at top + rowCount, so its top halo is the
                    // preceding band's final halo core rows, not the rows below boundary.
                    // Those final rows are about to be overwritten in bitmap.
                    val topHaloStartRow = lunaDreamTopHaloStartRowForNextBand(rowCount, halo)
                    bandPixels.copyInto(
                        carryTop,
                        destinationOffset = 0,
                        startIndex = topHaloStartRow * width,
                        endIndex = rowCount * width
                    )
                }

                val tileLefts = (0 until width step tileSize).toList()
                for (batchStart in tileLefts.indices step batchSize) {
                    checkpoint?.invoke()
                    val batch = tileLefts.subList(batchStart, min(tileLefts.size, batchStart + batchSize))
                    val tasks = batch.map { left ->
                        Callable {
                            processTile(
                                bandPixels = bandPixels,
                                imageWidth = width,
                                imageHeight = height,
                                top = top,
                                rowCount = rowCount,
                                left = left,
                                lut = noiseLut,
                                halo = halo
                            )
                        }
                    }
                    val completed = executor.invokeAll(tasks).map { it.get() }
                    completed.forEach { tile ->
                        bitmap.setPixels(tile.pixels, 0, tile.width, tile.left, tile.top, tile.width, tile.height)
                        tilesProcessed++
                    }
                }
                top += rowCount
                val processedRows = top
                onProgress?.invoke(15 + processedRows * 85 / height)
            }
            checkpoint?.invoke()
            return Result(medianNoise, workersUsed, tilesProcessed)
        } finally {
            if (ownedExecutor) executor.shutdown()
        }
    }

    private fun processTile(
        bandPixels: IntArray,
        imageWidth: Int,
        imageHeight: Int,
        top: Int,
        rowCount: Int,
        left: Int,
        lut: FloatArray,
        halo: Int
    ): TileResult {
        val tileWidth = min(LunaDream26Core.TILE, imageWidth - left)
        val blockWidth = tileWidth + halo * 2
        val blockHeight = rowCount + halo * 2
        val count = blockWidth * blockHeight
        val workspace = workerWorkspaces.get()
        val y = workspace.y
        val cb = workspace.cb
        val cr = workspace.cr
        val outY = workspace.outY
        val outCb = workspace.outCb
        val outCr = workspace.outCr

        for (by in 0 until blockHeight) {
            val bandRow = by * imageWidth
            for (bx in 0 until blockWidth) {
                val x = (left + bx - halo).coerceIn(0, imageWidth - 1)
                val pixel = bandPixels[bandRow + x]
                val index = by * blockWidth + bx
                val r = ((pixel ushr 16) and 0xFF) / 255f
                val g = ((pixel ushr 8) and 0xFF) / 255f
                val b = (pixel and 0xFF) / 255f
                LunaDream26Core.rgbToYcc(r, g, b, index, y, cb, cr)
            }
        }

        LunaDream26Core.processBlock(
            y = y,
            cb = cb,
            cr = cr,
            width = blockWidth,
            height = blockHeight,
            lut = lut,
            strength = LunaDream26Core.DEFAULT_STRENGTH,
            s = workspace.coreScratch,
            outY = outY,
            outCb = outCb,
            outCr = outCr
        )

        val pixels = IntArray(tileWidth * rowCount)
        for (yy in 0 until rowCount) {
            val blockRow = (yy + halo) * blockWidth
            val outputRow = yy * tileWidth
            for (xx in 0 until tileWidth) {
                val index = blockRow + xx + halo
                pixels[outputRow + xx] = LunaDream26Core.yccToRgb(outY[index], outCb[index], outCr[index])
            }
        }
        return TileResult(left, top, tileWidth, rowCount, pixels)
    }
}
