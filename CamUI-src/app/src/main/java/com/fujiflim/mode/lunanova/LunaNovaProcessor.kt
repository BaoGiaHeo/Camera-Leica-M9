package com.fujiflim.mode.lunanova

/*
 * LunaNovaProcessor.kt - chạy LunaNOVA (.ort) trên Android bằng ONNX Runtime.
 *
 * build.gradle.kts (module app):
 *     implementation("com.microsoft.onnxruntime:onnxruntime-android:1.21.0")   // khớp phiên bản onnxruntime Python dùng khi export
 *     implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
 *
 * Model: chép lunanova_fp32.ort (và tuỳ chọn lunanova_int8.ort) vào app/src/main/assets/.
 *        Tile trong export_android.py (--tile) PHẢI bằng Config.tileSize; --scale phải bằng Config.scale.
 *
 * Cách dùng:
 *     val luna = LunaNovaProcessor(applicationContext)
 *     lifecycleScope.launch {
 *         val result = luna.process(bitmap, recycleInput = true) { done, total -> /* cập nhật tiến độ */ }
 *         imageView.setImageBitmap(result)
 *     }
 *     // onDestroy của owner: luna.close()
 *
 * Với ảnh 12MP + máy yếu nên gọi từ Foreground Service / WorkManager (expedited) để hệ điều hành
 * không kill tiến trình khi app xuống nền.
 */

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.EnumSet
import kotlin.math.min

class LunaNovaException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

private fun defaultCpuThreads(): Int = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 4)

class LunaNovaProcessor(
    context: Context,
    private val config: Config = Config(),
) : AutoCloseable {

    data class Config(
        val tileSize: Int = 256,                 // = --tile khi export
        val overlap: Int = 32,                   // vùng chồng giữa 2 tile; tăng lên 48/64 nếu thấy lộ viền
        val scale: Int = 1,                      // = scale của mô hình (1 hoặc 2)
        val fp32Model: String = "lunanova_fp32.ort",   // dùng cho NNAPI (USE_FP16) và CPU
        val int8Model: String? = null,           // vd "lunanova_int8.ort": ưu tiên cho đường CPU nếu có
        val cpuThreads: Int = defaultCpuThreads(),
        val useXnnpack: Boolean = false,         // thử XNNPACK cho CPU (chỉ với model FP32)
        val nnapiMaxTileMs: Long = 1500,         // NNAPI chậm hơn mức này / tile => tự lùi về CPU
        val thermalThrottle: Boolean = true,
    ) {
        init {
            require(tileSize % 4 == 0) { "tileSize phải chia hết cho 4" }
            require(overlap in 8 until tileSize / 2) { "overlap không hợp lệ" }
            require(scale in 1..4)
        }
    }

    enum class Backend { NNAPI, CPU }

    private val appContext = context.applicationContext
    private val ortEnv: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val gate = Mutex()                        // mỗi lần chỉ xử lý 1 ảnh -> RAM luôn có trần
    @Volatile private var closed = false
    private var session: OrtSession? = null
    private var inputName: String = "input"

    var activeBackend: Backend? = null
        private set

    // ---------------------------------------------------------------------------------------
    // API công khai
    // ---------------------------------------------------------------------------------------

    /** Nạp model + chọn backend trước (vd. lúc mở màn hình camera) để lần chụp đầu không bị chậm. */
    suspend fun warmUp() = gate.withLock {
        withContext(Dispatchers.Default) { ensureSession() }
    }

    /** Xoá quyết định backend đã nhớ (ví dụ sau khi cập nhật hệ điều hành / driver). */
    fun resetBackendCache() {
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(prefsKey()).apply()
    }

    /**
     * Xử lý ngầm bằng Dispatchers.Default (không chặn UI -> không ANR). Hỗ trợ huỷ bằng Job.cancel().
     * @param recycleInput true: input.recycle() ngay khi xử lý XONG (caller không được dùng input nữa).
     * @param onProgress gọi từ luồng nền: (số tile xong, tổng tile). Tự chuyển sang Main nếu cập nhật UI.
     * @return Bitmap ARGB_8888 mới (kích thước = input * scale). Caller sở hữu và tự recycle().
     */
    suspend fun process(
        input: Bitmap,
        recycleInput: Boolean = false,
        onProgress: ((done: Int, total: Int) -> Unit)? = null,
    ): Bitmap = gate.withLock {
        withContext(Dispatchers.Default) {
            check(!closed) { "LunaNovaProcessor đã đóng" }
            var copy: Bitmap? = null
            var out: Bitmap? = null
            var ok = false
            try {
                // Bitmap HARDWARE / định dạng khác không đọc pixel được -> sao chép sang ARGB_8888
                var src = input
                if (src.config != Bitmap.Config.ARGB_8888) {
                    copy = src.copy(Bitmap.Config.ARGB_8888, false)
                        ?: throw LunaNovaException("Không chuyển được Bitmap sang ARGB_8888")
                    src = copy
                }
                val w = src.width
                val h = src.height
                val s = config.scale
                checkMemory(outBytes = w.toLong() * h * 4L * s * s, extra = copy?.let { w.toLong() * h * 4L } ?: 0L)

                ensureSession()
                val sess = session!!

                out = try {
                    Bitmap.createBitmap(w * s, h * s, Bitmap.Config.ARGB_8888)
                } catch (e: OutOfMemoryError) {
                    throw LunaNovaException("Hết RAM khi tạo ảnh kết quả", e)
                }

                runTiles(sess, src, out, onProgress)

                if (recycleInput && !input.isRecycled) input.recycle()   // giải phóng ngay khi xong
                ok = true
                out!!
            } finally {
                copy?.recycle()
                if (!ok) out?.recycle()
                if (closed) releaseSession()
            }
        }
    }

    override fun close() {
        closed = true
        if (gate.tryLock()) {           // không đang xử lý -> giải phóng ngay
            try { releaseSession() } finally { gate.unlock() }
        }                               // đang xử lý -> process() sẽ tự giải phóng khi kết thúc
    }

    // ---------------------------------------------------------------------------------------
    // Smart Image Tiling
    // ---------------------------------------------------------------------------------------

    private suspend fun runTiles(
        sess: OrtSession,
        src: Bitmap,
        out: Bitmap,
        onProgress: ((Int, Int) -> Unit)?,
    ) {
        val t = config.tileSize
        val s = config.scale
        val ts = t * s
        val w = src.width
        val h = src.height
        val xs = tilePositions(w, t, t - config.overlap)
        val ys = tilePositions(h, t, t - config.overlap)
        val total = xs.size * ys.size

        // Toàn bộ bộ đệm dùng lại cho mọi tile: RAM tăng thêm chỉ vài MB, không phụ thuộc kích thước ảnh
        val inBuf: FloatBuffer = ByteBuffer.allocateDirect(3 * t * t * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        val outArr = FloatArray(3 * ts * ts)
        val pxIn = IntArray(t * t)
        val pxOut = IntArray(ts * ts)
        val pxOld = IntArray(ts * ts)

        var done = 0
        for ((yi, y0) in ys.withIndex()) {
            for ((xi, x0) in xs.withIndex()) {
                currentCoroutineContext().ensureActive()      // huỷ được giữa chừng
                throttleIfHot()

                val vw = min(t, w - x0)
                val vh = min(t, h - y0)
                readTile(src, x0, y0, vw, vh, pxIn, inBuf)
                runTile(sess, inBuf, outArr)

                // Vùng chồng thực tế với tile trước (tile cuối hàng/cột có thể chồng nhiều hơn danh định)
                val ovX = if (xi == 0) 0 else xs[xi - 1] + t - x0
                val ovY = if (yi == 0) 0 else ys[yi - 1] + t - y0
                blendTile(out, outArr, x0 * s, y0 * s, vw * s, vh * s, ovX * s, ovY * s, pxOut, pxOld)

                done++
                onProgress?.invoke(done, total)
            }
        }
    }

    /** Đọc tile (có đệm lặp biên nếu ảnh nhỏ hơn tile) vào bộ đệm NCHW float [0,1]. */
    private fun readTile(bmp: Bitmap, x0: Int, y0: Int, vw: Int, vh: Int, px: IntArray, dst: FloatBuffer) {
        bmp.getPixels(px, 0, vw, x0, y0, vw, vh)
        val t = config.tileSize
        val plane = t * t
        for (y in 0 until t) {
            val row = (if (y < vh) y else vh - 1) * vw
            for (x in 0 until t) {
                val p = px[row + (if (x < vw) x else vw - 1)]
                val i = y * t + x
                dst.put(i, ((p shr 16) and 0xFF) * INV255)
                dst.put(plane + i, ((p shr 8) and 0xFF) * INV255)
                dst.put(2 * plane + i, (p and 0xFF) * INV255)
            }
        }
    }

    /**
     * Ghép tile vào ảnh kết quả bằng cross-fade tuyến tính trong vùng chồng (trái/trên).
     * Chỉ giữ 1 tile trong RAM - không cần bộ tích luỹ float toàn ảnh (tiết kiệm ~12 byte/pixel).
     */
    private fun blendTile(
        out: Bitmap, f: FloatArray, ox: Int, oy: Int, w: Int, h: Int,
        ovX: Int, ovY: Int, px: IntArray, old: IntArray,
    ) {
        val ts = config.tileSize * config.scale
        val plane = ts * ts
        if (ovX > 0 || ovY > 0) out.getPixels(old, 0, w, ox, oy, w, h)

        for (y in 0 until h) {
            val wy = if (ovY > 0) min(1f, (y + 0.5f) / ovY) else 1f
            for (x in 0 until w) {
                val wx = if (ovX > 0) min(1f, (x + 0.5f) / ovX) else 1f
                val a = wx * wy
                val i = y * ts + x
                var r = (f[i].coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                var g = (f[plane + i].coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                var b = (f[2 * plane + i].coerceIn(0f, 1f) * 255f + 0.5f).toInt()
                val idx = y * w + x
                if (a < 0.999f) {
                    val o = old[idx]
                    r = ((((o shr 16) and 0xFF) * (1f - a)) + r * a + 0.5f).toInt()
                    g = ((((o shr 8) and 0xFF) * (1f - a)) + g * a + 0.5f).toInt()
                    b = (((o and 0xFF) * (1f - a)) + b * a + 0.5f).toInt()
                }
                px[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        out.setPixels(px, 0, w, ox, oy, w, h)
    }

    private fun runTile(sess: OrtSession, inBuf: FloatBuffer, outArr: FloatArray) {
        val t = config.tileSize.toLong()
        inBuf.rewind()
        OnnxTensor.createTensor(ortEnv, inBuf, longArrayOf(1, 3, t, t)).use { tensor ->
            sess.run(mapOf(inputName to tensor)).use { result ->
                val fb = (result[0] as OnnxTensor).floatBuffer
                fb.get(outArr, 0, outArr.size)
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Chọn backend: NNAPI (NPU/GPU/DSP) -> tự lùi về CPU
    // ---------------------------------------------------------------------------------------

    private fun ensureSession() {
        if (session != null) return
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = prefsKey()

        if (prefs.getString(key, null) != Backend.CPU.name && Build.VERSION.SDK_INT >= 27) {
            val s = tryCreateNnapiSession()
            if (s != null) {
                val ms = benchmark(s)
                if (ms in 0..config.nnapiMaxTileMs) {
                    setSession(s, Backend.NNAPI)
                    prefs.edit().putString(key, Backend.NNAPI.name).apply()
                    Log.i(TAG, "Backend NNAPI: ${ms}ms/tile")
                    return
                }
                Log.w(TAG, "NNAPI quá chậm hoặc lỗi (${ms}ms) -> dùng CPU")
                s.close()
            }
            prefs.edit().putString(key, Backend.CPU.name).apply()
        }
        setSession(createCpuSession(), Backend.CPU)
        Log.i(TAG, "Backend CPU")
    }

    private fun setSession(s: OrtSession, b: Backend) {
        session = s
        activeBackend = b
        inputName = s.inputNames.first()
    }

    private fun releaseSession() {
        try { session?.close() } catch (_: Throwable) {}
        session = null
        activeBackend = null
    }

    private fun tryCreateNnapiSession(): OrtSession? = try {
        OrtSession.SessionOptions().use { o ->
            o.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            o.setIntraOpNumThreads(config.cpuThreads)         // cho các node NNAPI không nhận
            // USE_FP16: phần cứng tính FP16 (nhanh, ít điện). CPU_DISABLED: không dùng CPU tham chiếu chậm của NNAPI
            o.addNnapi(EnumSet.of(NNAPIFlags.USE_FP16, NNAPIFlags.CPU_DISABLED))
            ortEnv.createSession(loadModel(config.fp32Model), o)
        }
    } catch (t: Throwable) {
        Log.w(TAG, "Không tạo được phiên NNAPI", t)
        null
    }

    private fun createCpuSession(): OrtSession {
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        val threads = if (pm.isPowerSaveMode) 2 else config.cpuThreads      // tiết kiệm pin: ít luồng hơn
        val int8 = config.int8Model?.takeIf { assetExists(it) }
        return OrtSession.SessionOptions().use { o ->
            o.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            o.setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL)
            o.setIntraOpNumThreads(threads)
            if (int8 == null && config.useXnnpack) {
                try {
                    o.setIntraOpNumThreads(1)       // XNNPACK tự quản lý luồng của nó
                    o.addXnnpack(mapOf("intra_op_num_threads" to threads.toString()))
                } catch (t: Throwable) {
                    o.setIntraOpNumThreads(threads)
                    Log.w(TAG, "XNNPACK không khả dụng, dùng CPU mặc định", t)
                }
            }
            ortEnv.createSession(loadModel(int8 ?: config.fp32Model), o)
        }
    }

    /** Chạy 2 lần (lần 1 = biên dịch NNAPI), trả thời gian lần 2 (ms), -1 nếu lỗi. */
    private fun benchmark(s: OrtSession): Long = try {
        val t = config.tileSize
        val buf = ByteBuffer.allocateDirect(3 * t * t * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        for (i in 0 until 3 * t * t) buf.put(i, 0.2f)
        val ts = t * config.scale
        val out = FloatArray(3 * ts * ts)
        val name = s.inputNames.first()
        fun once() {
            buf.rewind()
            OnnxTensor.createTensor(ortEnv, buf, longArrayOf(1, 3, t.toLong(), t.toLong())).use { tensor ->
                s.run(mapOf(name to tensor)).use { r -> (r[0] as OnnxTensor).floatBuffer.get(out, 0, out.size) }
            }
        }
        once()
        val t0 = SystemClock.elapsedRealtime()
        once()
        SystemClock.elapsedRealtime() - t0
    } catch (t: Throwable) {
        Log.w(TAG, "Benchmark lỗi", t)
        -1L
    }

    // ---------------------------------------------------------------------------------------
    // Bảo vệ máy yếu: RAM, nhiệt độ
    // ---------------------------------------------------------------------------------------

    private fun checkMemory(outBytes: Long, extra: Long) {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val need = outBytes + extra + 24L * 1024 * 1024          // + bộ đệm tile, tensor, model
        if (mi.availMem - mi.threshold < need) {
            throw LunaNovaException(
                "Không đủ RAM để xử lý (cần ~${need shr 20}MB, còn ~${(mi.availMem - mi.threshold) shr 20}MB). " +
                    "Hãy đóng bớt ứng dụng hoặc giảm độ phân giải ảnh."
            )
        }
    }

    private suspend fun throttleIfHot() {
        if (!config.thermalThrottle || Build.VERSION.SDK_INT < 29) return
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_MODERATE -> delay(150)      // nghỉ ngắn giữa các tile cho máy nguội bớt
            PowerManager.THERMAL_STATUS_SEVERE -> delay(600)
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN ->
                throw LunaNovaException("Máy đang quá nóng, đã dừng xử lý để bảo vệ thiết bị")
            else -> Unit
        }
    }

    // ---------------------------------------------------------------------------------------

    private fun loadModel(name: String): ByteArray = appContext.assets.open(name).use { it.readBytes() }

    private fun assetExists(name: String): Boolean = try {
        appContext.assets.open(name).close(); true
    } catch (_: Throwable) { false }

    private fun prefsKey() = "backend_${Build.FINGERPRINT.hashCode()}_${config.fp32Model}"

    companion object {
        private const val TAG = "LunaNova"
        private const val PREFS = "lunanova"
        private const val INV255 = 1f / 255f
    }
}

/** Toạ độ bắt đầu các tile theo 1 trục; tile cuối luôn dán sát mép ảnh (không có tile nhỏ lẻ). */
internal fun tilePositions(total: Int, tile: Int, stride: Int): IntArray {
    if (total <= tile) return intArrayOf(0)
    val list = ArrayList<Int>()
    var p = 0
    while (p + tile < total) {
        list.add(p)
        p += stride
    }
    list.add(total - tile)
    return list.toIntArray()
}