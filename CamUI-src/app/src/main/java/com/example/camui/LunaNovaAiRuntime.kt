package com.example.camui

import android.content.Context
import android.graphics.Bitmap
import android.os.Looper
import android.util.Log
import com.fujiflim.mode.lunanova.LunaNovaProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Shared ONNX post-processing stage used after the native Luna Nova 1 merge
 * and after the Night Shot multi-frame fusion.
 *
 * The native Luna Nova 1 engine remains responsible for multi-frame alignment,
 * ghost rejection and its 60MP merge. This processor then runs the bundled
 * lunanova.onnx tile model for detail restoration/denoising. Night Shot uses
 * its existing frame fusion first and the same ONNX model as its final AI stage.
 *
 * No alternate model, legacy processor or unprocessed-output fallback is allowed.
 */
internal object LunaNovaAiRuntime {
    private const val TAG = "FUJI_LUNANOVA_ONNX"
    private const val MODEL_ASSET = "lunanova.onnx"

    private val creationLock = Any()
    private val inferenceLock = Mutex()

    @Volatile
    private var processor: LunaNovaProcessor? = null

    @Volatile
    private var backendName: String = "NOT_LOADED"

    @Volatile
    private var lastFailure: String? = null

    fun status(): String = when {
        lastFailure != null -> "ERROR · ${lastFailure}"
        backendName != "NOT_LOADED" -> "READY · ${backendName}"
        else -> "NOT_LOADED"
    }

    fun lastError(): String? = lastFailure

    private fun getProcessor(context: Context): LunaNovaProcessor {
        processor?.let { return it }
        return synchronized(creationLock) {
            val cpuThreads = Runtime.getRuntime().availableProcessors().coerceIn(1, 8)
            processor ?: LunaNovaProcessor(
                context.applicationContext,
                LunaNovaProcessor.Config(
                    tileSize = 256,
                    overlap = 32,
                    scale = 1,
                    fp32Model = MODEL_ASSET,
                    int8Model = null,
                    cpuThreads = cpuThreads,
                    thermalThrottle = true
                )
            ).also { created ->
                processor = created
                Log.i(
                    TAG,
                    "PROCESSOR_CREATED model=$MODEL_ASSET tile=256 overlap=32 scale=1 " +
                        "cpuThreads=$cpuThreads thermalThrottle=true"
                )
            }
        }
    }

    suspend fun warmUp(context: Context): String = inferenceLock.withLock {
        var stage = "processor_create"
        try {
            val engine = getProcessor(context)
            stage = "model_warmup"
            engine.warmUp()
            val selectedBackend = engine.activeBackend?.name ?: "UNKNOWN"
            backendName = selectedBackend
            lastFailure = null
            Log.i(TAG, "MODEL_READY asset=$MODEL_ASSET backend=$selectedBackend")
            selectedBackend
        } catch (failure: Throwable) {
            val reason = failure.message ?: failure.javaClass.simpleName
            lastFailure = "${failure.javaClass.simpleName}: $reason"
            backendName = "ERROR"
            LunaNovaDiagnostics.recordFailure(
                context,
                "ONNX_MODEL_WARMUP_FAILED",
                "stage=$stage; model=$MODEL_ASSET; backend=$backendName; reason=$reason",
                failure
            )
            Log.e(TAG, "MODEL_WARMUP_FAILED stage=$stage asset=$MODEL_ASSET reason=$reason", failure)
            throw failure
        }
    }

    /**
     * Returns a new ARGB_8888 bitmap with the same pixel dimensions as the input.
     * The input is recycled only after successful inference; on failure ownership
     * remains with the caller so its capture transaction can roll back safely.
     */
    suspend fun enhance(
        context: Context,
        input: Bitmap,
        recycleInput: Boolean = true,
        onProgress: ((done: Int, total: Int) -> Unit)? = null
    ): Bitmap = inferenceLock.withLock {
        var stage = "input_validation"
        try {
            check(!input.isRecycled) { "ONNX input bitmap is already recycled." }
            val expectedWidth = input.width
            val expectedHeight = input.height
            stage = "processor_create"
            val engine = getProcessor(context)

            if (engine.activeBackend == null) {
                stage = "model_warmup"
                engine.warmUp()
            }
            stage = "onnx_tile_inference"
            val result = engine.process(
                input = input,
                recycleInput = recycleInput,
                onProgress = onProgress
            )
            stage = "output_validation"
            check(result.width == expectedWidth && result.height == expectedHeight) {
                "ONNX output dimensions changed: ${result.width}x${result.height}; expected ${expectedWidth}x${expectedHeight}."
            }
            backendName = engine.activeBackend?.name ?: "UNKNOWN"
            lastFailure = null
            Log.i(
                TAG,
                "AI_DETAIL_RESTORATION_COMPLETE backend=$backendName size=${result.width}x${result.height}"
            )
            result
        } catch (failure: Throwable) {
            val reason = failure.message ?: failure.javaClass.simpleName
            lastFailure = "${failure.javaClass.simpleName}: $reason"
            backendName = "ERROR"
            LunaNovaDiagnostics.recordFailure(
                context,
                "ONNX_DETAIL_RESTORATION_FAILED",
                "stage=$stage; model=$MODEL_ASSET; backend=$backendName; inputRecycled=${input.isRecycled}; " +
                    "inputSize=${runCatching { "${input.width}x${input.height}" }.getOrDefault("unavailable")}; reason=$reason",
                failure
            )
            Log.e(TAG, "AI_DETAIL_RESTORATION_FAILED stage=$stage model=$MODEL_ASSET reason=$reason", failure)
            throw failure
        }
    }

    /**
     * NightShotProcessor is a synchronous merger but is always invoked from an IO/
     * Default worker in CameraScreen. Refuse to block Main if a future call site
     * accidentally moves there.
     */
    fun enhanceBlocking(
        context: Context,
        input: Bitmap,
        recycleInput: Boolean = true,
        onProgress: ((done: Int, total: Int) -> Unit)? = null
    ): Bitmap {
        check(Looper.myLooper() != Looper.getMainLooper()) {
            "ONNX post-processing must never run on the main thread."
        }
        return runBlocking {
            withContext(Dispatchers.Default) {
                enhance(
                    context = context,
                    input = input,
                    recycleInput = recycleInput,
                    onProgress = onProgress
                )
            }
        }
    }

    fun close() {
        val old = synchronized(creationLock) {
            processor.also {
                processor = null
                backendName = "NOT_LOADED"
                lastFailure = null
            }
        }
        runCatching { old?.close() }
            .onFailure { Log.w(TAG, "PROCESSOR_CLOSE_FAILED", it) }
    }
}
