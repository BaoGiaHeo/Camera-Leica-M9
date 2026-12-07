package com.example.camui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import android.view.View
import android.view.animation.LinearInterpolator

/**
 * Applies the same Lanczos-3 reconstruction idea to the live viewfinder on Android 13+.
 * The shader is attached to PreviewView's hardware-rendered output, not to its layout
 * bounds, so the LCD rectangle stays fixed during digital zoom. Older Android versions
 * fall back to a centered View transform; still photos always use DigitalZoomProcessor.
 */
internal class DigitalZoomPreviewEffect {
    private val runtimeShader: RuntimeShader? = if (Build.VERSION.SDK_INT >= 33) {
        runCatching { RuntimeShader(FRAGMENT_SHADER) }
            .onFailure { Log.w(TAG, "AGSL preview shader unavailable; use View scale fallback", it) }
            .getOrNull()
    } else null

    private val renderEffect: RenderEffect? = if (Build.VERSION.SDK_INT >= 33) {
        runtimeShader?.let { shader ->
            runCatching { RenderEffect.createRuntimeShaderEffect(shader, "inputShader") }
                .onFailure { Log.w(TAG, "Could not create the preview RenderEffect", it) }
                .getOrNull()
        }
    } else null

    private var renderEffectApplied = false
    private var lastCropScale = Float.NaN
    private var lastWidth = 0
    private var lastHeight = 0
    private var pendingRelease: Runnable? = null

    /**
     * Installs or updates the digital crop. The RenderEffect chain is installed only when
     * the zoom shader first becomes active; subsequent W/T frames update one GPU uniform.
     */
    fun apply(view: View, digitalCropRatio: Float): String {
        if (!digitalCropRatio.isFinite() || digitalCropRatio <= 0f) return currentMode(view)
        val ratio = if (digitalCropRatio > MIN_ACTIVE_CROP) digitalCropRatio else 1f
        if (ratio <= 1f) {
            releaseWhenIdle(view)
            return MODE_NONE
        }
        cancelPendingRelease(view)
        if (canUseGpuPath(view)) {
            updateShaderUniforms(view, ratio)
            if (!renderEffectApplied) {
                renderEffectApplied = installRenderEffect(view, ratio)
            } else {
                view.invalidate()
            }
            if (renderEffectApplied) {
                resetViewScale(view)
                lastCropScale = ratio
                return MODE_GPU
            }
        }
        if (renderEffectApplied) removeRenderEffect(view)
        animateFallbackScale(view, ratio)
        lastCropScale = ratio
        return MODE_FALLBACK
    }

    fun updateCropScale(view: View, digitalCropRatio: Float) {
        if (!digitalCropRatio.isFinite() || digitalCropRatio <= 0f) return
        val ratio = if (digitalCropRatio > MIN_ACTIVE_CROP) digitalCropRatio else 1f
        if (kotlin.math.abs(ratio - lastCropScale) <= 0.0005f &&
            view.width == lastWidth && view.height == lastHeight
        ) return
        if (ratio <= 1f) {
            releaseWhenIdle(view)
            return
        }
        if (canUseGpuPath(view) && renderEffectApplied) {
            cancelPendingRelease(view)
            updateShaderUniforms(view, ratio)
            view.invalidate()
            lastCropScale = ratio
            return
        }
        if (ratio <= 1f && !renderEffectApplied) {
            animateFallbackScale(view, 1f)
            lastCropScale = 1f
            lastWidth = view.width
            lastHeight = view.height
            return
        }
        apply(view, ratio)
    }

    private fun canUseGpuPath(view: View): Boolean =
        // Android 17 / API 37 preview rendering can produce a black TextureView when
        // chained RuntimeShader RenderEffects are applied to CameraX PreviewView.
        // Keep that OS on the stable View transform path; saved photos still use the
        // full-resolution Lanczos processor and camera zoom remains unchanged.
        Build.VERSION.SDK_INT in 33..36 && runtimeShader != null && renderEffect != null &&
            view.width > 0 && view.height > 0

    private fun currentMode(view: View): String = when {
        renderEffectApplied -> MODE_GPU
        view.scaleX > 1f || view.scaleY > 1f -> MODE_FALLBACK
        else -> MODE_NONE
    }

    private fun installRenderEffect(view: View, ratio: Float): Boolean {
        val effect = renderEffect ?: return false
        val installed = runCatching {
            CameraLutPreviewEffect.updateBaseEffect(view, effect)
            true
        }.onFailure {
            Log.w(TAG, "Could not install preview zoom RenderEffect; using View scale fallback", it)
        }.getOrDefault(false)
        if (installed) Log.i(TAG, "ZOOM_EFFECT_INSTALL ratio=$ratio")
        return installed
    }

    private fun removeRenderEffect(view: View) {
        renderEffectApplied = false
        if (Build.VERSION.SDK_INT >= 31) {
            runCatching { CameraLutPreviewEffect.updateBaseEffect(view, null) }
                .onFailure { Log.w(TAG, "Could not remove preview zoom RenderEffect", it) }
        }
        Log.i(TAG, "ZOOM_EFFECT_RELEASE")
    }

    /**
     * ViewPropertyAnimator delegates the final transform to Android's render thread.
     * This is the API 37+ safe path: changing TextureView scale directly at every
     * input callback caused visible stepping when CameraX delivered zoom state at 30Hz.
     */
    private fun animateFallbackScale(view: View, ratio: Float) {
        val safeRatio = ratio.coerceIn(1f, 12f)
        if (kotlin.math.abs(view.scaleX - safeRatio) <= 0.0005f &&
            kotlin.math.abs(view.scaleY - safeRatio) <= 0.0005f
        ) return
        // Retarget the running property animator instead of cancelling it on every
        // camera zoom callback. Repeated cancel/restart was producing visible micro-stutter.
        view.animate()
            .scaleX(safeRatio)
            .scaleY(safeRatio)
            .setDuration(FALLBACK_ANIMATION_MS)
            .setInterpolator(LinearInterpolator())
            .start()
    }

    private fun resetViewScale(view: View) {
        view.animate().cancel()
        if (view.scaleX != 1f) view.scaleX = 1f
        if (view.scaleY != 1f) view.scaleY = 1f
    }

    private fun cancelPendingRelease(view: View) {
        pendingRelease?.let { view.removeCallbacks(it) }
        pendingRelease = null
    }

    private fun releaseWhenIdle(view: View) {
        if (!renderEffectApplied) {
            animateFallbackScale(view, 1f)
            lastCropScale = 1f
            lastWidth = view.width
            lastHeight = view.height
            return
        }
        if (view.width > 0 && view.height > 0) updateShaderUniforms(view, 1f)
        lastCropScale = 1f
        view.invalidate()
        if (pendingRelease != null) return
        val release = Runnable {
            pendingRelease = null
            if (renderEffectApplied && lastCropScale <= 1f) {
                Log.i(TAG, "ZOOM_EFFECT_RELEASE after ${RELEASE_DELAY_MS}ms idle at 1x")
                clear(view)
            }
        }
        pendingRelease = release
        if (!view.postDelayed(release, RELEASE_DELAY_MS)) {
            pendingRelease = null
            clear(view)
        }
    }

    private fun updateShaderUniforms(view: View, ratio: Float) {
        runtimeShader?.setFloatUniform("viewSize", view.width.toFloat(), view.height.toFloat())
        runtimeShader?.setFloatUniform("cropScale", ratio)
        lastWidth = view.width
        lastHeight = view.height
    }

    fun currentRenderEffect(): RenderEffect? =
        renderEffect.takeIf { renderEffectApplied }

    fun clear(view: View) {
        cancelPendingRelease(view)
        if (renderEffectApplied) removeRenderEffect(view)
        resetViewScale(view)
        lastCropScale = 1f
        lastWidth = view.width
        lastHeight = view.height
    }

    private companion object {
        const val TAG = "FUJI_DIGITAL_ZOOM_PREVIEW"
        const val MODE_NONE = "NONE"
        const val MODE_GPU = "AGSL_GPU_UNIFORM"
        const val MODE_FALLBACK = "VIEW_SCALE_FALLBACK"
        const val MIN_ACTIVE_CROP = 1.001f
        const val RELEASE_DELAY_MS = 400L
        const val FALLBACK_ANIMATION_MS = 58L

        const val FRAGMENT_SHADER = """
            uniform shader inputShader;
            uniform float2 viewSize;
            uniform float cropScale;

            float sinc(float x) {
                if (abs(x) < 0.00001) return 1.0;
                float p = 3.141592653589793 * x;
                return sin(p) / p;
            }

            float lanczos3(float x) {
                x = abs(x);
                if (x >= 3.0) return 0.0;
                return sinc(x) * sinc(x / 3.0);
            }

            half4 main(float2 coord) {
                // Preview zoom is a live interaction: let the GPU texture sampler perform
                // bilinear reconstruction. The former 6x6 Lanczos loop evaluated 36 samples
                // per output pixel and caused visible frame stalls while dragging W/T.
                float safeScale = max(cropScale, 1.0);
                float2 center = viewSize * 0.5;
                float2 source = (coord - center) / safeScale + center;
                source = clamp(source, float2(0.5), viewSize - float2(0.5));
                return inputShader.eval(source);
            }
        """
    }
}
