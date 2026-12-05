package com.luna.nova

import android.graphics.Bitmap
import android.media.Image
import org.opencv.android.OpenCVLoader
import java.nio.ByteBuffer

/** Cầu nối JNI tới lõi C++ Luna Nova được nhúng trong FujiFilm Mode. */
object LunaNova {
    init {
        check(OpenCVLoader.initLocal()) { "Không nạp được OpenCV Android" }
        System.loadLibrary("luna_nova")
    }

    external fun nativeCreate(threads: Int, inFlight: Int): Long
    external fun nativeAddFrame(
        h: Long,
        y: ByteBuffer,
        yRs: Int,
        u: ByteBuffer,
        v: ByteBuffer,
        uvRs: Int,
        uvPs: Int,
        w: Int,
        hgt: Int
    ): Int
    external fun nativeFinish(h: Long, bmp: Bitmap, rotate: Int): Int
    external fun nativeDestroy(h: Long)

    /**
     * Session độc lập; nhận trực tiếp từng Image YUV_420_888.
     * Không tự đóng Image vì quyền sở hữu Image vẫn thuộc về callback camera.
     */
    class Session(threads: Int = 8, inFlight: Int = 6) : AutoCloseable {
        private var handle = nativeCreate(
            threads.coerceIn(1, 8),
            inFlight.coerceIn(1, 6)
        ).also {
            check(it != 0L) { "Không khởi tạo được lõi JNI Luna Nova" }
        }

        @Synchronized
        fun addFrame(image: Image): Boolean {
            check(handle != 0L) { "Session đã đóng" }
            require(image.format == android.graphics.ImageFormat.YUV_420_888) {
                "Ảnh không phải YUV_420_888"
            }
            require(image.width > 0 && image.height > 0 &&
                image.width % 2 == 0 && image.height % 2 == 0) {
                "Kích thước YUV phải dương và chẵn"
            }

            val planes = image.planes
            require(planes.size == 3) { "YUV_420_888 phải có 3 plane" }
            require(planes[0].pixelStride == 1) {
                "Y plane YUV_420_888 phải có pixelStride = 1"
            }
            require(
                planes[1].rowStride == planes[2].rowStride &&
                    planes[1].pixelStride == planes[2].pixelStride
            ) {
                "U/V plane có stride khác nhau; JNI hiện nhận stride chroma dùng chung"
            }

            // slice() đặt địa chỉ direct buffer tại position hiện tại của mỗi Image.Plane.
            val y = planes[0].buffer.duplicate().slice()
            val u = planes[1].buffer.duplicate().slice()
            val v = planes[2].buffer.duplicate().slice()

            return nativeAddFrame(
                handle,
                y,
                planes[0].rowStride,
                u,
                v,
                planes[1].rowStride,
                planes[1].pixelStride,
                image.width,
                image.height
            ) == 0
        }

        /** Bitmap phải ARGB_8888, đúng kích thước đầu ra sau khi xoay. */
        @Synchronized
        fun finish(output: Bitmap, rotate: Int): Int {
            check(handle != 0L) { "Session đã đóng" }
            require(output.config == Bitmap.Config.ARGB_8888) {
                "Bitmap phải là ARGB_8888"
            }
            require(rotate % 90 == 0) { "Góc xoay phải là bội số 90" }
            return nativeFinish(handle, output, rotate)
        }

        @Synchronized
        override fun close() {
            if (handle != 0L) {
                nativeDestroy(handle)
                handle = 0L
            }
        }
    }
}